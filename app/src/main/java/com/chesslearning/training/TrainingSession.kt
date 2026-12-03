package com.chesslearning.training

import com.chesslearning.chess.ChessRules
import com.chesslearning.progress.ProgressStore

enum class Attempt { INVALID, WRONG, CONTINUE, CORRECT, FINISHED }
class TrainingSession(val lesson: Lesson, private val store: ProgressStore) {
    var rules = ChessRules(lesson.fen)
        private set
    private var candidates = lesson.lines
    private var cursor = 0
    val learnerStep: Int get() = cursor / 2 + 1
    val totalLearnerSteps: Int get() = (lesson.lines.first().size + 1) / 2
    var lastMove: String? = null
        private set
    var hintsUsed = 0
        private set
    var revealed = false
        private set
    var showingAnswer = false
        private set
    var solved = false
        private set
    var hadMistake = false
        private set
    var feedback = ""
        private set
    fun hint() { if (!solved && !revealed) hintsUsed = (hintsUsed + 1).coerceAtMost(lesson.hints.size) }
    fun reveal() {
        if (solved || showingAnswer) return
        val firstReveal = !revealed
        rules = ChessRules(lesson.fen)
        lesson.lines.first().forEach { move -> check(rules.play(move)); lastMove = move }
        revealed = true
        showingAnswer = true
        feedback = "已展示一种答案。这不计为练习通过；理解后可以再试。"
        if (firstReveal) store.record(lesson.id, mistake = true)
    }
    fun retry() {
        rules = ChessRules(lesson.fen)
        candidates = lesson.lines
        cursor = 0
        lastMove = null
        solved = false
        showingAnswer = false
        feedback = "再看一次对方威胁，然后落子。"
        // Assistance and earlier mistakes remain for this attempt.
    }
    fun submit(move: String): Attempt {
        if (solved || showingAnswer) return Attempt.FINISHED
        if (move !in rules.legalMoves()) {
            feedback = "这步不符合走棋规则，或者会让自己的王被将军。棋盘保持原状。"
            return Attempt.INVALID
        }
        val matching = candidates.filter { it.getOrNull(cursor) == move }
        if (matching.isEmpty()) {
            hadMistake = true
            feedback = "这步可以走，但没有完成本题目标。先重新检查对手的威胁。"
            store.record(lesson.id, mistake = true)
            return Attempt.WRONG
        }
        check(rules.play(move))
        lastMove = move
        cursor++
        if (matching.none { it.size == cursor }) {
            val reply = matching.first()[cursor]
            check(rules.play(reply))
            lastMove = reply
            candidates = matching.filter { it.getOrNull(cursor) == reply }
            cursor++
            feedback = "这一步正确。对手示范走法：${reply.take(2)} → ${reply.substring(2, 4)}。\n轮到你继续完成题目目标；这只是给定的一种回应。"
            return Attempt.CONTINUE
        }
        solved = true
        val independent = hintsUsed == 0 && !revealed && !hadMistake
        store.record(lesson.id, independent = independent, assisted = !independent)
        feedback = if (independent) "独立完成！" else "完成练习。下次试着不用提示。"
        return Attempt.CORRECT
    }
}
