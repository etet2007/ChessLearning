package com.chesslearning

import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Assert.*

@RunWith(AndroidJUnit4::class)
class StudyUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private fun vm() = androidx.lifecycle.ViewModelProvider(compose.activity)[LearningViewModel::class.java]
    private fun open() {
        compose.onNodeWithText("开局与实战思考", useUnmergedTree = true).performScrollTo().performClick()
        compose.onNodeWithTag("study-chapter-15").performScrollTo().performClick()
    }
    private fun capture(name: String) {
        compose.waitForIdle()
        val i = InstrumentationRegistry.getInstrumentation()
        val bitmap = i.uiAutomation.takeScreenshot()
        val file = java.io.File(i.targetContext.getExternalFilesDir(null), "$name.png")
        file.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        i.uiAutomation.executeShellCommand("cp ${file.absolutePath} /sdcard/Download/$name.png").use { descriptor ->
            java.io.FileInputStream(descriptor.fileDescriptor).use { it.readBytes() }
        }
    }
    @Test fun nativeCourseRevealsChecksReplaysCastleAndReturnsFromPractice() {
        open()
        val before = vm().store.all().toMap()
        compose.onNodeWithText("自己想一想").performClick()
        compose.onNodeWithTag("study-answer-0").performScrollTo().performClick()
        compose.onNodeWithText("核对要点\n", substring = true).assertExists()
        compose.onNodeWithText("棋盘示范").performClick()
        repeat(9) { compose.onNodeWithText("下一步").performClick() }
        compose.onNodeWithTag("square-g1").assertContentDescriptionEquals("g1 白王")
        compose.onNodeWithTag("square-f1").assertContentDescriptionEquals("f1 白车")
        capture("study-opening-castle")
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("第 9 / 10 步").assertExists()
        compose.onNodeWithTag("square-g1").assertContentDescriptionEquals("g1 白王")
        compose.runOnIdle { assertEquals(before, vm().store.all()) }
        compose.onNodeWithText("知识要点").performClick()
        compose.onNodeWithText("棋盘示范").performClick()
        compose.onNodeWithText("第 9 / 10 步").assertExists()
        compose.onNodeWithText("去练习 · 开局与改善棋子").performScrollTo().performClick()
        compose.onNodeWithText("你执白 · 学习题", substring = true).assertExists()
        compose.onNodeWithText("‹ 返回").performClick()
        compose.onNodeWithText("开局第一节：选择自己理解的局面", substring = true).assertExists()
        compose.onNodeWithText("第 9 / 10 步").assertExists()
        compose.onNodeWithText("自己想一想").performClick()
        compose.onNodeWithText("收起核对要点").assertExists()
        compose.onNodeWithText("‹ 返回").performClick()
        compose.onNodeWithText("‹ 返回").performClick()
        compose.onNodeWithText("按主题学", substring = true).performScrollTo().performClick()
        compose.onNodeWithText("双攻：一子，两处威胁", useUnmergedTree = true).performClick()
        compose.onNodeWithText("开始练习 · 双攻").performClick()
        compose.onNodeWithText("‹ 返回").performClick()
        compose.onNodeWithText("双攻：一子，两处威胁").assertExists()
    }
    @Test fun sourceGapsAndLandscapeControlsAreVisible() {
        open()
        compose.onNodeWithText("‹ 返回").performClick()
        compose.onNodeWithTag("study-chapter-12").performScrollTo().performClick()
        compose.onNodeWithText("资料不足 · 补充学习入口", substring = true).assertExists()
        capture("study-source-gap")
        compose.onNodeWithText("‹ 返回").performClick()
        compose.onNodeWithTag("study-chapter-18").performScrollTo().performClick()
        compose.onNodeWithText("资料不足 · 补充学习入口", substring = true).assertExists()
        compose.onNodeWithText("‹ 返回").performClick()
        compose.onNodeWithTag("study-chapter-25").performScrollTo().performClick()
        compose.onNodeWithText("棋盘示范").performClick()
        compose.activity.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        compose.waitUntil(10_000) { compose.activity.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE }
        repeat(7) { compose.onNodeWithText("下一步").assertIsDisplayed().performClick() }
        compose.onNodeWithTag("square-f7").assertIsDisplayed().assertContentDescriptionEquals("f7 白后")
        val squareBounds = compose.onNodeWithTag("square-f7").getUnclippedBoundsInRoot()
        capture("study-thinking-measured")
        assertTrue("Board square bounds: $squareBounds", squareBounds.right - squareBounds.left >= 16.dp)
        compose.onNodeWithText("下一步").assertIsNotEnabled()
        compose.onNodeWithText("上一步").assertIsDisplayed().performClick()
        compose.onNodeWithText("第 6 / 7 步").assertExists()
        compose.onNodeWithText("重看").assertIsDisplayed().performClick()
        compose.onNodeWithText("第 0 / 7 步").assertExists()
        capture("study-thinking-landscape")
    }
}
