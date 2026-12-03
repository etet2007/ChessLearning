package com.chesslearning

import com.chesslearning.course.StudyLibrary
import com.github.bhlangonijr.chesslib.Piece
import org.junit.Assert.*
import org.junit.Test

class StudyLibraryTest {
    @Test fun openingDemonstrationsReplayBothCastlesAndBoundaries() {
        val italian = StudyLibrary.demosFor(15).first { it.id == "italian" }
        assertEquals(Piece.WHITE_KING, italian.position(9).piece("g1"))
        assertEquals(Piece.WHITE_ROOK, italian.position(9).piece("f1"))
        assertEquals(Piece.WHITE_KING, italian.position(-1).piece("e1"))
        assertEquals(italian.position(10).fen, italian.position(100).fen)
        val queens = StudyLibrary.demosFor(15).first { it.id == "queens" }
        assertEquals(Piece.BLACK_KING, queens.position(10).piece("g8"))
        assertEquals(Piece.BLACK_ROOK, queens.position(10).piece("f8"))
    }
    @Test fun dangerExamplesDistinguishMateAndSuccessfulDefense() {
        assertTrue(StudyLibrary.demos.first { it.id == "mate-warning" }.position(7).mate())
        assertTrue(StudyLibrary.demos.first { it.id == "king-safety" }.position(4).mate())
        val defended = StudyLibrary.demos.first { it.id == "mate-defense" }.position(10)
        assertFalse(defended.mate())
        assertFalse(defended.board.isKingAttacked)
    }
    @Test fun everyLinkedPracticeHasStableExistingIdsAndReadableSource() {
        assertEquals((1..29).toList(), StudyLibrary.chapters.map { it.page })
        for (chapter in StudyLibrary.chapters) {
            assertTrue(chapter.points.isNotEmpty())
            assertTrue(chapter.exercises.all { it.prompt.isNotBlank() && it.answer.isNotBlank() })
            assertTrue(chapter.sourceUrl.startsWith("https://"))
            if (chapter.practiceTopic != null) assertTrue(chapter.practiceLessons().isNotEmpty())
        }
        assertEquals(setOf(12,18), StudyLibrary.chapters.filter { it.limited }.map { it.page }.toSet())
        assertTrue(StudyLibrary.chapter(15).practiceLessons().all { it.id.startsWith("plan-") })
        assertTrue(StudyLibrary.chapter(21).practiceLessons().all { it.id.startsWith("threat-") })
        for (demo in StudyLibrary.demos) demo.position(demo.steps.size)
    }
}
