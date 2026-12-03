package com.chesslearning

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.rules.ExternalResource

@RunWith(AndroidJUnit4::class)
class LearningUiTest {
    @get:Rule(order = 0) val reset = object : ExternalResource() {
        override fun before() {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            java.io.File(context.filesDir, "progress.properties").delete()
            java.io.File(context.filesDir, "daily.properties").delete()
            context.getSharedPreferences("learning", 0).edit().clear().commit()
        }
    }
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()

    private fun capture(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        android.os.SystemClock.sleep(250) // Allow the rendered surface to catch up with Compose semantics.
        val output = java.io.File(instrumentation.targetContext.getExternalFilesDir(null), "$name.png")
        instrumentation.uiAutomation.takeScreenshot().useBitmap { bitmap ->
            output.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        }
        instrumentation.uiAutomation.executeShellCommand("cp ${output.absolutePath} /sdcard/Download/$name.png").use { descriptor ->
            java.io.FileInputStream(descriptor.fileDescriptor).use { it.readBytes() }
        }
    }
    private fun android.graphics.Bitmap.useBitmap(action: (android.graphics.Bitmap) -> Unit) {
        try { action(this) } finally { recycle() }
    }
    @Test fun expandedCoursesTeachDevelopmentAndHideEmptyMateStage() {
        compose.onNodeWithText("按主题学", substring = true).performScrollTo().performClick()
        compose.onNodeWithText("没有战术时：选一步有目的的棋", useUnmergedTree = true).performScrollTo().performClick()
        compose.onNodeWithText("知识要点").performClick()
        capture("expanded-plan-goals-v0.1.5")
        compose.onNodeWithText("开始练习 · 开局与改善棋子").performClick()
        compose.onNodeWithTag("square-g1").performClick()
        compose.onNodeWithTag("square-f3").performClick()
        compose.onNodeWithText("独立完成！").assertExists()
        capture("expanded-plan-answer-v0.1.5")
        compose.onNodeWithText("‹ 返回").performClick()
        compose.onNodeWithText("‹ 返回").performClick()
        compose.onNodeWithText("一步将杀：检查每一个解围办法", useUnmergedTree = true).performScrollTo().performClick()
        compose.onNodeWithText("阶段练习").performClick()
        compose.onNodeWithText("1. 认机会").assertExists()
        compose.onNodeWithText("2. 辨陷阱").assertExists()
        compose.onNodeWithText("2. 算后续").assertDoesNotExist()
        capture("expanded-mate-stages-v0.1.5")
        compose.runOnUiThread {
            androidx.lifecycle.ViewModelProvider(compose.activity)[LearningViewModel::class.java].startPractice(
                listOf(com.chesslearning.training.Lessons.all.first { it.id == "skewer-black-rook" }), "串击跟练", isThemed = true)
        }
        compose.onNodeWithText("你执黑 · 学习题", substring = true).assertExists()
        val h1 = compose.onNodeWithTag("square-h1").getUnclippedBoundsInRoot()
        val a1 = compose.onNodeWithTag("square-a1").getUnclippedBoundsInRoot()
        org.junit.Assert.assertTrue(h1.left < a1.left)
        compose.onNodeWithTag("square-a4").performClick()
        compose.onNodeWithTag("square-h4").performClick()
        compose.onNodeWithText("下一题").assertDoesNotExist()
        compose.onNodeWithTag("square-h4").performClick()
        compose.onNodeWithTag("square-h1").performClick()
        compose.onNodeWithText("独立完成！").assertExists()
        capture("expanded-black-skewer-v0.1.5")
    }
    @Test fun stagedPracticeRequiresBothLearnerMovesAndKeepsActionsVisible() {
        compose.onNodeWithText("按主题学", substring = true).performScrollTo().performClick()
        compose.onNodeWithText("双攻：一子，两处威胁", useUnmergedTree = true).performClick()
        compose.onNodeWithText("阶段练习").performClick()
        compose.onNodeWithText("1. 认机会").assertIsDisplayed()
        compose.onNodeWithText("2. 算后续").assertIsDisplayed()
        compose.onNodeWithText("3. 辨陷阱").assertIsDisplayed()
        compose.onAllNodesWithText("6 道原创题 · 本阶段独立完成 0/6").assertCountEquals(3)
        capture("course-stages-v0.1.2")
        compose.onNodeWithText("2. 算后续").performClick()
        compose.onNodeWithTag("square-b4").assertIsDisplayed().performClick()
        compose.onNodeWithTag("square-d5").performClick()
        compose.onNodeWithTag("square-f7").assertContentDescriptionEquals("f7 黑王")
        compose.onNodeWithText("下一题").assertDoesNotExist()
        compose.onNodeWithTag("board-feedback").assertDoesNotExist()
        compose.onNodeWithText("这一步正确。", substring = true).assertExists()
        compose.onNodeWithText("给我提示").assertIsDisplayed()
        compose.onNodeWithText("看答案").assertIsDisplayed()
        capture("practice-second-move-v0.1.2")
        compose.activityRule.scenario.recreate()
        compose.onNodeWithTag("square-d5").performClick()
        compose.onNodeWithTag("square-c7").performClick()
        compose.onNodeWithText("独立完成！").assertExists()
        compose.onNodeWithText("下一题").assertIsDisplayed().performClick()
        compose.onNodeWithText("2 / 6", substring = true).assertExists()
    }
    private fun startSafetyFixture() {
        compose.runOnUiThread {
            androidx.lifecycle.ViewModelProvider(compose.activity)[LearningViewModel::class.java]
                .startPractice(com.chesslearning.training.Lessons.all.take(6), "回归练习")
        }
    }
    @Test fun dailyProgressIsVisibleResumesAfterRestartAndOmitsLifetimeTotal() {
        compose.onNodeWithText("今日未开始").assertIsDisplayed()
        compose.onNodeWithText("独立完成 0 / 42").assertDoesNotExist()
        compose.onNodeWithText("今日练习", useUnmergedTree = true).performClick()
        compose.onNodeWithText("本题记录：未练习", substring = true).assertIsDisplayed()
        val lesson = androidx.lifecycle.ViewModelProvider(compose.activity)[LearningViewModel::class.java].session!!.lesson
        for ((step, move) in lesson.lines.first().withIndex()) {
            if (step % 2 == 0) {
                compose.onNodeWithTag("square-${move.take(2)}").performClick()
                compose.onNodeWithTag("square-${move.substring(2, 4)}").performClick()
                if (step == 0) compose.onNodeWithText("下一题").assertDoesNotExist()
            }
        }
        compose.onNodeWithText("本题记录：已独立完成", substring = true).assertIsDisplayed()
        capture("daily-solved-v0.1.3")
        compose.onNodeWithText("‹ 返回").performClick()
        compose.onNodeWithText("今日已练 1 题 · 其中完成 1 题").assertIsDisplayed()
        capture("daily-home-v0.1.3")
        compose.runOnUiThread {
            val restarted = LearningViewModel(compose.activity.application)
            org.junit.Assert.assertEquals(1, restarted.daily.practicedCount)
            restarted.startDailyPractice()
            org.junit.Assert.assertEquals(1, restarted.index)
            org.junit.Assert.assertEquals(restarted.daily.lessons()[1].id, restarted.session?.lesson?.id)
        }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("今日练习", useUnmergedTree = true).fetchSemanticsNodes().size == 1 }
        compose.onNodeWithText("今日练习", useUnmergedTree = true).performClick()
        compose.onNodeWithText("2 / 6", substring = true).assertExists()
        compose.onNodeWithText("本题记录：未练习", substring = true).assertIsDisplayed()
    }
    @Test fun landscapeKeepsBoardAndActionsVisible() {
        compose.activity.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        compose.waitUntil(10_000) {
            compose.activity.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        }
        startSafetyFixture()
        compose.onNodeWithText("给我提示").assertIsDisplayed().performClick()
        compose.onNodeWithTag("square-d4").assertIsDisplayed()
        compose.onNodeWithText("看答案").assertIsDisplayed().performClick()
        compose.onNodeWithText("下一题").assertIsDisplayed()
        capture("practice-landscape-v0.1.1")
        compose.onNodeWithText("‹ 返回").performClick()
        compose.onNodeWithText("按主题学", substring = true).performScrollTo().performClick()
        compose.onNodeWithText("双攻：一子，两处威胁", useUnmergedTree = true).performScrollTo().performClick()
        compose.onNodeWithTag("square-d5").assertIsDisplayed()
        compose.onNodeWithText("看下一步 0/3").assertIsDisplayed().performClick()
        compose.onNodeWithText("开始练习 · 双攻").assertIsDisplayed()
        capture("course-landscape-v0.1.1")
        compose.activity.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
    @Test fun controlsStayVisibleWithHintsAnswersAndCourseTabs() {
        capture("home-v0.1.1")
        startSafetyFixture()
        compose.onNodeWithText("给我提示").assertIsDisplayed().performClick()
        compose.onNodeWithText("给我提示").performClick()
        compose.onNodeWithTag("square-d4").assertIsDisplayed()
        compose.onNodeWithTag("square-e3").assertIsDisplayed()
        compose.onNodeWithText("看答案").assertIsDisplayed()
        capture("practice-hints-v0.1.1")
        compose.onNodeWithText("看答案").performClick()
        compose.onNodeWithText("下一题").assertIsDisplayed()
        compose.onNodeWithText("再试一次").assertIsDisplayed()
        capture("practice-answer-v0.1.1")
        compose.onNodeWithText("‹ 返回").performClick()
        compose.onNodeWithText("按主题学", substring = true).performScrollTo().performClick()
        compose.onNodeWithText("双攻：一子，两处威胁", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("牵制：它真的能动吗？", useUnmergedTree = true).assertIsDisplayed()
        capture("topics-v0.1.1")
        compose.onNodeWithText("双攻：一子，两处威胁", useUnmergedTree = true).performClick()
        compose.onNodeWithText("开始练习 · 双攻").assertIsDisplayed()
        compose.onNodeWithText("看下一步 0/3").assertIsDisplayed().performClick()
        capture("course-example-v0.1.1")
        compose.onNodeWithText("知识要点").performClick()
        compose.onNodeWithText("开始练习 · 双攻").assertIsDisplayed()
        capture("course-goals-v0.1.1")
        compose.onNodeWithText("阶段练习").performClick()
        compose.onNodeWithText("1. 认机会", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("开始练习 · 双攻").assertIsDisplayed()
        capture("course-stages")
    }
    @Test fun dailyPracticeAcceptsBoardInputAndExplainsMistakes() {
        startSafetyFixture()
        compose.onNodeWithTag("square-d4").performClick()
        compose.onNodeWithTag("square-d5").performClick()
        compose.onNodeWithText("这步可以走", substring = true).assertExists()
        compose.onNodeWithText("给我提示").assertIsDisplayed().performClick()
        compose.onNodeWithText("d8 的车", substring = true).assertExists()
        compose.onNodeWithTag("square-d4").assertIsDisplayed().performClick()
        compose.onNodeWithTag("square-e3").performClick()
        compose.onNodeWithText("完成练习", substring = true).assertExists()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("完成练习", substring = true).assertExists()
        compose.onNodeWithText("下一题").assertIsDisplayed().performClick()
        compose.onNodeWithText("2 / 6", substring = true).assertExists()
    }
    @Test fun boardShowsAttemptResultAndClearsItWhenRetryingOrChangingLesson() {
        startSafetyFixture()
        compose.onNodeWithTag("board-feedback").assertDoesNotExist()
        compose.onNodeWithTag("square-d4").performClick()
        compose.onNodeWithTag("square-d5").performClick()
        compose.onNodeWithTag("board-feedback").assertIsDisplayed().assertTextContains("走错了", substring = true)
        capture("board-wrong")
        compose.onNodeWithTag("square-d4").performClick()
        compose.onNodeWithTag("board-feedback").assertDoesNotExist()
        compose.onNodeWithTag("square-e6").performClick()
        compose.onNodeWithTag("board-feedback").assertIsDisplayed().assertTextContains("这步不能走", substring = true)
        compose.onNodeWithTag("square-d4").performClick()
        compose.onNodeWithTag("square-e3").performClick()
        compose.onNodeWithTag("board-feedback").assertIsDisplayed().assertTextContains("走对了", substring = true)
        capture("board-correct")
        compose.activityRule.scenario.recreate()
        compose.onNodeWithTag("board-feedback").assertIsDisplayed()
        compose.onNodeWithText("再试一次").performClick()
        compose.onNodeWithTag("board-feedback").assertDoesNotExist()
        compose.onNodeWithText("看答案").performClick()
        compose.onNodeWithTag("board-feedback").assertIsDisplayed().assertTextContains("答案示范", substring = true)
        compose.onNodeWithText("下一题").performClick()
        compose.onNodeWithTag("board-feedback").assertDoesNotExist()
    }
    @Test fun endgameShowsSuccessAndCanRestart() {
        compose.onNodeWithText("残局训练", useUnmergedTree = true).performScrollTo().performClick()
        compose.onNodeWithText("后与王", substring = true).performClick()
        compose.onNodeWithTag("square-e7").performClick()
        compose.onNodeWithTag("square-g7").performClick()
        compose.onNodeWithText("将杀成功", substring = true).assertExists()
        compose.onNodeWithText("重新开始").assertIsDisplayed().performClick()
        compose.onNodeWithText("重新开始。", substring = true).assertExists()
    }
    @Test fun themeDemoDoesNotCountAndReturningFromPracticeRestoresExample() {
        compose.onNodeWithText("按主题学", substring = true).performScrollTo().performClick()
        compose.onNodeWithText("双攻：一子，两处威胁", useUnmergedTree = true).performClick()
        compose.onNodeWithText("看下一步 0/3").assertIsDisplayed().performClick()
        compose.onNodeWithText("开始练习 · 双攻").assertIsDisplayed().performClick()
        compose.onNodeWithTag("square-d5").performClick()
        compose.onNodeWithTag("square-c7").performClick()
        compose.onNodeWithText("独立完成！").assertExists()
        compose.onNodeWithText("‹ 返回").performClick()
        compose.onNodeWithTag("square-d5").assertExists()
        compose.onNodeWithText("‹ 返回").performClick()
        compose.onNodeWithText("‹ 返回").performClick()
        compose.onNodeWithText("独立完成 1 / 42").assertDoesNotExist()
        compose.runOnUiThread {
            org.junit.Assert.assertEquals(1, androidx.lifecycle.ViewModelProvider(compose.activity)[LearningViewModel::class.java].store.all().values.count { it.independent })
        }
    }
    @Test fun courseExampleUsesOwnMovesAfterAnotherLessonDemo() {
        compose.onNodeWithText("按主题学", substring = true).performScrollTo().performClick()
        compose.onNodeWithText("双攻：一子，两处威胁", useUnmergedTree = true).performClick()
        compose.onNodeWithText("开始练习 · 双攻").assertIsDisplayed().performClick()
        compose.onNodeWithTag("square-d5").performClick()
        compose.onNodeWithTag("square-c7").performClick()
        compose.onNodeWithText("下一题").assertIsDisplayed().performClick()
        compose.onNodeWithTag("square-e4").performClick()
        compose.onNodeWithTag("square-d6").performClick()
        compose.onNodeWithText("演示对手回应与后续").performScrollTo().performClick()
        compose.onNodeWithText("‹ 返回").performClick()
        compose.onNodeWithText("看下一步 0/3").assertIsDisplayed().performClick()
        compose.onNodeWithTag("square-c7").assertContentDescriptionEquals("c7 白马")
    }
    @Test fun completeDiagnosisHandlesBlackViewAndPersistsSixDistinctResults() {
        compose.onNodeWithText("开始诊断").performClick()
        for ((index, lesson) in com.chesslearning.training.Lessons.diagnostic.withIndex()) {
            if (lesson.fen.substringAfter(' ').startsWith("b")) {
                val h1 = compose.onNodeWithTag("square-h1").getUnclippedBoundsInRoot()
                val a1 = compose.onNodeWithTag("square-a1").getUnclippedBoundsInRoot()
                val h8 = compose.onNodeWithTag("square-h8").getUnclippedBoundsInRoot()
                org.junit.Assert.assertTrue(h1.left < a1.left)
                org.junit.Assert.assertTrue(h1.top < h8.top)
                compose.onNodeWithText("你执黑 · 学习题", substring = true).assertExists()
            }
            val answer = lesson.answers.first()
            compose.onNodeWithTag("square-${answer.take(2)}").assertIsDisplayed().performClick()
            compose.onNodeWithTag("square-${answer.substring(2, 4)}").assertIsDisplayed().performClick()
            compose.onNodeWithText("独立完成！").assertExists()
            compose.onNodeWithText(if (index == 5) "查看本次结果" else "下一题").assertIsDisplayed().performClick()
        }
        compose.onNodeWithText("独立完成：6 题", substring = true).assertExists()
        compose.onNodeWithText("回到首页").performScrollTo().performClick()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("开始诊断").assertDoesNotExist()
        compose.onNodeWithText("独立完成 6 / 42").assertDoesNotExist()
        compose.runOnUiThread {
            org.junit.Assert.assertEquals(6, androidx.lifecycle.ViewModelProvider(compose.activity)[LearningViewModel::class.java].store.all().values.count { it.independent })
        }
    }
}
