package com.chesslearning.game

import com.github.bhlangonijr.chesslib.Side
import java.io.File
import java.util.Timer
import java.util.TimerTask
import java.util.concurrent.CancellationException
import java.util.concurrent.atomic.AtomicBoolean

data class EngineResult(val move: String?, val analysis: UciAnalysis?)

/** One bounded UCI process per request. Its lifetime belongs to the caller's job. */
class StockfishEngine(private val executable: File) {
    private val lock = Any()
    private var process: Process? = null
    private var cancelled = false

    fun cancel() = synchronized(lock) { cancelled = true; process?.destroyForcibly(); Unit }

    fun search(position: String, turn: Side, learner: Side, skill: Int = 20, millis: Int = 700): EngineResult {
        require(skill in 0..20 && millis in 100..5000)
        require(position.startsWith("position ") && '\n' !in position && '\r' !in position)
        val running = synchronized(lock) {
            if (cancelled) throw CancellationException()
            ProcessBuilder(executable.absolutePath).redirectErrorStream(true).start().also { process = it }
        }
        val timedOut = AtomicBoolean(false)
        val watchdog = Timer("stockfish-timeout", true)
        watchdog.schedule(object : TimerTask() {
            override fun run() { timedOut.set(true); running.destroyForcibly() }
        }, 12_000)
        try {
            val input = running.inputStream.bufferedReader()
            val output = running.outputStream.bufferedWriter()
            fun send(command: String) { output.write(command); output.newLine(); output.flush() }
            fun next(): String {
                synchronized(lock) { if (cancelled) throw CancellationException() }
                return input.readLine() ?: error(if (timedOut.get()) "引擎分析超时，请重试。" else "引擎已退出，请重试。")
            }
            send("uci")
            while (next() != "uciok") { /* wait for protocol handshake */ }
            send("setoption name Threads value 1")
            send("setoption name Hash value 16")
            send("setoption name Skill Level value $skill")
            send("setoption name UCI_ShowWDL value true")
            send("isready")
            while (next() != "readyok") { /* wait for network initialization */ }
            send(position)
            send("go movetime $millis")
            var analysis: UciAnalysis? = null
            while (true) {
                val line = next()
                UciAnalysis.parse(line, turn, learner)?.let { analysis = it }
                if (line.startsWith("bestmove ")) {
                    val move = line.split(' ').getOrNull(1)?.takeIf { it.matches(Regex("[a-h][1-8][a-h][1-8][qrbn]?")) }
                    send("quit")
                    // The last completed PV can differ from the final search decision.
                    return EngineResult(move, analysis?.copy(bestMove = move))
                }
            }
        } finally {
            watchdog.cancel()
            running.destroyForcibly()
            synchronized(lock) { if (process === running) process = null }
        }
    }
}
