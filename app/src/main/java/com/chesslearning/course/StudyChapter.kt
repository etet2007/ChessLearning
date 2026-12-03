package com.chesslearning.course

import com.chesslearning.chess.ChessRules
import com.chesslearning.training.Lesson
import com.chesslearning.training.Lessons
import com.chesslearning.training.Topic

data class StudyPoint(val title: String, val text: String, val time: String)
data class StudyQuestion(val title: String, val prompt: String, val answer: String)
data class StudyChapter(val page: Int, val title: String, val group: String, val summary: String,
    val points: List<StudyPoint>, val exercises: List<StudyQuestion>, val caveat: String,
    val sourceUrl: String, val practiceTopic: Topic?) {
    val limited get() = page == 12 || page == 18
    fun practiceLessons(): List<Lesson> = Lessons.all.filter { it.topic == practiceTopic }.sortedBy { it.stage.ordinal }
}
data class StudyMove(val uci: String, val text: String)
data class StudyDemo(val id: String, val title: String, val pages: List<Int>, val goal: String,
    val fen: String, val steps: List<StudyMove>) {
    fun position(ply: Int): ChessRules = ChessRules(fen).apply {
        for (step in steps.take(ply.coerceIn(0, steps.size))) check(play(step.uci)) { "无效示范：$id ${step.uci}" }
    }
}
