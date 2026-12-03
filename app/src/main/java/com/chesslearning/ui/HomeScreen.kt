package com.chesslearning.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chesslearning.LearningViewModel
import com.chesslearning.Screen
import com.chesslearning.training.*

@Composable fun HomeScreen(vm: LearningViewModel) {
    val revision = vm.revision
    val practiced = vm.daily.practicedCount
    val solved = vm.daily.solvedCount
    val dailyStatus = when {
        practiced == 0 -> "今日未开始"
        practiced == 6 && solved == 6 -> "今日已完成 · 可再次复练"
        practiced == 6 -> "今日已练完 · 有题只看了答案"
        else -> "今日已练 $practiced 题 · 其中完成 $solved 题"
    }
    SmallLabel("棋步练习  /  每天一小局")
    Text("每一步，先看清。", fontSize = 26.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, color = Green)
    Text("少丢棋子，抓住机会，把优势赢下来。", color = Muted, fontSize = 15.sp, lineHeight = 24.sp)
    SmallLabel("落子前：看威胁 → 找机会 → 改善棋子 → 检查安全")
    if (!vm.diagnosisDone && !vm.diagnosisSkipped) {
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("先做个小诊断", fontWeight = FontWeight.Bold, color = Green)
                SmallLabel("6 道题，不计时。看看你现在容易漏掉什么。")
                Row {
                    TextButton(onClick = { vm.startPractice(Lessons.diagnostic, "小诊断", isDiagnosis = true) }) { Text("开始诊断") }
                    TextButton(onClick = { vm.diagnosisSkipped = true }) { Text("先跳过") }
                }
            }
        }
    }
    EntryCard("今日练习", "从全部主题选 6 题 · 防守、选步与战术", dailyStatus, dark = true) { vm.startDailyPractice() }
    vm.daily.error?.let { InfoCard(it) }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val tactical: @Composable ColumnScope.() -> Unit = {
            SmallLabel("课程学习与做题")
            EntryCard("开局与实战思考", "29 课知识与自检 · 用棋盘理解每步目的", "从开局选择，到威胁检查与复盘") { vm.screen = Screen.STUDIES }
            EntryCard("学习课程", "8 个主题 · 78 道题 · 先看威胁，再选好棋", "02  /  按主题学") { vm.screen = Screen.TOPICS }
            val mistakes = PracticeScheduler.mistakes(vm.store)
            EntryCard("错题再练", if (mistakes.isEmpty()) "目前没有待复练的学习题。" else "还有 ${mistakes.size} 道学习题待复练。", "03  /  学习题复练") {
                if (mistakes.isNotEmpty()) vm.startPractice(mistakes.take(6), "错题再练")
            }
            SmallLabel("今日练习和错题再练共用学习题库；同一题只记一份完成记录。")
        }
        val games: @Composable ColumnScope.() -> Unit = {
            SmallLabel("残局与实战")
            EntryCard("残局训练", "后王、车王将杀与王兵升变 · 从固定残局开始", "04  /  将杀与升变") { vm.screen = Screen.ENDGAMES }
            EntryCard("人机对战", "从开局下完整一局 · 胜率预估 · 电脑建议走法", "05  /  完整对局") { vm.screen = Screen.GAME_SETUP }
            SmallLabel("残局训练和人机对局不计入学习题的独立完成数。")
        }
        if (maxWidth >= 720.dp) {
            Row(Modifier.fillMaxWidth().testTag("home-two-pane"), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp), content = tactical)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp), content = games)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                tactical()
                games()
            }
        }
    }
    TextButton(onClick = { vm.startPractice(Lessons.diagnostic, "小诊断", isDiagnosis = true) }, modifier = Modifier.fillMaxWidth()) { Text("重新做战术小诊断") }
    SmallLabel("学习记录只存在本机。独立完成题目不等于实际对局水平。")
}
