package com.chesslearning.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.chesslearning.LearningViewModel
import com.chesslearning.endgame.*
import com.github.bhlangonijr.chesslib.Side

@Composable fun EndgameListScreen(vm: LearningViewModel) {
    SmallLabel("残局训练 / 将杀与升变")
    SectionTitle("优势，怎么赢下来？")
    Text("这里练习怎样把优势赢下来：后王将杀、车王将杀和王兵升变。固定局面可自由落子。", color = Muted)
    SmallLabel("这些是 APP 自行编写的独立残局练习，完成结果不计入战术题统计。")
    Endgames.all.forEachIndexed { index, exercise -> EntryCard(exercise.title, exercise.tips.first(), "0${index + 1}  /  ${if (exercise.goal == EndgameGoal.MATE) "目标：将杀" else "目标：升变"}") { vm.startEndgame(exercise) } }
}

@Composable fun EndgameScreen(vm: LearningViewModel) {
    val revision = vm.revision
    val session = vm.endgame ?: return
    StudyLayout(
        heading = {
            SmallLabel("残局训练 / 自由落子")
            SectionTitle(session.exercise.title)
            SmallLabel(if (vm.thinking) "对手正在思考…" else if (session.result != EndgameResult.ACTIVE) "本局已结束" else if (session.rules.board.sideToMove == session.learner) "轮到你 · 点棋子，再点目标格" else "轮到对手")
        },
        board = {
            ChessBoard(session.rules, blackView = session.learner == Side.BLACK, selected = vm.selected, lastMove = vm.lastMove,
                enabled = !vm.thinking && session.result == EndgameResult.ACTIVE, tick = revision, onSquare = vm::clickSquare)
        },
        details = {
            if (session.message.isNotEmpty()) InfoCard(session.message)
            InfoCard(session.exercise.tips.mapIndexed { index, tip -> "${index + 1}. $tip" }.joinToString("\n"))
            SmallLabel("对手使用本机简单搜索，只用于这几个小残局，不代表真实棋力。")
            vm.store.error?.let { InfoCard(it) }
        },
        actions = {
            OutlinedButton(onClick = vm::restartEndgame, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)) { Text("重新开始") }
        }
    )
}
