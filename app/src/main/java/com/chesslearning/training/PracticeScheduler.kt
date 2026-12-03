package com.chesslearning.training

import com.chesslearning.progress.ProgressStore

object PracticeScheduler {
    fun today(store: ProgressStore): List<Lesson> {
        val result = mistakes(store).take(6).toMutableList()
        val tactical = Lessons.all
        fun pick(stage: LessonStage?): Lesson? {
            val remaining = tactical.filter { it !in result }
            val pending = remaining.filter { !store.get(it.id).independent }
            val available = pending.ifEmpty { remaining }.filter { stage == null || it.stage == stage }
            return available.minWithOrNull(
                compareBy<Lesson> { lesson -> result.count { it.topic == lesson.topic } }.thenBy { store.get(it.id).visits }.thenBy { lesson ->
                    val topic = tactical.filter { it.topic == lesson.topic }
                    topic.count { store.get(it.id).independent }.toFloat() / topic.size
                }.thenBy { it.topic.ordinal }
            )
        }
        for (stage in listOf(LessonStage.CALCULATE, LessonStage.TRAP, LessonStage.RECOGNIZE)) {
            while (result.size < 6 && result.count { it.stage == stage } < 2) {
                val next = pick(stage) ?: break
                result.add(next)
            }
        }
        while (result.size < 6) result.add(pick(null) ?: break)
        return result
    }
    fun mistakes(store: ProgressStore): List<Lesson> = Lessons.all.filter { store.get(it.id).needsReview }
        .sortedByDescending { store.get(it.id).mistakes }
}
