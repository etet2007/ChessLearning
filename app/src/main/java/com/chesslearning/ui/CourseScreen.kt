package com.chesslearning.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.chesslearning.Screen
import com.chesslearning.LearningViewModel
import com.chesslearning.course.CourseTopics
import com.chesslearning.training.Lessons
import com.chesslearning.training.LessonStage

@Composable fun TopicsScreen(vm: LearningViewModel) {
    SmallLabel("学习课程 / 按主题学")
    SectionTitle("先看威胁，再选好棋")
    Text("8 个主题：防送子、应对威胁、开局与改善棋子，以及双攻、牵制、串击、闪击和将杀。", color = Muted)
    SmallLabel("这里的独立完成数只统计学习课程题目，不包含残局训练和人机对局。")
    EntryCard("开局与实战思考", "29 课知识与原创自检 · 开局、实战与复盘", "知识学习 → 相关能力练习") { vm.screen = Screen.STUDIES }
    CourseTopics.all.forEachIndexed { index, course ->
        val lessons = course.practiceLessons()
        val completed = lessons.count { vm.store.get(it.id).independent }
        EntryCard(course.title, course.learningGoals.first(), "0${index + 1}  /  本课程独立完成 $completed/${lessons.size} · ${LessonStage.entries.count { course.practiceLessons(it).isNotEmpty() }} 个阶段") { vm.openCourse(course) }
    }
}

@Composable fun CourseScreen(vm: LearningViewModel) {
    val course = vm.course ?: return
    val example = Lessons.all.first { it.id == course.exampleLessonId }
    var tab by rememberSaveable(course.id) { mutableIntStateOf(1) }
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SmallLabel("学习课程 / ${course.practiceLessons().size} 道原创题 · ${LessonStage.entries.count { course.practiceLessons(it).isNotEmpty() }} 个阶段")
            SectionTitle(course.title)
        }
        TabRow(selectedTabIndex = tab, containerColor = Cream, contentColor = Green) {
            listOf("知识要点", "棋盘示例", "阶段练习").forEachIndexed { index, title ->
                Tab(selected = tab == index, onClick = { tab = index }, text = { Text(title) })
            }
        }
        if (tab == 1) {
            Box(Modifier.weight(1f)) {
                StudyLayout(
                    heading = { Text(example.prompt, color = Green) },
                    board = { vm.demoRules?.let { ChessBoard(it, blackView = example.fen.substringAfter(' ').startsWith("b"), enabled = false, tick = vm.revision) } },
                    details = {
                        if (vm.demoStep > 0) InfoCard(example.explanation)
                        else SmallLabel("点「看下一步」，观察机会是怎样形成的。")
                        SmallLabel("示例演示不计练习完成，也不改变错题记录。")
                    },
                    actions = {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = vm::advanceDemo, enabled = vm.demoStep < vm.demoMoves.size, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("看下一步 ${vm.demoStep}/${vm.demoMoves.size}") }
                            TextButton(onClick = vm::resetCourseExample, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("重看示例") }
                        }
                        PrimaryButton("开始练习 · ${course.practiceTopic.label}") { vm.startPractice(course.practiceLessons(), "${course.practiceTopic.label}跟练", isThemed = true) }
                    }
                )
            }
        } else {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (tab == 0) {
                    course.learningGoals.forEachIndexed { index, goal ->
                        InfoCard("${index + 1}. $goal")
                    }
                    OutlinedButton(onClick = { tab = 1 }, modifier = Modifier.fillMaxWidth()) { Text("在棋盘上看例子 →") }
                } else if (tab == 2) {
                    SmallLabel("本阶段进度按学习题统计；在今日练习或错题再练中完成同一题，也计入这里。")
                    LessonStage.entries.filter { course.practiceLessons(it).isNotEmpty() }.forEachIndexed { index, stage ->
                        val lessons = course.practiceLessons(stage)
                        val completed = lessons.count { vm.store.get(it.id).independent }
                        EntryCard("${index + 1}. ${stage.label}", stage.description, "${lessons.size} 道原创题 · 本阶段独立完成 $completed/${lessons.size}") {
                            vm.startPractice(lessons, "${course.practiceTopic.label} · ${stage.label}", isThemed = true)
                        }
                    }
                }
            }
            Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp)) {
                PrimaryButton("开始练习 · ${course.practiceTopic.label}") { vm.startPractice(course.practiceLessons(), "${course.practiceTopic.label}跟练", isThemed = true) }
            }
        }
    }
}
