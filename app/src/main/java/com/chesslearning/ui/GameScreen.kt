package com.chesslearning.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.chesslearning.LearningViewModel
import com.chesslearning.game.*
import com.github.bhlangonijr.chesslib.Side
import java.util.Locale

@Composable fun GameSetupScreen(vm: LearningViewModel) {
    var side by remember { mutableStateOf(Side.WHITE) }
    var difficulty by remember { mutableStateOf(Difficulty.BEGINNER) }
    SmallLabel("人机对战 / 离线实战")
    SectionTitle("下完整的一局。")
    Text("从标准开局开始，可以悔棋，也可以请电脑帮你找走法。", color = Muted)
    SmallLabel("选择你的棋子")
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Side.entries.forEach { value -> FilterChip(selected = side == value, onClick = { side = value }, label = { Text(if (value == Side.WHITE) "执白" else "执黑") }) }
    }
    SmallLabel("电脑难度")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Difficulty.entries.forEach { value -> FilterChip(selected = difficulty == value, onClick = { difficulty = value }, label = { Text(value.label) }) }
    }
    Button(onClick = { vm.startGame(side, difficulty) }, modifier = Modifier.fillMaxWidth()) { Text("开始新对局") }
    vm.game?.let {
        OutlinedButton(onClick = vm::continueGame, modifier = Modifier.fillMaxWidth()) { Text("继续上次对局") }
        SmallLabel("上次：${if (it.learner == Side.WHITE) "执白" else "执黑"} · ${it.difficulty.label} · 已走 ${it.moves.size} 步")
    }
    InfoCard("胜率来自引擎的局面模型，展示胜、和、负三种结果；它不是根据你的棋力预测的实际胜率。提示使用完整分析强度，与电脑难度分开。")
    SmallLabel("Stockfish 19 · 本机分析 · 对局自动保存在这台设备")
}

@Composable fun GameScreen(vm: LearningViewModel) {
    val tick = vm.revision
    val game = vm.game ?: return
    val replay = vm.replayPly
    val rules = if (replay == null) game.rules else game.positionAt(replay)
    val ready = replay == null && !vm.thinking && !vm.analyzing && vm.gameError == null
    var confirmRestart by remember { mutableStateOf(false) }
    val resultText = when (game.result) {
        GameResult.WON -> "你赢了 · 将杀"
        GameResult.LOST -> "电脑获胜 · 将杀"
        GameResult.DRAW -> if (game.rules.stalemate()) "和棋 · 逼和" else "和棋 · 重复局面或其他和棋条件"
        GameResult.ACTIVE -> when {
            vm.thinking -> "电脑正在思考…"
            game.rules.board.sideToMove != game.learner -> "电脑待重试"
            else -> "轮到你 · 点棋子，再点目标格"
        }
    }
    StudyLayout(
        heading = {
            SmallLabel("人机对战 / 你执${if (game.learner == Side.WHITE) "白" else "黑"} · ${game.difficulty.label}")
            Text(if (replay != null) "回看第 $replay / ${game.moves.size} 步" else resultText,
                color = Green, modifier = if (ready) Modifier.testTag("game-ready") else Modifier)
            if (replay == null) Evaluation(vm, game)
        },
        board = {
            ChessBoard(rules, blackView = game.learner == Side.BLACK,
                selected = if (replay == null) vm.selected else null,
                lastMove = if (replay == null) vm.lastMove else game.moves.getOrNull(replay - 1),
                enabled = replay == null && !vm.thinking && game.result == GameResult.ACTIVE && game.rules.board.sideToMove == game.learner,
                tick = tick, onSquare = vm::clickSquare, suggestedMove = if (replay == null) vm.gameHint else null)
        },
        details = {
            vm.gameMessage?.let { InfoCard(it) }
            vm.gameError?.let { InfoCard(it); TextButton(onClick = vm::refreshGame) { Text("重试电脑分析") } }
            if (replay == null) vm.gameHint?.let { move ->
                val from = move.take(2)
                val to = move.substring(2, 4)
                val promotion = if (move.length == 5) "，升变为" + when (move.last()) { 'q' -> "后"; 'r' -> "车"; 'b' -> "象"; else -> "马" } else ""
                Column(Modifier.testTag("game-hint")) {
                    InfoCard("电脑认为最优：${pieceName(rules.piece(from))} $from → $to$promotion\n棋盘蓝框标出起点和终点。满强度分析约 3 秒，深度 ${vm.gameAnalysis?.depth ?: 0} 层；有限搜索下的建议。")
                }
            }
            Text(if (game.moves.isEmpty()) "尚未落子" else game.moves.chunked(2).mapIndexed { index, pair -> "${index + 1}. ${pair.joinToString("  ")}" }.joinToString("   "),
                color = Muted, modifier = Modifier.testTag("game-moves"))
            SmallLabel(if (replay != null) "回看不会改变对局；回到对局后可以继续。" else "胜 / 和 / 负是 Stockfish 自对弈模型的局面估计，不是你对当前电脑难度的实际胜率。")
        },
        actions = {
            if (replay == null) {
                Button(onClick = vm::showGameHint, enabled = !vm.thinking && !vm.analyzing && game.result == GameResult.ACTIVE && vm.gameAnalysis?.bestMove != null,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(if (vm.analyzing) "正在分析最优步…" else "电脑认为最优步") }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = vm::undoGame, enabled = game.moves.size > if (game.learner == Side.BLACK) 1 else 0, modifier = Modifier.weight(1f)) { Text("悔棋") }
                    OutlinedButton(onClick = { vm.replayGame(game.moves.size) }, enabled = game.moves.isNotEmpty(), modifier = Modifier.weight(1f)) { Text("回看") }
                    OutlinedButton(onClick = { confirmRestart = true }, modifier = Modifier.weight(1f)) { Text("重开") }
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { vm.replayGame(0) }, modifier = Modifier.weight(1f)) { Text("回到开局") }
                    TextButton(onClick = { vm.replayGame(replay - 1) }, enabled = replay > 0, modifier = Modifier.weight(1f)) { Text("上一步") }
                    TextButton(onClick = { vm.replayGame(replay + 1) }, enabled = replay < game.moves.size, modifier = Modifier.weight(1f)) { Text("下一步") }
                }
                Button(onClick = vm::leaveReplay, modifier = Modifier.fillMaxWidth()) { Text("回到对局") }
            }
        }
    )
    if (confirmRestart) AlertDialog(onDismissRequest = { confirmRestart = false }, title = { Text("重新开始这局？") },
        text = { Text("当前走法会清除，沿用本局的执棋颜色和电脑难度。") },
        confirmButton = { TextButton(onClick = { confirmRestart = false; vm.restartGame() }) { Text("确认重开") } },
        dismissButton = { TextButton(onClick = { confirmRestart = false }) { Text("继续下棋") } })
}

