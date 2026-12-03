package com.chesslearning.training

enum class Topic(val label: String) { SAFETY("落子安全"), FORK("双攻"), PIN("牵制"), MATE("一步将杀"), THREAT("应对威胁"), PLAN("开局与改善棋子"), SKEWER("串击"), DISCOVERY("闪击") }
enum class LessonStage(val label: String, val description: String) {
    RECOGNIZE("认机会", "先看对手威胁，再找到符合目标的一步"),
    CALCULATE("算后续", "对手会回应，继续检查安全并完成后续"),
    TRAP("辨陷阱", "检查保护、反击与合法性，别被表面机会误导")
}
data class Lesson(
    val id: String,
    val topic: Topic,
    val title: String,
    val fen: String,
    val prompt: String,
    val hints: List<String>,
    val answers: List<String>,
    val explanation: String,
    val demonstration: List<String> = emptyList(),
    val pinnedRecapture: String? = null,
    val wrongLine: List<String> = emptyList(),
    val stage: LessonStage = LessonStage.RECOGNIZE,
    val solutionLines: List<List<String>> = emptyList(),
    val mixedPrompt: String? = null,
    val followUpPrompt: String? = null,
    val forkTargets: List<String> = emptyList(),
    val illegalTemptations: List<String> = emptyList(),
    val minimumGain: Int? = null
) {
    val lines: List<List<String>> get() = solutionLines.ifEmpty { answers.map { listOf(it) } }
}
