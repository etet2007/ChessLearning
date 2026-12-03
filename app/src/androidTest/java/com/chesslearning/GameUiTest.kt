package com.chesslearning

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.chesslearning.game.*
import com.github.bhlangonijr.chesslib.Side
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class GameUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private fun capture(name: String) {
        compose.waitForIdle()
        val context = InstrumentationRegistry.getInstrumentation()
        val bitmap = context.uiAutomation.takeScreenshot()
        try {
            File(context.targetContext.getExternalFilesDir(null), "$name.png").outputStream().use {
                bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
            }
        } finally { bitmap.recycle() }
    }
    private fun waitReady() = compose.waitUntil(20_000) {
        compose.onAllNodesWithTag("game-ready").fetchSemanticsNodes().isNotEmpty()
    }
    private fun start(black: Boolean = false) {
        compose.onNodeWithText("人机对战", useUnmergedTree = true).performScrollTo().performClick()
        if (black) compose.onNodeWithText("执黑").performClick()
        compose.onNodeWithText("开始新对局").performClick()
        waitReady()
    }
    @Test fun playHintUndoReplayAndRotate() {
        start()
        compose.onNodeWithTag("square-e2").performClick()
        compose.onNodeWithTag("square-e5").performClick()
        compose.onNodeWithText("这步不能走", substring = true).assertExists()
        compose.onNodeWithText("重试电脑分析").assertDoesNotExist()
        compose.onNodeWithText("电脑认为最优步").performClick()
        compose.onNodeWithTag("game-hint").assertExists()
        capture("computer-hint")
        compose.onNodeWithTag("square-e2").performClick()
        compose.onNodeWithTag("square-e4").performClick()
        waitReady()
        compose.onNodeWithTag("game-hint").assertDoesNotExist()
        compose.onNodeWithTag("game-moves").assertTextContains("e2e4", substring = true)
        compose.onNodeWithText("悔棋").performClick()
        waitReady()
        compose.onNodeWithTag("square-e2").assertContentDescriptionEquals("e2 白兵")
        compose.activityRule.scenario.recreate()
        compose.onNodeWithTag("square-e2").assertContentDescriptionEquals("e2 白兵")
        compose.onNodeWithText("‹ 返回").performClick()
        compose.onNodeWithText("人机对战", useUnmergedTree = true).performScrollTo().performClick()
        compose.onNodeWithText("继续上次对局").performClick()
        waitReady()
        compose.onNodeWithTag("square-e2").performClick()
        compose.onNodeWithTag("square-e4").performClick()
        waitReady()
        compose.onNodeWithText("回看").performClick()
        compose.onNodeWithText("回到开局").performClick()
        compose.onNodeWithTag("square-e2").assertContentDescriptionEquals("e2 白兵")
        capture("computer-replay")
        compose.onNodeWithText("回到对局").performClick()
        waitReady()
        compose.onNodeWithTag("square-e4").assertContentDescriptionEquals("e4 白兵")
    }
    @Test fun blackStartAndRestartDuringComputerTurn() {
        start(true)
        compose.onNodeWithText("你执黑", substring = true).assertExists()
        compose.onNodeWithTag("game-moves").assertExists()
        compose.onNodeWithTag("square-e7").performClick()
        compose.onNodeWithTag("square-e5").performClick()
        compose.onNodeWithText("重开").performClick()
        compose.onNodeWithText("确认重开").performClick()
        waitReady()
        compose.onNodeWithTag("square-e7").assertContentDescriptionEquals("e7 黑兵")
    }
    @Test fun failedComputerTurnDoesNotInvitePlayerMove() {
        compose.runOnIdle {
            val vm = androidx.lifecycle.ViewModelProvider(compose.activity)[LearningViewModel::class.java]
            vm.game = GameSession(Side.BLACK)
            vm.gameError = "电脑暂时无法分析"
            vm.thinking = false
            vm.analyzing = false
            vm.screen = Screen.GAME
            vm.revision++
        }
        compose.onNodeWithText("电脑待重试").assertExists()
        compose.onNodeWithText("轮到你", substring = true).assertDoesNotExist()
    }
    @Test fun realEngineSuppliesWdlAndMateAndCancellation() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val binary = File(context.applicationInfo.nativeLibraryDir, "libstockfish.so")
        val identityProcess = ProcessBuilder(binary.absolutePath).redirectErrorStream(true).start()
        val identity = try {
            identityProcess.outputStream.bufferedWriter().use { it.write("uci\nquit\n") }
            identityProcess.inputStream.bufferedReader().use { it.readText() }
        } finally { identityProcess.destroyForcibly() }
        assertTrue("Unexpected engine identity: $identity", "id name Stockfish 19" in identity)
        val opening = StockfishEngine(binary).search("position startpos", Side.WHITE, Side.WHITE, millis = 400)
        assertNotNull(opening.move)
        assertNotNull(opening.analysis?.wdl)
        assertEquals(opening.move, opening.analysis?.bestMove)
        val mate = StockfishEngine(binary).search("position fen 7k/4Q3/5K2/8/8/8/8/8 w - - 0 1", Side.WHITE, Side.WHITE, millis = 400)
        val rules = com.chesslearning.chess.ChessRules("7k/4Q3/5K2/8/8/8/8/8 w - - 0 1")
        assertTrue(rules.play(mate.move!!)); assertTrue(rules.mate())
        assertEquals(1, mate.analysis?.mateIn)
        assertEquals(mate.move, mate.analysis?.bestMove)
        val engine = StockfishEngine(binary)
        engine.cancel()
        try { engine.search("position startpos", Side.WHITE, Side.WHITE); fail("cancelled engine ran") }
        catch (_: java.util.concurrent.CancellationException) { }
    }
}
