package com.chesslearning.training

import com.chesslearning.chess.ChessRules

/** Original positions only; stable IDs retain progress from earlier releases. */
object Lessons {
    private fun fen(vararg pieces: Pair<String, Char>): String {
        val map = pieces.toMap()
        return (8 downTo 1).joinToString("/") { rank ->
            buildString {
                var empty = 0
                for (file in 'a'..'h') {
                    val piece = map["$file$rank"]
                    if (piece == null) empty++ else {
                        if (empty > 0) append(empty)
                        empty = 0
                        append(piece)
                    }
                }
                if (empty > 0) append(empty)
            }
        } + " w - - 0 1"
    }
    private fun safe(id: String, title: String, position: String, from: String, wrong: List<String>, attacker: String): Lesson {
        val rules = ChessRules(position)
        val answers = rules.legalMoves().filter { move ->
            move.startsWith(from) && rules.copy().let { next ->
                next.play(move) && !next.attacked(move.substring(2, 4), next.board.sideToMove)
            }
        }
        return Lesson(id, Topic.SAFETY, title, position,
            "把 $from 的棋子撤到一个没有受到直接攻击的格子。",
            listOf("先看对手：$attacker 正在攻击它。", "移动后，再检查对方车、象、马和兵的攻击路线。"),
            answers, "先处理对手的威胁。安全落子前，要检查目标格是否受到攻击；本题有多种正确走法。", wrongLine = wrong)
    }
    private fun mate(id: String, title: String, position: String, hint: String): Lesson {
        val rules = ChessRules(position)
        val answers = rules.legalMoves().filter { move -> rules.copy().let { it.play(move) && it.mate() } }
        return Lesson(id, Topic.MATE, title, position, "一步将杀：让对方王没有合法解围办法。",
            listOf(hint, "检查所有逃格，以及对方能否吃掉将军的棋子或挡住将军。"), answers,
            "这是将杀：王受到攻击，而且没有合法走法能解除将军。不要把没有被将军的逼和当成将杀。")
    }
    private val white = listOf(
        safe("safety-queen", "后也需要安全格", fen("g1" to 'K', "d4" to 'Q', "g8" to 'k', "d8" to 'r'), "d4", listOf("d4d5", "d8d5"), "d8 的车"),
        safe("safety-rook", "注意象的长斜线", fen("g1" to 'K', "c3" to 'R', "a8" to 'k', "h8" to 'b', "c8" to 'r'), "c3", listOf("c3c7", "c8c7"), "h8 的象"),
        safe("safety-knight", "别忽略兵的攻击", fen("g1" to 'K', "e4" to 'N', "g8" to 'k', "d5" to 'p', "b6" to 'p'), "e4", listOf("e4c5", "b6c5"), "d5 的兵"),
        Lesson("fork-king-queen", Topic.FORK, "将军顺便攻击后", fen("g1" to 'K', "d5" to 'N', "e8" to 'k', "b5" to 'q'),
            "用马同时攻击王和后。", listOf("马的攻击形状是一个 L。", "观察 c7：马能同时攻击 e8 和 b5。"), listOf("d5c7"),
            "马到 c7 将军，同时攻击 b5 的后。对方必须先解除将军，你随后就有吃后的机会。下面演示一种应对。", listOf("d5c7", "e8f8", "c7b5")),
        Lesson("fork-central", Topic.FORK, "寻找马的双攻格", fen("g1" to 'K', "e4" to 'N', "e8" to 'k', "f7" to 'q'),
            "用马同时攻击王和后。", listOf("从 e4 出发，先找能将军的格子。", "d6 同时靠近 e8 的王与 f7 的后。"), listOf("e4d6"),
            "d6 的马同时攻击 e8 的王和 f7 的后。先将军，迫使对手处理王的安全。下面演示一种应对。", listOf("e4d6", "e8f8", "d6f7")),
        Lesson("fork-close-king", Topic.FORK, "近处的王，也能双攻", fen("g1" to 'K', "f3" to 'N', "g6" to 'k', "d7" to 'q'),
            "用马同时攻击王和后。", listOf("找一个马能攻击 g6 和 d7 的格子。", "试着把马放到 e5。"), listOf("f3e5"),
            "马到 e5 将军，同时攻击 d7 的后。对方需要先移开王，随后马可以吃后。下面演示一种应对。", listOf("f3e5", "g6h6", "e5d7")),
        Lesson("pin-bishop", Topic.PIN, "被象牵制的马", fen("g1" to 'K', "b5" to 'B', "d1" to 'Q', "e8" to 'k', "c6" to 'n', "d4" to 'p'),
            "用后吃掉 d4 的兵。它看似有马保护，马真的能回吃吗？", listOf("沿 b5—c6—d7—e8 看：象、马、王在一条线上。", "c6 的马一走，e8 的王就暴露在象的攻击下。"), listOf("d1d4"),
            "后吃 d4 的兵。c6 的马被象牵制，不能走到 d4 回吃，否则自己的王会被将军。这叫绝对牵制。", pinnedRecapture = "c6d4"),
        Lesson("pin-rook", Topic.PIN, "车在王后面等着", fen("g1" to 'K', "e1" to 'R', "g4" to 'P', "e8" to 'k', "e7" to 'n', "f5" to 'p'),
            "用 g4 的兵吃掉 f5 的兵。保护它的马能动吗？", listOf("看 e 线：车、马和王排成一列。", "e7 的马不能离开这条线。"), listOf("g4f5"),
            "g4 的兵可以吃 f5。e7 的马不能回吃，因为它一走，e1 的车就直接将军。", pinnedRecapture = "e7f5"),
        Lesson("pin-save-queen", Topic.PIN, "看似危险的吃子", fen("g1" to 'K', "e1" to 'R', "h4" to 'Q', "e8" to 'k', "e7" to 'b', "g5" to 'p'),
            "用后吃掉 g5 的兵，检查 e7 的象能否回吃。", listOf("e7 的象挡在车和王之间。", "象离开 e 线会让自己的王被将军。"), listOf("h4g5"),
            "后可以吃 g5 的兵。虽然象的路线通向 g5，但象被车牵制，不能合法回吃。", pinnedRecapture = "e7g5"),
        mate("mate-queen", "后与王合作", fen("g6" to 'K', "f7" to 'Q', "h8" to 'k'), "你的王能保护后，并封住附近的逃格。"),
        mate("mate-backrank", "底线将杀", fen("g1" to 'K', "a1" to 'R', "g8" to 'k', "f7" to 'p', "g7" to 'p', "h7" to 'p'), "对方自己的兵挡住了王的退路。"),
        mate("mate-knight", "马也能将杀", fen("f1" to 'K', "g5" to 'N', "h8" to 'k', "g8" to 'r', "g7" to 'p', "h7" to 'p'), "王周围都是自己的棋子；马的将军不能被挡住。")
    )
    val all: List<Lesson> = white + TacticalLessons.additions + PracticalLessons.additions
    val diagnostic: List<Lesson> get() = listOf("safety-queen", "fork-king-queen", "pin-bishop", "mate-queen", "safety-rook", "mate-knight")
        .map { id -> all.first { it.id == id } }
}
