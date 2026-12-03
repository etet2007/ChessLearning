package com.chesslearning.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/** Uses the actual content area, including split-screen and nested course content. */
@Composable fun StudyLayout(
    heading: @Composable ColumnScope.() -> Unit,
    board: @Composable () -> Unit,
    details: @Composable ColumnScope.() -> Unit,
    actions: @Composable ColumnScope.() -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        val wide = maxWidth >= 720.dp && maxHeight >= 360.dp
        if (wide) {
            val boardSize = minOf((maxWidth - 24.dp) * .58f, maxWidth - 344.dp, maxHeight - 20.dp)
            // Keep actions near the board even on a tall portrait tablet.
            val panelHeight = minOf(maxHeight, maxOf(boardSize + 20.dp, 480.dp))
            Row(Modifier.fillMaxWidth().height(panelHeight).testTag("study-two-pane"), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Box(Modifier.width(boardSize).fillMaxHeight(), contentAlignment = Alignment.TopCenter) { board() }
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp), content = heading)
                        details()
                    }
                    StudyActions(actions)
                }
            }
        } else {
            val sideBySide = maxWidth >= 600.dp
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!sideBySide) Column(verticalArrangement = Arrangement.spacedBy(4.dp), content = heading)
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    val areaWidth = maxWidth
                    val areaHeight = maxHeight
                    if (sideBySide) {
                        Row(Modifier.fillMaxSize().testTag("study-short-two-pane"), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Box(Modifier.width(minOf((areaHeight - 20.dp).coerceAtLeast(1.dp), areaWidth * .48f)), contentAlignment = Alignment.TopCenter) { board() }
                            Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp), content = heading)
                                details()
                            }
                        }
                    } else {
                        Column(Modifier.fillMaxSize().testTag("study-stacked"), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.width(minOf(areaWidth, (areaHeight - 100.dp).coerceAtLeast(1.dp))), contentAlignment = Alignment.Center) { board() }
                            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp), content = details)
                        }
                    }
                }
                StudyActions(actions)
            }
        }
    }
}

@Composable private fun StudyActions(actions: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalDivider(color = Green.copy(alpha = .16f))
        Column(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp), content = actions)
    }
}
