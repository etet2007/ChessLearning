package com.chesslearning.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chesslearning.LearningViewModel
import com.chesslearning.training.Attempt
import com.chesslearning.training.Topic
import com.github.bhlangonijr.chesslib.Side

@Composable fun PracticeScreen(vm: LearningViewModel) {
    val revision = vm.revision
    val session = vm.session ?: return
    val lesson = session.lesson
    val batchLabel = if (vm.dailyActive && vm.dailyDate != vm.daily.dateKey) "上次练习" else vm.batchLabel
    val progress = vm.store.get(lesson.id)
    val history = when {
        progress.needsReview -> if (progress.independent) "待复练（曾完成）" else "待复练"
        progress.independent -> "已独立完成"
        progress.assisted -> "帮助后完成"
        else -> "未练习"
    }
    val complete = session.solved || session.showingAnswer
    val black = lesson.fen.substringAfter(' ').startsWith("b")
    val demo = vm.demoRules
    StudyLayout(
        heading = {
            SmallLabel("${batchLabel}  ·  ${vm.index + 1} / ${vm.batch.size}" + if (vm.themed && !vm.batchLabel.contains(lesson.stage.label)) " · ${lesson.stage.label}" else "")
            LinearProgressIndicator(progress = { vm.index.toFloat() / vm.batch.size }, modifier = Modifier.fillMaxWidth(), color = Green)
            SectionTitle(if (vm.themed || complete) lesson.title else if (session.totalLearnerSteps > 1) "观察局面，算清后续" else "观察局面，找到一步")
            Text(if (!complete && session.learnerStep > 1) if (vm.themed) lesson.followUpPrompt ?: "继续完成题目目标。" else "对手已经回应。继续落子，兑现刚才的机会。"
                else if (vm.themed || complete) lesson.prompt else lesson.mixedPrompt ?: when (lesson.topic) {
                Topic.SAFETY -> "有棋子受到攻击。把它移到安全的格子。"
                Topic.FORK -> "轮到你走。找出能获得子力优势的一步。"
                Topic.PIN -> "有没有看似被保护、实际上能安全吃掉的兵？"
                Topic.MATE -> "找到一步将杀，让对方无法解围。"
                Topic.THREAT, Topic.PLAN, Topic.SKEWER, Topic.DISCOVERY -> lesson.prompt
            }, color = Green, fontSize = 15.sp, lineHeight = 21.sp)
            if (!complete && session.totalLearnerSteps > 1) SmallLabel("需要你走 ${session.totalLearnerSteps} 步 · 当前第 ${session.learnerStep} 步；对手按示范回应")
            SmallLabel("${if (black) "你执黑" else "你执白"} · 学习题 · 本题记录：$history")
        },
        board = {
            ChessBoard(demo ?: session.rules, blackView = black, selected = vm.selected,
                lastMove = if (demo != null && vm.demoStep > 0) vm.demoMoves[vm.demoStep - 1] else vm.lastMove,
                enabled = !complete && demo == null, tick = revision,
                feedback = if (demo != null) null else when {
                    session.showingAnswer -> "答案示范"
                    vm.lastAttempt == Attempt.CORRECT -> "✓ 走对了"
                    vm.lastAttempt == Attempt.WRONG -> "✕ 走错了"
                    vm.lastAttempt == Attempt.INVALID -> "! 这步不能走"
                    else -> null
                },
                feedbackColor = when (vm.lastAttempt) {
                    Attempt.CORRECT, Attempt.CONTINUE -> Color(0xFF22633E)
                    Attempt.WRONG, Attempt.INVALID -> Color(0xFFAD322C)
                    else -> Color(0xFF365D78)
                }, onSquare = vm::clickSquare)
        },
        details = {
            if (demo != null) {
                InfoCard("示例回放 ${vm.demoStep} / ${vm.demoMoves.size} 步\n这是一条示范变化，不代表对手只能这样走。")
            } else {
                if (session.feedback.isNotEmpty()) InfoCard(session.feedback, if (session.solved) Color(0xFFE3EDDA) else Color(0xFFF0E9D9))
                if (session.hintsUsed > 0) InfoCard(lesson.hints.take(session.hintsUsed).mapIndexed { i, hint -> "${i + 1}. $hint" }.joinToString("\n"))
                if (complete) {
                    SmallLabel("${lesson.topic.label} · 题目讲解")
                    Text(lesson.explanation, color = Green, lineHeight = 24.sp)
                    if (lesson.demonstration.isNotEmpty()) OutlinedButton(onClick = { vm.showDemo(lesson.demonstration) }, modifier = Modifier.fillMaxWidth()) { Text("演示对手回应与后续") }
                } else {
                    if (session.hadMistake && lesson.wrongLine.isNotEmpty()) {
                        TextButton(onClick = { vm.showDemo(lesson.wrongLine) }, modifier = Modifier.fillMaxWidth()) { Text("看一种错误的后果") }
                    }
                    SmallLabel(if (session.revealed || session.hintsUsed > 0 || session.hadMistake) "本题的帮助或试错会单独记录。" else "不用提示完成，记为本次独立完成。")
                }
            }
            vm.store.error?.let { InfoCard(it) }
            if (vm.dailyActive) vm.daily.error?.let { InfoCard(it) }
        },
        actions = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    demo != null -> {
                        OutlinedButton(onClick = vm::closeDemo, modifier = Modifier.weight(1f)) { Text("返回题目") }
                        PrimaryButton("看下一步", modifier = Modifier.weight(1f), enabled = vm.demoStep < vm.demoMoves.size) { vm.advanceDemo() }
                    }
                    complete -> {
                        OutlinedButton(onClick = vm::retry, modifier = Modifier.weight(1f)) { Text("再试一次") }
                        PrimaryButton(if (vm.index + 1 == vm.batch.size) "查看本次结果" else "下一题", modifier = Modifier.weight(1f)) { vm.next() }
                    }
                    else -> {
                        OutlinedButton(onClick = vm::hint, modifier = Modifier.weight(1f).heightIn(min = 50.dp), enabled = session.hintsUsed < lesson.hints.size) { Text("给我提示") }
                        TextButton(onClick = vm::reveal, modifier = Modifier.weight(1f).heightIn(min = 50.dp)) { Text("看答案") }
                    }
                }
            }
        }
    )
}

@Composable fun SummaryScreen(vm: LearningViewModel) {
    SmallLabel("${vm.batchLabel}  /  本次学习练习结果")
    Text("又看清了\n几步棋。", fontSize = 36.sp, lineHeight = 44.sp, fontWeight = FontWeight.Bold, color = Green)
    InfoCard("独立完成：${vm.batchIndependent} 题\n帮助后完成：${vm.batchAssisted} 题\n只看了答案：${vm.batchRevealed} 题")
    if (vm.diagnostic) {
        SectionTitle("这几道题里，你的表现")
        vm.diagnosisResults().forEach { Text(it, color = Green, lineHeight = 24.sp) }
        SmallLabel("这只是小样本练习结果，不是棋力评级。后续今日练习会优先安排待复练题。")
    } else InfoCard("下一次做混合练习，看看没有主题提示时，你还能不能发现机会。")
    PrimaryButton("回到首页") { vm.themed = false; vm.back() }
    if (vm.themed) TextButton(onClick = vm::back, modifier = Modifier.fillMaxWidth()) { Text("返回主题") }
}
