package com.chesslearning.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Green = Color(0xFF244E3D)
val Muted = Color(0xFF52635A)
val Cream = Color(0xFFF7F5EF)

@Composable fun SectionTitle(text: String) { Text(text, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Green) }
@Composable fun SmallLabel(text: String) { Text(text, fontSize = 14.sp, color = Muted, lineHeight = 20.sp) }
@Composable fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, action: () -> Unit) {
    Button(onClick = action, enabled = enabled, modifier = modifier.fillMaxWidth().heightIn(min = 50.dp), shape = RoundedCornerShape(14.dp)) { Text(text, fontSize = 16.sp) }
}
@Composable fun InfoCard(text: String, color: Color = Color(0xFFE9EEE7)) {
    Box(Modifier.fillMaxWidth().background(color, RoundedCornerShape(14.dp)).padding(16.dp)) { Text(text, color = Green, fontSize = 14.sp, lineHeight = 23.sp) }
}
@Composable fun EntryCard(title: String, description: String, number: String, dark: Boolean = false, action: () -> Unit) {
    val ink = if (dark) Color.White else Green
    Column(Modifier.fillMaxWidth().background(if (dark) Green else Color.White, RoundedCornerShape(20.dp)).clickable(onClick = action).padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(number, color = if (dark) Color(0xFFD3DFBF) else Muted, fontSize = 14.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = ink, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("›", color = ink, fontSize = 24.sp)
        }
        Text(description, color = ink, fontSize = 14.sp, lineHeight = 22.sp)

    }
}
