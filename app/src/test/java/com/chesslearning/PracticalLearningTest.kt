package com.chesslearning

import com.chesslearning.chess.ChessRules
import com.chesslearning.course.CourseTopics
import com.chesslearning.progress.ProgressStore
import com.chesslearning.training.*
import com.github.bhlangonijr.chesslib.PieceType
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PracticalLearningTest {
    @get:Rule val folder = TemporaryFolder()
    @Test fun developmentAcceptsBothCentralKnightSquaresButRejectsEdge() {
        val lesson = Lessons.all.firstOrNull { it.id == "plan-knight" }
        assertNotNull("Missing practical development lesson", lesson)
        for (move in listOf("b1c3", "g1f3")) {
            val store = ProgressStore(folder.newFile())
            assertEquals(Attempt.CORRECT, TrainingSession(lesson!!, store).submit(move))
            assertTrue(store.get(lesson.id).independent)
        }
        val store = ProgressStore(folder.newFile())
        assertEquals(Attempt.WRONG, TrainingSession(lesson!!, store).submit("b1a3"))
        assertTrue(PracticeScheduler.mistakes(store).any { it.id == lesson.id })
    }
    @Test fun newCoursesHavePlayableExamplesAndNoEmptyPracticeEntrances() {
        assertEquals(8, CourseTopics.all.size)
        for (course in CourseTopics.all) {
            assertTrue(course.id, course.practiceLessons().isNotEmpty())
            val example = course.practiceLessons().first { it.id == course.exampleLessonId }
            assertTrue(course.id, ChessRules(example.fen).play(example.answers.first()))
        }
    }
    @Test fun everyTopicCanReachDailyPracticeAfterOtherTopicsAreCompleted() {
        for (course in CourseTopics.all) {
            val store = ProgressStore(folder.newFile())
            Lessons.all.filter { it.topic != course.practiceTopic }.forEach { store.record(it.id, independent = true) }
            val today = PracticeScheduler.today(store)
            assertEquals(6, today.size)
            assertTrue("Unseen ${course.id} excluded", today.any { it.topic == course.practiceTopic })
        }
    }
    @Test fun defensiveAnswersRemoveImmediateMateAndIgnoredThreatReallyMates() {
        for (id in listOf("threat-backrank", "threat-ignore-mate")) {
            val lesson = Lessons.all.first { it.id == id }
            assertTrue("$id must accept safe double pawn steps", lesson.answers.containsAll(listOf("f2f4", "g2g4", "h2h4")))
        }
        for (id in listOf("threat-backrank", "threat-diagonal", "threat-ignore-mate")) {
            val lesson = Lessons.all.first { it.id == id }
            for (answer in lesson.answers) {
                val position = ChessRules(lesson.fen)
                assertTrue(position.play(answer))
                for (reply in position.legalMoves()) {
                    val next = position.copy()
                    next.play(reply)
                    assertFalse("$id: $answer permits mate $reply", next.mate())
                }
            }
        }
        val ignored = Lessons.all.first { it.id == "threat-ignore-mate" }
        val position = ChessRules(ignored.fen)
        ignored.wrongLine.forEach { assertTrue(position.play(it)) }
        assertTrue(position.mate())
    }
    @Test fun newSafetySolutionsLeaveMovingPieceOnUnattackedSquare() {
        for (lesson in Lessons.all.filter { it.topic == Topic.SAFETY && it in PracticalLessons.additions }) {
            for (line in lesson.lines) {
                val position = ChessRules(lesson.fen)
                for ((index, move) in line.withIndex()) {
                    assertTrue(position.play(move))
                    if (index % 2 == 0) assertFalse("${lesson.id}: $move", position.attacked(move.substring(2, 4), position.board.sideToMove))
                }
            }
        }
    }
    @Test fun forcingSkewersAndDiscoveriesKeepQueenCaptureAfterEveryReply() {
        val ids = listOf("skewer-rook", "skewer-bishop", "skewer-black-rook", "skewer-long-diagonal", "skewer-safe-distance",
            "discovery-bishop", "discovery-knight", "discovery-rook-bishop", "discovery-black-bishop")
        for (id in ids) {
            val lesson = Lessons.all.first { it.id == id }
            for (answer in lesson.answers) {
                val position = ChessRules(lesson.fen)
                assertTrue(position.play(answer))
                assertTrue("$id must force check", position.board.isKingAttacked)
                for (reply in position.legalMoves()) {
                    val next = position.copy()
                    next.play(reply)
                    val queenCaptures = next.legalMoves().filter { next.piece(it.substring(2, 4)).pieceType == PieceType.QUEEN }
                    assertTrue("$id: $reply prevents queen capture", queenCaptures.isNotEmpty())
                }
            }
        }
    }
    @Test fun discoveryAcceptsEquivalentRoutesAndEliminatingRookAttacker() {
        val bishop = Lessons.all.first { it.id == "discovery-bishop" }
        assertTrue(bishop.answers.containsAll(listOf("e4c2", "e4c6")))
        for ((id, starts) in listOf(
            "discovery-rook-bishop" to listOf("c2c1", "c2c3", "c2c4", "c2c5", "c2c6", "c2c7"),
            "discovery-black-bishop" to listOf("d5b3", "d5c4", "d5e6", "d5f7"))) {
            val lesson = Lessons.all.first { it.id == id }
            for (start in starts) {
                val session = TrainingSession(lesson, ProgressStore(folder.newFile()))
                assertEquals("$id: $start", Attempt.CONTINUE, session.submit(start))
                assertFalse(session.solved)
                val line = lesson.lines.first { it.first() == start }
                assertEquals(Attempt.CORRECT, session.submit(line.last()))
            }
        }
        val save = Lessons.all.first { it.id == "discovery-save-rook" }
        assertEquals(Attempt.CORRECT, TrainingSession(save, ProgressStore(folder.newFile())).submit("a1b1"))
    }
}
