package com.chesslearning

import com.chesslearning.progress.ProgressStore
import com.chesslearning.training.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class TrainingTest {
    @get:Rule val folder = TemporaryFolder()
    private fun store() = ProgressStore(folder.newFile())
    @Test fun hintsCannotEarnIndependentCompletion() {
        val store = store()
        val lesson = Lessons.all[3]
        val session = TrainingSession(lesson, store)
        session.hint()
        assertEquals(Attempt.CORRECT, session.submit("d5c7"))
        assertFalse(store.get(lesson.id).independent)
        assertTrue(store.get(lesson.id).assisted)
    }
    @Test fun revealingAndRetryingDoesNotEraseAssistance() {
        val store = store()
        val lesson = Lessons.all[3]
        val session = TrainingSession(lesson, store)
        session.reveal()
        assertTrue(session.revealed)
        assertFalse(store.get(lesson.id).independent)
        assertFalse(store.get(lesson.id).assisted)
        session.retry()
        assertEquals(Attempt.CORRECT, session.submit("d5c7"))
        assertFalse(store.get(lesson.id).independent)
    }
    @Test fun answerCanBeRevealedAgainAfterRetryWithoutDuplicateMistakes() {
        val store = store()
        val session = TrainingSession(Lessons.all[3], store)
        session.reveal()
        session.retry()
        assertFalse(session.showingAnswer)
        session.reveal()
        assertTrue(session.showingAnswer)
        assertEquals(1, store.get(session.lesson.id).mistakes)
        assertFalse(store.get(session.lesson.id).independent)
    }
    @Test fun invalidMoveDoesNotChangeBoardOrCountAsMistake() {
        val store = store()
        val session = TrainingSession(Lessons.all[3], store)
        val before = session.rules.fen
        assertEquals(Attempt.INVALID, session.submit("d5d6"))
        assertEquals(before, session.rules.fen)
        assertEquals(0, store.get(session.lesson.id).mistakes)
    }
    @Test fun wrongLegalMoveQueuesLessonAndPreventsIndependentResult() {
        val store = store()
        val session = TrainingSession(Lessons.all[3], store)
        assertEquals(Attempt.WRONG, session.submit("d5f4"))
        assertEquals(1, store.get(session.lesson.id).mistakes)
        session.retry()
        session.submit("d5c7")
        assertFalse(store.get(session.lesson.id).independent)
        assertTrue(PracticeScheduler.mistakes(store).any { it.id == session.lesson.id })
    }
    @Test fun resultsSurviveNewStoreAndDuplicateSubmissionIsIgnored() {
        val file = folder.newFile()
        val store = ProgressStore(file)
        val lesson = Lessons.all[3]
        val session = TrainingSession(lesson, store)
        assertEquals(Attempt.CORRECT, session.submit("d5c7"))
        assertEquals(Attempt.FINISHED, session.submit("d5c7"))
        val loaded = ProgressStore(file)
        assertTrue(loaded.get(lesson.id).independent)
        assertEquals(1, loaded.all().values.count { it.independent })
    }
    @Test fun schedulingPrioritizesUnresolvedMistakesAndWorksWithoutDiagnosis() {
        val store = store()
        assertEquals(6, PracticeScheduler.today(store).size)
        store.record(Lessons.all[10].id, mistake = true)
        val today = PracticeScheduler.today(store)
        assertEquals(Lessons.all[10].id, today.first().id)
        assertEquals(6, today.map { it.id }.distinct().size)
        store.record(Lessons.all[10].id, independent = true)
        assertFalse(PracticeScheduler.mistakes(store).any { it.id == Lessons.all[10].id })
    }
    @Test fun completedBasicsDoNotCrowdOutUnseenTacticalLessons() {
        val store = store()
        Lessons.all.filter { it.topic == Topic.SAFETY || it.topic == Topic.MATE }.forEach { store.record(it.id, independent = true) }
        val today = PracticeScheduler.today(store)
        assertEquals(6, today.size)
        assertTrue(today.all { !store.get(it.id).independent })
    }
    @Test fun retiredMirrorRecordsDoNotReappearInPractice() {
        val store = store()
        store.record("fork-king-queen-black", independent = true, mistake = true)
        assertFalse(PracticeScheduler.today(store).any { it.id.endsWith("-black") })
        assertFalse(PracticeScheduler.mistakes(store).any { it.id.endsWith("-black") })
        assertEquals(0, Lessons.all.count { store.get(it.id).independent })
        assertTrue(store.get("fork-king-queen-black").independent)
    }
    @Test fun freshDailyPracticeIncludesCalculationAndTrapInsteadOfOnlyBasics() {
        val today = PracticeScheduler.today(store())
        assertEquals(2, today.count { it.stage == LessonStage.CALCULATE })
        assertEquals(2, today.count { it.stage == LessonStage.TRAP })
        assertEquals(2, today.count { it.stage == LessonStage.RECOGNIZE })
        assertEquals(6, today.map { it.topic }.distinct().size)
    }
    @Test fun dailyTopicsStayVariedWhenOneTopicNeededHelpBefore() {
        val store = store()
        Lessons.all.filter { it.topic == Topic.PIN }.forEach { store.record(it.id, assisted = true) }
        val today = PracticeScheduler.today(store)
        assertEquals(6, today.map { it.topic }.distinct().size)
    }

}
