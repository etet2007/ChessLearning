package com.chesslearning.course

import com.chesslearning.training.Lesson
import com.chesslearning.training.Lessons
import com.chesslearning.training.Topic
import com.chesslearning.training.LessonStage

data class CourseTopic(val id: String, val title: String, val learningGoals: List<String>, val exampleLessonId: String,
                       val practiceTopic: Topic) {
    fun practiceLessons(stage: LessonStage? = null): List<Lesson> = Lessons.all
        .filter { it.topic == practiceTopic && (stage == null || it.stage == stage) }
        .sortedBy { it.stage.ordinal }
}
object CourseTopics {
    val all = listOf(
        CourseTopic("fork", "双攻：一子，两处威胁", listOf("一步同时攻击两个目标，让对手难以兼顾。", "带将军的双攻更容易抓住机会，因为对方必须先应将。", "双攻之后仍要计算：对方能否吃掉你的攻击子，或同时解除威胁？"),
            "fork-king-queen", Topic.FORK),
        CourseTopic("pin", "牵制：它真的能动吗？", listOf("看清三个位置：攻击子、挡路的棋子、后方目标。", "后方是王时，挡路的子不能走出让王被将军的一步，这叫绝对牵制。", "后方是后或车时，棋子通常仍可合法移动，这叫相对牵制；先算得失。"),
            "pin-bishop", Topic.PIN),
        CourseTopic("safety", "落子安全：先别送子", listOf("先找正在被攻击的棋子，不能只顾吃子。", "撤退时检查目标格，也检查原来保护的棋子。", "车、象、后看线路，马看跳跃，兵斜着攻击。"), "safety-queen", Topic.SAFETY),
        CourseTopic("threat", "应对威胁：她下一步想做什么？", listOf("先检查自己是否被将军，再找对手下一步的将军、吃子与威胁。", "应对威胁可以撤退、增加保护、挡住线路，或消除攻击子；先确认合法。", "王被自己兵堵住时，注意底线将杀；留逃格也要检查对方其他攻击。"), "threat-backrank", Topic.THREAT),
        CourseTopic("plan", "没有战术时：选一步有目的的棋", listOf("每回合依次看对手威胁、找将军吃子、选两三个候选步、检查对手最强回应。", "开局争夺中心，发展马象，条件合适时易位；不要只顾用后吃兵。", "没有直接战术时，改善最不活跃的棋子，让车参与开放线、给象打开路线。", "本课程按明确目标练习，多种合理答案可以通过；不宣称唯一最优步。"), "plan-knight", Topic.PLAN),
        CourseTopic("skewer", "串击：前面的让开，后面的暴露", listOf("攻击前方的王或高价值棋子，让后方目标暴露在同一条线上。", "攻击子必须安全；将军也可能被对方王直接吃掉。", "算到后续交换结束，后方目标有保护时，串击不一定赚子。"), "skewer-rook", Topic.SKEWER),
        CourseTopic("discovery", "闪击：挪开一子，打开一条线", listOf("挪开挡路的棋子，让后方的车、象或后发动攻击。", "挪开的棋子也能制造威胁；带将军的闪击更有强制性。", "先检查自己的王和棋子安全，不要打开通向自己王的线路。"), "discovery-bishop", Topic.DISCOVERY),
        CourseTopic("mate", "一步将杀：检查每一个解围办法", listOf("先确认对方王正在被将军，再检查能否逃王、吃将军子或挡将。", "后、车、象与马有不同的杀法，自己的棋子要互相配合。", "对方没有合法走法但没被将军，是逼和；不要把赢棋走成和棋。"), "mate-queen", Topic.MATE)
    )
}
