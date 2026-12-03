package com.chesslearning

import com.chesslearning.course.CourseTopics
import com.chesslearning.progress.ProgressStore
import com.chesslearning.training.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CourseTest {
    @get:Rule val folder = TemporaryFolder()
    @Test fun coursesMapAllTopicsAndUseExistingLessonIds() {
        assertEquals(Topic.entries.toSet(), CourseTopics.all.map { it.practiceTopic }.toSet())
        for (course in CourseTopics.all) {
            assertTrue(course.practiceLessons().size >= 6)
            for (stage in LessonStage.entries) {
                assertEquals(if (course.practiceTopic in listOf(Topic.FORK, Topic.PIN)) 6 else if (course.practiceTopic == Topic.SAFETY) 3 else if (course.practiceTopic == Topic.MATE) if (stage == LessonStage.RECOGNIZE) 6 else if (stage == LessonStage.TRAP) 3 else 0 else 2, course.practiceLessons(stage).size)
                assertTrue(course.practiceLessons(stage).all { it.stage == stage })
            }
            assertTrue(course.practiceLessons().all { it.topic == course.practiceTopic })
            assertTrue(course.practiceLessons().any { it.id == course.exampleLessonId })
        }
    }
    @Test fun sameLessonAcrossEntrancesCannotDuplicateIndependentCount() {
        assertTrue(CourseTopics.all.isNotEmpty())
        val store = ProgressStore(folder.newFile())
        val lesson = CourseTopics.all.first().practiceLessons().first()
        TrainingSession(lesson, store).submit(lesson.answers.first())
        val dailyLesson = Lessons.all.first { it.id == lesson.id }
        TrainingSession(dailyLesson, store).submit(dailyLesson.answers.first())
        assertEquals(1, store.all().values.count { it.independent })
    }
}
