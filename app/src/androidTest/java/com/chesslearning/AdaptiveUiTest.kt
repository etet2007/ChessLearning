package com.chesslearning

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.chesslearning.course.CourseTopics
import com.chesslearning.training.Lessons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Run at phone, tablet portrait/landscape, and narrow-window emulator sizes. */
@RunWith(AndroidJUnit4::class)
class AdaptiveUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private fun vm() = ViewModelProvider(compose.activity)[LearningViewModel::class.java]
    private fun capture(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val config = compose.activity.resources.configuration
        val bitmap = instrumentation.uiAutomation.takeScreenshot()
        try {
            File(instrumentation.targetContext.getExternalFilesDir(null), "tablet-$name-${config.screenWidthDp}x${config.screenHeightDp}.png").outputStream().use {
                bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
            }
        } finally { bitmap.recycle() }
    }
    private fun assertBoardVisible() {
        for (square in listOf("a1", "h1", "a8", "h8")) compose.onNodeWithTag("square-$square").assertIsDisplayed()
        val first = compose.onNodeWithTag("square-a8").getUnclippedBoundsInRoot()
        val last = compose.onNodeWithTag("square-h1").getUnclippedBoundsInRoot()
        assertTrue("Board bounds: first=$first last=$last", kotlin.math.abs((last.right - first.left).value - (last.bottom - first.top).value) < 2)
        val root = compose.onRoot().getUnclippedBoundsInRoot()
        assertTrue(first.top >= root.top && last.bottom <= root.bottom)
        assertTrue(first.left >= root.left && last.right <= root.right)
    }
    @Test fun homePracticeAndCourseFitAndPreserveState() {
        compose.runOnIdle { vm().screen = Screen.HOME }
        if (compose.activity.resources.configuration.screenWidthDp >= 752) {
            compose.onNodeWithTag("home-two-pane").assertExists()
        }
        capture("home")
        compose.runOnIdle { vm().startPractice(Lessons.diagnostic, "适配验证") }
        assertBoardVisible()
        compose.onNodeWithText("给我提示").assertIsDisplayed().performClick()
        compose.onNodeWithText("看答案").assertIsDisplayed()
        capture("practice")
        compose.onNodeWithTag("square-${Lessons.diagnostic.first().answers.first().take(2)}").performClick()
        val selection = vm().selected
        compose.activityRule.scenario.recreate()
        compose.runOnIdle { assertEquals(selection, vm().selected); assertEquals(1, vm().session!!.hintsUsed) }
        assertBoardVisible()
        compose.onNodeWithText("看答案").performClick()
        compose.onNodeWithText("下一题").assertIsDisplayed()
        capture("answer")
        compose.runOnIdle { vm().openCourse(CourseTopics.all.first()) }
        capture("course-before")
        assertBoardVisible()
        compose.onNodeWithText("看下一步 0/3").assertIsDisplayed().performClick()
        compose.onNodeWithText("开始练习 · 双攻").assertIsDisplayed()
        compose.activityRule.scenario.recreate()
        compose.runOnIdle { assertEquals(1, vm().demoStep) }
        assertBoardVisible()
        capture("course")
        compose.runOnIdle { vm().startEndgame(com.chesslearning.endgame.Endgames.all.first()) }
        assertBoardVisible()
        compose.onNodeWithText("重新开始").assertIsDisplayed().performClick()
        capture("endgame")
    }
}
