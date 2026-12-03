package com.chesslearning

import com.chesslearning.progress.ProgressStore
import com.chesslearning.training.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class MultiStepTrainingTest {
    @get:Rule val folder = TemporaryFolder()
    private val lesson get() = Lessons.all.first { it.id == "fork-calc-knight-rook" }
    @Test fun firstCorrectMoveWaitsForSecondMoveWithoutRecordingCompletion() {
        val store = ProgressStore(folder.newFile())
        val session = TrainingSession(lesson, store)
        session.submit("b4d5")
        assertFalse(session.solved)
        assertEquals(0, store.get(lesson.id).visits)
        assertEquals(com.github.bhlangonijr.chesslib.Piece.BLACK_KING, session.rules.piece("f7"))
        assertEquals(Attempt.CORRECT, session.submit("d5c7"))
        assertTrue(session.solved)
        assertTrue(store.get(lesson.id).independent)
        assertEquals(1, store.get(lesson.id).visits)
    }
    @Test fun wrongSecondMoveQueuesReviewAndCannotEarnIndependentResult() {
        val store = ProgressStore(folder.newFile())
        val session = TrainingSession(lesson, store)
        session.submit("b4d5")
        val before = session.rules.fen
        assertEquals(Attempt.WRONG, session.submit("d5b4"))
        assertEquals(before, session.rules.fen)
        session.submit("d5c7")
        assertTrue(session.solved)
        assertFalse(store.get(lesson.id).independent)
        assertTrue(store.get(lesson.id).assisted)
    }
    @Test fun revealAndRetryResetTheWholeLineAndRetainAssistance() {
        val store = ProgressStore(folder.newFile())
        val session = TrainingSession(lesson, store)
        session.submit("b4d5")
        session.reveal()
        assertEquals(com.github.bhlangonijr.chesslib.Piece.WHITE_KNIGHT, session.rules.piece("c7"))
        assertFalse(session.solved)
        session.retry()
        assertEquals(com.github.bhlangonijr.chesslib.Piece.WHITE_KNIGHT, session.rules.piece("b4"))
        session.submit("b4d5")
        session.submit("d5c7")
        assertTrue(session.solved)
        assertTrue(store.get(lesson.id).assisted)
        assertFalse(store.get(lesson.id).independent)
    }
    @Test fun allMultiStepLessonsCompleteOnlyAfterTheirFinalLearnerMove() {
        for (lesson in Lessons.all.filter { it.lines.first().size > 1 }) for (line in lesson.lines) {
            val store = ProgressStore(folder.newFile())
            val session = TrainingSession(lesson, store)
            for (step in line.indices.step(2)) {
                session.submit(line[step])
                assertEquals(lesson.id, step == line.lastIndex, session.solved)
                assertEquals(lesson.id, step == line.lastIndex, store.get(lesson.id).independent)
            }
        }
    }

    @Test fun alternativeQueenForkAndHorizontalRookDefenseAreAccepted() {
        assertTrue("b3b5" in Lessons.all.first { it.id == "fork-queen-knight" }.answers)
        for ((id, first, second) in listOf(
            Triple("fork-calc-queen", "c3c5", "c5d4"),
            Triple("pin-trap-capture-attacker", "a1a5", "a5b5")
        )) {
            val lesson = Lessons.all.first { it.id == id }
            val store = ProgressStore(folder.newFile())
            val session = TrainingSession(lesson, store)
            assertEquals(id, Attempt.CONTINUE, session.submit(first))
            assertFalse(session.solved)
            assertEquals(id, Attempt.CORRECT, session.submit(second))
            assertTrue(store.get(id).independent)
            assertFalse(lesson.followUpPrompt.orEmpty().contains(if (id.startsWith("fork")) "b4" else "b1"))
        }
    }
    @Test fun equivalentQueenFollowUpsAreAcceptedInMixedPractice() {
        for ((id, first, second) in listOf(
            Triple("pin-calc-rook-bishop", "b3a3", "a3e7")
        )) {
            val store = ProgressStore(folder.newFile())
            val session = TrainingSession(Lessons.all.first { it.id == id }, store)
            assertEquals(id, Attempt.CONTINUE, session.submit(first))
            assertEquals(id, Attempt.CORRECT, session.submit(second))
            assertTrue(store.get(id).independent)
        }
    }

}
