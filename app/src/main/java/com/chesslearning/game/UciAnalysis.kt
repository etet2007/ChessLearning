package com.chesslearning.game

import com.github.bhlangonijr.chesslib.Side

data class Wdl(val win: Int, val draw: Int, val loss: Int)
data class UciAnalysis(val depth: Int, val centipawns: Int?, val mateIn: Int?, val wdl: Wdl?, val bestMove: String?) {
    companion object {
        fun parse(line: String, turn: Side, learner: Side): UciAnalysis? {
            if (!line.startsWith("info ") || "lowerbound" in line || "upperbound" in line) return null
            val tokens = line.split(Regex("\\s+"))
            fun number(key: String): Int? = tokens.indexOf(key).takeIf { it >= 0 }?.let { tokens.getOrNull(it + 1)?.toIntOrNull() }
            if ((number("multipv") ?: 1) != 1) return null
            val cp = number("cp")
            val mate = number("mate")
            if (cp == null && mate == null) return null
            val sign = if (turn == learner) 1 else -1
            val wdlIndex = tokens.indexOf("wdl")
            val values = if (wdlIndex >= 0) (1..3).mapNotNull { tokens.getOrNull(wdlIndex + it)?.toIntOrNull() } else emptyList()
            val wdl = if (values.size == 3 && values.all { it in 0..1000 } && values.sum() == 1000) {
                if (sign == 1) Wdl(values[0], values[1], values[2]) else Wdl(values[2], values[1], values[0])
            } else null
            val pvIndex = tokens.indexOf("pv")
            val move = if (pvIndex >= 0) tokens.getOrNull(pvIndex + 1)?.takeIf { it.matches(Regex("[a-h][1-8][a-h][1-8][qrbn]?")) } else null
            return UciAnalysis(number("depth") ?: 0, cp?.times(sign), mate?.times(sign), wdl, move)
        }
    }
}
