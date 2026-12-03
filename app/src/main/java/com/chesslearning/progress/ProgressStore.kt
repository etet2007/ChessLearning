package com.chesslearning.progress

import java.io.File
import java.util.Properties

data class Progress(val independent: Boolean = false, val assisted: Boolean = false, val mistakes: Int = 0, val needsReview: Boolean = false, val visits: Int = 0)
class ProgressStore(private val file: File) {
    private val records = mutableMapOf<String, Progress>()
    var error: String? = null
        private set
    init {
        if (file.exists()) runCatching {
            val properties = Properties().apply { file.inputStream().use { load(it) } }
            for (id in properties.stringPropertyNames()) {
                val values = properties.getProperty(id).split(',')
                if (values.size == 5) records[id] = Progress(values[0] == "1", values[1] == "1", values[2].toInt().coerceAtLeast(0), values[3] == "1", values[4].toInt().coerceAtLeast(0))
            }
        }.onFailure { error = "学习记录读取失败，本次仍可练习。" }
    }
    fun get(id: String): Progress = records[id] ?: Progress()
    fun record(id: String, independent: Boolean = false, assisted: Boolean = false, mistake: Boolean = false) {
        val old = get(id)
        records[id] = old.copy(independent = old.independent || independent, assisted = old.assisted || assisted,
            mistakes = old.mistakes + if (mistake) 1 else 0,
            needsReview = if (independent) false else old.needsReview || mistake,
            visits = old.visits + 1)
        runCatching {
            file.parentFile?.mkdirs()
            val properties = Properties()
            for ((key, value) in records) properties[key] = listOf(if (value.independent) 1 else 0, if (value.assisted) 1 else 0, value.mistakes, if (value.needsReview) 1 else 0, value.visits).joinToString(",")
            val temp = File(file.path + ".tmp")
            temp.outputStream().use { properties.store(it, "Chess learning progress") }
            check(temp.renameTo(file)) { "Could not save progress" }
            error = null
        }.onFailure { error = "进度暂未保存到设备，请稍后重试。" }
    }
    fun all(): Map<String, Progress> = records.toMap()
}
