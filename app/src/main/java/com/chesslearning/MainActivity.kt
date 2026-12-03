package com.chesslearning

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Text
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chesslearning.ui.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Green, background = Cream, surface = Cream, onPrimary = Color.White, secondary = Green)) {
                val vm: LearningViewModel = viewModel()
                LearningApp(vm)
            }
        }
    }
}

@Composable private fun LearningApp(vm: LearningViewModel) {
    val studyState = rememberSaveableStateHolder()
    val tick = vm.revision
    BackHandler(enabled = vm.screen != Screen.HOME) { vm.back() }
    Column(Modifier.fillMaxSize().background(Cream).safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.widthIn(max = 1200.dp).fillMaxWidth().height(48.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            if (vm.screen != Screen.HOME) TextButton(onClick = vm::back) { Text("‹ 返回") } else Text("♞  棋步练习", color = Green, fontSize = 17.sp, modifier = Modifier.padding(start = 8.dp))
            SmallLabel("离线可练")
        }
        key(vm.screen, if (vm.screen == Screen.PRACTICE) vm.index else 0) {
            val study = vm.screen in setOf(Screen.PRACTICE, Screen.COURSE, Screen.ENDGAME, Screen.GAME, Screen.STUDY)
            Column(Modifier.weight(1f).widthIn(max = if (study || vm.screen == Screen.HOME) 1200.dp else 560.dp).fillMaxWidth()) {
                if (study) {
                    when (vm.screen) {
                        Screen.PRACTICE -> PracticeScreen(vm)
                        Screen.COURSE -> CourseScreen(vm)
                        Screen.STUDY -> studyState.SaveableStateProvider(vm.studyPage) { StudyChapterScreen(vm) }
                        Screen.ENDGAME -> EndgameScreen(vm)
                        Screen.GAME -> GameScreen(vm)
                        else -> Unit
                    }
                } else {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        when (vm.screen) {
                            Screen.HOME -> HomeScreen(vm)
                            Screen.SUMMARY -> SummaryScreen(vm)
                            Screen.ENDGAMES -> EndgameListScreen(vm)
                            Screen.TOPICS -> TopicsScreen(vm)
                            Screen.STUDIES -> StudyListScreen(vm)
                            Screen.GAME_SETUP -> GameSetupScreen(vm)
                            else -> Unit
                        }
                        vm.store.error?.let { InfoCard(it) }
                    }
                }
            }
        }
    }
    if (vm.promotionMoves.isNotEmpty()) AlertDialog(onDismissRequest = { vm.promotionMoves = emptyList() }, title = { Text("选择升变棋子") }, text = {
        Column { for (move in vm.promotionMoves) TextButton(onClick = { vm.submit(move) }) { Text(when (move.last()) { 'q' -> "后"; 'r' -> "车"; 'b' -> "象"; else -> "马" }) } }
    }, confirmButton = {})
}
