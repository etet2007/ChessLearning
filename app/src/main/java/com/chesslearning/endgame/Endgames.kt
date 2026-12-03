package com.chesslearning.endgame

enum class EndgameGoal { MATE, PROMOTE }
data class Endgame(val id: String, val title: String, val fen: String, val goal: EndgameGoal, val tips: List<String>)
object Endgames {
    val all = listOf(
        Endgame("queen", "后与王：收住最后一步", "7k/4Q3/5K2/8/8/8/8/8 w - - 0 1", EndgameGoal.MATE,
            listOf("让后限制对方王的活动范围。", "用自己的王保护后，逐步逼近。", "下之前检查：这是将军，还是把对方逼和了？")),
        Endgame("rook", "车与王：协作将杀", "5k2/1R6/5K2/8/8/8/8/8 w - - 0 1", EndgameGoal.MATE,
            listOf("车负责封住一排或一列。", "王负责控制对方王的逃格。", "车不要放到对方王能直接吃到的位置。")),
        Endgame("pawn", "王兵：护送到升变", "6k1/8/3PK3/8/8/8/8/8 w - - 0 1", EndgameGoal.PROMOTE,
            listOf("本局目标是安全把兵送到最后一排。", "用王保护兵的前进路线。", "升变可以选择后、车、象或马；本练习到升变即结束。"))
    )
}