@Composable private fun Evaluation(vm: LearningViewModel, game: GameSession) {
    val terminal = when (game.result) {
        GameResult.WON -> Wdl(1000, 0, 0)
        GameResult.LOST -> Wdl(0, 0, 1000)
        GameResult.DRAW -> Wdl(0, 1000, 0)
        GameResult.ACTIVE -> null
    }
    val wdl = terminal ?: vm.gameAnalysis?.wdl
    if (wdl == null) {
        SmallLabel(if (vm.thinking || vm.analyzing) "局面胜率：分析中…" else "局面胜率：暂不可用")
    } else {
        fun percent(value: Int) = String.format(Locale.CHINA, "%.1f%%", value / 10.0)
        Text("${if (terminal == null) "局面预估" else "本局结果"}  胜 ${percent(wdl.win)} · 和 ${percent(wdl.draw)} · 负 ${percent(wdl.loss)}", color = Green)
        Row(Modifier.fillMaxWidth().height(6.dp)) {
            if (wdl.win > 0) Box(Modifier.weight(wdl.win.toFloat()).fillMaxHeight().background(Green))
            if (wdl.draw > 0) Box(Modifier.weight(wdl.draw.toFloat()).fillMaxHeight().background(Muted.copy(alpha = .35f)))
            if (wdl.loss > 0) Box(Modifier.weight(wdl.loss.toFloat()).fillMaxHeight().background(androidx.compose.ui.graphics.Color(0xFFB76B56)))
        }
    }
    if (terminal == null) vm.gameAnalysis?.let { a ->
        SmallLabel(when {
            a.mateIn != null -> if (a.mateIn > 0) "你有约 ${a.mateIn} 步将杀的路线" else "对手有约 ${-a.mateIn} 步将杀的路线"
            a.centipawns != null -> "你的局面评分 ${String.format(Locale.CHINA, "%+.2f", a.centipawns / 100.0)} · 分析 ${a.depth} 层"
            else -> ""
        })
    }
}
