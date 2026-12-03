package com.chesslearning.training

import com.chesslearning.progress.ProgressStore
import java.io.File
import java.time.LocalDate
import java.util.Properties

enum class DailyResult(val label: String) { REVEALED("只看了答案"), ASSISTED("帮助后完成"), INDEPENDENT("独立完成") }

/** Stable local-day list; daily outcomes are separate from lifetime mastery. */
class DailyPractice(private val file: File, private val store: ProgressStore, private val date: () -> String = { LocalDate.now().toString() }) {
    private var day = ""
    private var ids = emptyList<String>()
    private val results = mutableMapOf<String, DailyResult>()
    var error: String? = null
        private set
    init {
        if (file.exists()) runCatching {
            val data = Properties().apply { file.inputStream().use { load(it) } }
            day = data.getProperty("date", "")
            ids = data.getProperty("ids", "").split(',').filter { it.isNotBlank() }
            for (id in ids) data.getProperty("result.$id")?.let { value ->
                DailyResult.entries.firstOrNull { it.name == value }?.let { results[id] = it }
            }
        }.onFailure { error = "今日练习记录读取失败。" }
    }
    private fun refresh() {
        val current = date()
        if (day != current || ids.size != 6 || ids.distinct().size != 6 || ids.any { id -> Lessons.all.none { it.id == id } }) {
            day = current
            ids = PracticeScheduler.today(store).map { it.id }
            results.clear()
            save()
        }
    }
    fun lessons(): List<Lesson> {
        refresh()
        return ids.map { id -> Lessons.all.first { it.id == id } }
    }
    fun result(id: String): DailyResult? { refresh(); return results[id] }
    val practicedCount: Int get() { refresh(); return results.size }
    val solvedCount: Int get() { refresh(); return results.values.count { it != DailyResult.REVEALED } }
    val dateKey: String get() = date()
    fun record(id: String, result: DailyResult, forDay: String = date()) {
        refresh()
        if (forDay != day || id !in ids) return
        val previous = results[id]
        if (previous == null || result.ordinal > previous.ordinal) {
            results[id] = result
        }
        if (error != null || previous == null || result.ordinal > previous.ordinal) save()
    }
    private fun save() {
        runCatching {
            file.parentFile?.mkdirs()
            val data = Properties().apply {
                setProperty("date", day); setProperty("ids", ids.joinToString(","))
                results.forEach { (id, result) -> setProperty("result.$id", result.name) }
            }
            val temp = File(file.path + ".tmp")
            temp.outputStream().use { data.store(it, "Daily chess practice") }
            check(temp.renameTo(file))
            error = null
        }.onFailure { error = "今日练习状态暂未保存，请稍后重试。" }
    }
}
