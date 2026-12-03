package com.chesslearning.ui

import android.content.ActivityNotFoundException
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.chesslearning.LearningViewModel
import com.chesslearning.course.StudyChapter
import com.chesslearning.course.StudyLibrary

@Composable fun StudyListScreen(vm: LearningViewModel) {
    SmallLabel("开局与实战思考 / 离线学习")
    SectionTitle("理解每一步的理由")
    Text("29 课知识摘要与原创自检。先学开局，再练习识别威胁、选择计划和赛后复盘。", color = Muted)
    EntryCard("继续阅读", StudyLibrary.chapter(vm.studyPage).title, "知识 → 自检 → 棋盘 → 相关练习") { vm.openStudy(vm.studyPage) }
    SmallLabel("推荐先学 · 开局到实战")
    StudyLibrary.recommendedPages.forEachIndexed { index, page ->
        val chapter = StudyLibrary.chapter(page)
        EntryCard("${index + 1}. ${chapter.title}", chapter.summary, "第 $page 课 · ${chapter.group}") { vm.openStudy(page) }
    }
    SmallLabel("全部章节 · 按主题查找")
    listOf("开局", "实战思考", "战术", "残局", "课程基础", "课程补充").forEach { group ->
        SectionTitle(group)
        StudyLibrary.chapters.filter { it.group == group }.forEach { chapter ->
            Box(Modifier.testTag("study-chapter-${chapter.page}")) {
                EntryCard(chapter.title, if (chapter.limited) "资料不足，提供明确标注的补充学习入口。" else "${chapter.points.size} 个要点 · ${chapter.exercises.size} 道原创自检",
                    "第 ${chapter.page} 课") { vm.openStudy(chapter.page) }
            }
        }
    }
    SmallLabel("摘要依据课程 AI 字幕整理，自检与棋盘示范为原创补充。阅读不计入棋盘题独立完成数。")
}

@Composable fun StudyChapterScreen(vm: LearningViewModel) {
    val chapter = StudyLibrary.chapter(vm.studyPage)
    val demos = StudyLibrary.demosFor(chapter.page)
    var tab by rememberSaveable(chapter.page) { mutableIntStateOf(0) }
    var demoIndex by rememberSaveable(chapter.page) { mutableIntStateOf(0) }
    val demo = demos.getOrNull(demoIndex)
    var ply by rememberSaveable(chapter.page, demo?.id) { mutableIntStateOf(0) }
    var revealedQuestions by rememberSaveable(chapter.page) { mutableStateOf(emptyList<Int>()) }
    Column(Modifier.fillMaxSize()) {
        if (tab != 2) Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SmallLabel("第 ${chapter.page} 课 · ${chapter.group}")
            SectionTitle(chapter.title)
        }
        val tabs = listOf("知识要点", "自己想一想") + if (demos.isNotEmpty()) listOf("棋盘示范") else emptyList()
        TabRow(selectedTabIndex = tab, containerColor = Cream, contentColor = Green) {
            tabs.forEachIndexed { index, label -> Tab(selected = tab == index, onClick = { tab = index }, text = { Text(label) }) }
        }
        if (tab == 2 && demo != null) {
            val rules = remember(demo.id, ply) { demo.position(ply) }
            Box(Modifier.weight(1f)) {
                StudyLayout(
                    heading = { SmallLabel(chapter.title); SmallLabel("第 $ply / ${demo.steps.size} 步") },
                    board = { ChessBoard(rules, blackView = false, enabled = false, lastMove = demo.steps.getOrNull(ply - 1)?.uci, tick = ply) },
                    details = {
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            demos.forEachIndexed { index, item ->
                                FilterChip(selected = index == demoIndex, onClick = { demoIndex = index; ply = 0 }, label = { Text(item.title) })
                            }
                        }
                        Text(demo.goal, color = Green)
                        InfoCard(if (ply == 0) "从起始局面开始。点下一步，先判断目的，再看说明。" else demo.steps[ply - 1].text)
                        SmallLabel("原创棋盘示范 · 具体局面不同，应重新检查威胁和安全。")
                        chapter.practiceTopic?.let { topic ->
                            TextButton(onClick = vm::startStudyPractice, modifier = Modifier.fillMaxWidth()) { Text("去练习 · ${topic.label}") }
                        }
                    },
                    actions = {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { ply-- }, enabled = ply > 0, modifier = Modifier.weight(1f)) { Text("上一步") }
                            Button(onClick = { ply++ }, enabled = ply < demo.steps.size, modifier = Modifier.weight(1f)) { Text("下一步") }
                            TextButton(onClick = { ply = 0 }) { Text("重看") }
                        }
                    }
                )
            }
        } else {
            key(chapter.page, tab) {
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (chapter.limited) {
                        InfoCard("资料不足 · 补充学习入口\n${chapter.caveat}")
                    }
                    if (tab == 0) {
                        Text(chapter.summary, color = Green)
                        chapter.points.forEachIndexed { index, point ->
                            SectionTitle("${index + 1}. ${point.title}")
                            Text(point.text)
                            SmallLabel("来源定位：${point.time}")
                        }
                        StudySource(chapter)
                        OutlinedButton(onClick = { tab = 1 }, modifier = Modifier.fillMaxWidth()) { Text("用自检检查理解 →") }
                    } else {
                        SmallLabel("原创自检 · 先独立回答，再核对。展开答案不会记为独立完成棋盘题。")
                        chapter.exercises.forEachIndexed { index, exercise ->
                            val revealed = index in revealedQuestions
                            OutlinedCard(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("${index + 1}. ${exercise.title}", color = Green)
                                    Text(exercise.prompt)
                                    TextButton(onClick = { revealedQuestions = if (revealed) revealedQuestions - index else revealedQuestions + index }, modifier = Modifier.testTag("study-answer-$index")) {
                                        Text(if (revealed) "收起核对要点" else "展开核对要点")
                                    }
                                    if (revealed) InfoCard("核对要点\n${exercise.answer}")
                                }
                            }
                        }
                        if (demos.isNotEmpty()) OutlinedButton(onClick = { tab = 2 }, modifier = Modifier.fillMaxWidth()) { Text("在棋盘上看为什么 →") }
                    }
                }
            }
            Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp)) { StudyPracticeButton(chapter, vm) }
        }
    }
}

@Composable private fun StudyPracticeButton(chapter: StudyChapter, vm: LearningViewModel) {
    chapter.practiceTopic?.let { topic ->
        SmallLabel("相关能力练习 · 复用 APP 原创题库与完成记录")
        PrimaryButton("去练习 · ${topic.label}") { vm.startStudyPractice() }
    }
}

@Composable private fun StudySource(chapter: StudyChapter) {
    var expanded by rememberSaveable(chapter.page) { mutableStateOf(false) }
    var linkError by remember { mutableStateOf(false) }
    val uri = LocalUriHandler.current
    TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "收起内容来源" else "内容来源与核对范围") }
    if (expanded) {
        Text(chapter.caveat, color = Muted)
        SmallLabel("课程摘要依据卡斯帕罗夫课程的中文 AI 字幕整理；字幕存在误译，未完整核对原课棋盘。自检、示范及相关练习为原创补充。")
        TextButton(onClick = {
            try { uri.openUri(chapter.sourceUrl); linkError = false }
            catch (_: ActivityNotFoundException) { linkError = true }
            catch (_: IllegalArgumentException) { linkError = true }
        }) { Text("打开参考课程 · 需要网络") }
        if (linkError) SmallLabel("没有可用浏览器。可继续离线学习。")
    }
}
