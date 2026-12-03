package com.chesslearning.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chesslearning.chess.ChessRules
import com.github.bhlangonijr.chesslib.Piece
import com.github.bhlangonijr.chesslib.PieceType
import com.github.bhlangonijr.chesslib.Side

fun pieceName(piece: Piece): String {
    if (piece == Piece.NONE) return "空格"
    val name = when (piece.pieceType) { PieceType.KING -> "王"; PieceType.QUEEN -> "后"; PieceType.ROOK -> "车"; PieceType.BISHOP -> "象"; PieceType.KNIGHT -> "马"; else -> "兵" }
    return (if (piece.pieceSide == Side.WHITE) "白" else "黑") + name
}

@Composable
fun ChessBoard(rules: ChessRules, blackView: Boolean, selected: String? = null, lastMove: String? = null,
               enabled: Boolean = true, tick: Int = 0, feedback: String? = null,
               feedbackColor: Color = Color(0xFF22633E), onSquare: (String) -> Unit = {}, suggestedMove: String? = null) {
    val files = if (blackView) ('h' downTo 'a').toList() else ('a'..'h').toList()
    val ranks = if (blackView) (1..8).toList() else (8 downTo 1).toList()
    val destinations = if (selected != null && enabled) rules.legalMoves().filter { it.startsWith(selected) }.map { it.substring(2, 4) } else emptyList()
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
    Column(Modifier.fillMaxWidth().testTag("chess-board-$tick")) {
        Row(Modifier.fillMaxWidth()) {
            Spacer(Modifier.width(16.dp))
            Box(Modifier.weight(1f)) {
            Column(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(8.dp)).border(1.dp, Color(0xFF49675B), RoundedCornerShape(8.dp))) {
                for (rank in ranks) Row(Modifier.fillMaxWidth().weight(1f)) {
                    for (file in files) {
                        val square = "$file$rank"
                        val piece = rules.piece(square)
                        val dark = (file.code - 'a'.code + rank) % 2 == 1
                        val background = when {
                            square == selected -> Color(0xFFD6AF58)
                            lastMove?.let { square == it.take(2) || square == it.substring(2, 4) } == true -> if (dark) Color(0xFF94AF88) else Color(0xFFDDE5B8)
                            dark -> Color(0xFF729384)
                            else -> Color(0xFFECEADE)
                        }
                        Box(Modifier.weight(1f).fillMaxHeight().background(background)
                            .testTag("square-$square").semantics { contentDescription = "$square ${pieceName(piece)}" }
                            .clickable(enabled = enabled) { onSquare(square) }, contentAlignment = Alignment.Center) {
                            if (file == files.first()) Text(rank.toString(), fontSize = 9.sp, color = Color(0xFF2D493D), modifier = Modifier.align(Alignment.TopStart).padding(2.dp))
                            if (piece != Piece.NONE) Canvas(Modifier.fillMaxSize().padding(3.dp)) {
                                val glyph = when (piece.pieceType) { PieceType.KING -> "♚"; PieceType.QUEEN -> "♛"; PieceType.ROOK -> "♜"; PieceType.BISHOP -> "♝"; PieceType.KNIGHT -> "♞"; else -> "♟" }
                                val white = piece.pieceSide == Side.WHITE
                                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    textSize = size.height * .89f
                                    textAlign = Paint.Align.CENTER
                                    typeface = Typeface.create("sans-serif", Typeface.NORMAL)
                                    style = Paint.Style.STROKE
                                    strokeWidth = if (white) 2.4f else 1.2f
                                    color = if (white) android.graphics.Color.rgb(40, 51, 46) else android.graphics.Color.rgb(248, 246, 236)
                                }
                                val y = size.height / 2 - (paint.ascent() + paint.descent()) / 2
                                drawIntoCanvas { canvas ->
                                    canvas.nativeCanvas.drawText(glyph, size.width / 2, y, paint)
                                    paint.style = Paint.Style.FILL
                                    paint.color = if (white) android.graphics.Color.rgb(255, 253, 244) else android.graphics.Color.rgb(30, 43, 36)
                                    canvas.nativeCanvas.drawText(glyph, size.width / 2, y, paint)
                                }
                            }
                            if (suggestedMove?.let { square == it.take(2) || square == it.substring(2, 4) } == true) Canvas(Modifier.fillMaxSize()) {
                                drawRect(Color(0xFF236DB5), style = androidx.compose.ui.graphics.drawscope.Stroke(4.dp.toPx()))
                            }
                            if (square in destinations) Canvas(Modifier.fillMaxSize()) {
                                if (piece == Piece.NONE) drawCircle(Color(0xFF254E3C).copy(alpha = .45f), size.minDimension * .09f)
                                else drawCircle(Color(0xFFB7762D), size.minDimension * .43f, style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx()))
                            }
                        }
                    }
                }
            }
            if (feedback != null) Text(
                text = feedback, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp)
                    .clip(RoundedCornerShape(12.dp)).background(feedbackColor)
                    .border(2.dp, Color.White, RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("board-feedback").semantics { liveRegion = LiveRegionMode.Polite }
            )
            }
        }
        Row(Modifier.padding(start = 16.dp).fillMaxWidth()) {
            files.forEach { file -> Box(Modifier.weight(1f).height(20.dp), contentAlignment = Alignment.Center) { Text(file.toString(), fontSize = 11.sp, color = Color(0xFF5F7168)) } }
        }
    }
    }
}
