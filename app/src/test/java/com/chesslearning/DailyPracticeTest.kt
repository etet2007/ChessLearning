package com.chesslearning

import com.chesslearning.progress.ProgressStore
import com.chesslearning.training.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DailyPracticeTest {
    @get:Rule val folder = TemporaryFolder()
    @Test fun dailyListAndResultsSurviveRestartAndResetOnNextDay() {
        val progress = ProgressStore(folder.newFile())
        val file = folder.newFile()
        val daily = DailyPractice(file, progress) { "2026-10-02" }
        val ids = daily.lessons().map { it.id }
        daily.record(ids.first(), DailyResult.INDEPENDENT)
        progress.record(ids.first(), independent = true)
        val loaded = DailyPractice(file, progress) { "2026-10-02" }
        assertEquals(ids, loaded.lessons().map { it.id })
        assertEquals(DailyResult.INDEPENDENT, loaded.result(ids.first()))
        assertEquals(1, loaded.practicedCount)
        val tomorrow = DailyPractice(file, progress) { "2026-10-03" }
        assertEquals(0, tomorrow.practicedCount)
        assertNull(tomorrow.result(ids.first()))
        assertTrue(progress.get(ids.first()).independent)
    }
    @Test fun lookingAtAnswerIsVisibleButDoesNotCountAsSolvedAndCannotEraseBetterResult() {
        val daily = DailyPractice(folder.newFile(), ProgressStore(folder.newFile())) { "2026-10-02" }
        val id = daily.lessons().first().id
        daily.record(id, DailyResult.REVEALED)
        assertEquals(1, daily.practicedCount)
        assertEquals(0, daily.solvedCount)
        daily.record(id, DailyResult.ASSISTED)
        assertEquals(1, daily.solvedCount)
        daily.record(id, DailyResult.INDEPENDENT)
        daily.record(id, DailyResult.REVEALED)
        assertEquals(DailyResult.INDEPENDENT, daily.result(id))
    }    @Test fun overnightSessionCannotMarkTheNewDayAsCompleted() {
        var day = "2026-10-02"
        val daily = DailyPractice(folder.newFile(), ProgressStore(folder.newFile())) { day }
        val id = daily.lessons().first().id
        val originalDay = daily.dateKey
        day = "2026-10-03"
        daily.record(id, DailyResult.INDEPENDENT, originalDay)
        assertEquals(0, daily.practicedCount)
        assertNull(daily.result(id))
    }
    @Test fun repeatingSameResultRetriesFailedDiskWrite() {
        val file = folder.newFile()
        val daily = DailyPractice(file, ProgressStore(folder.newFile())) { "2026-10-02" }
        val id = daily.lessons().first().id
        val blockedTemp = java.io.File(file.path + ".tmp")
        assertTrue(blockedTemp.mkdir())
        daily.record(id, DailyResult.INDEPENDENT)
        assertNotNull(daily.error)
        assertTrue(blockedTemp.delete())
        daily.record(id, DailyResult.INDEPENDENT)
        assertNull(daily.error)
        assertEquals(DailyResult.INDEPENDENT, DailyPractice(file, ProgressStore(folder.newFile())) { "2026-10-02" }.result(id))
    }

}
