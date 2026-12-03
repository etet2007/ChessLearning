package com.chesslearning

import android.app.Application
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.chesslearning.chess.ChessRules
import com.chesslearning.course.CourseTopic
import com.chesslearning.endgame.*
import com.chesslearning.game.*
import com.github.bhlangonijr.chesslib.Side
import kotlinx.coroutines.CancellationException
import com.chesslearning.progress.ProgressStore
import com.chesslearning.training.*
import com.github.bhlangonijr.chesslib.Piece
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class Screen { HOME, PRACTICE, SUMMARY, ENDGAMES, ENDGAME, TOPICS, COURSE, GAME_SETUP, GAME, STUDIES, STUDY }
class LearningViewModel(application: Application) : AndroidViewModel(application) {
    val store = ProgressStore(File(application.filesDir, "progress.properties"))
    val daily = DailyPractice(File(application.filesDir, "daily.properties"), store)
    var dailyDate: String? = null
        private set
    var dailyActive by mutableStateOf(false)
        private set
    private val preferences = application.getSharedPreferences("learning", 0)
    var studyPage by mutableIntStateOf(preferences.getInt("studyPage", 15).takeIf { it in 1..29 } ?: 15)
        private set
    private var studyPractice = false
    var screen by mutableStateOf(Screen.HOME)
    var revision by mutableIntStateOf(0)
    var session: TrainingSession? = null
    var endgame: EndgameSession? = null
    var selected by mutableStateOf<String?>(null)
    var promotionMoves by mutableStateOf<List<String>>(emptyList())
    var thinking by mutableStateOf(false)
    var batchLabel by mutableStateOf("")
    var index by mutableIntStateOf(0)
    var diagnostic by mutableStateOf(false)
    var themed by mutableStateOf(false)
    var batchIndependent by mutableIntStateOf(0)
    var batchAssisted by mutableIntStateOf(0)
    var batchRevealed by mutableIntStateOf(0)
    var lastAttempt by mutableStateOf<Attempt?>(null)
    var lastMove by mutableStateOf<String?>(null)
    var demoRules by mutableStateOf<ChessRules?>(null)
    var demoStep by mutableIntStateOf(0)
    var demoMoves: List<String> = emptyList()
    var course by mutableStateOf<CourseTopic?>(null)
    var batch: List<Lesson> = emptyList()
    private val outcome = mutableMapOf<Topic, Pair<Int, Int>>()
    val diagnosisDone get() = preferences.getBoolean("diagnosisDone", false)
    var diagnosisSkipped by mutableStateOf(false)
    private var opponentJob: Job? = null
    private var generation = 0
    var game: GameSession? = preferences.getString("computerGame", null)?.let(GameSession::restore)
    var gameAnalysis by mutableStateOf<UciAnalysis?>(null)
    var gameHint by mutableStateOf<String?>(null)
    var gameError by mutableStateOf<String?>(null)
    var gameMessage by mutableStateOf<String?>(null)
    var analyzing by mutableStateOf(false)
    var replayPly by mutableStateOf<Int?>(null)
    private var gameEngine: StockfishEngine? = null

    fun startGame(side: Side, difficulty: Difficulty) {
        cancelOpponent()
        game = GameSession(side, difficulty)
        screen = Screen.GAME
        resetGameView()
        saveGame()
        refreshGame()
    }
    fun continueGame() {
        if (game == null) return
        cancelOpponent()
        screen = Screen.GAME
        resetGameView()
        refreshGame()
    }
    fun restartGame() { game?.let { startGame(it.learner, it.difficulty) } }
    fun undoGame() {
        val active = game ?: return
        cancelOpponent()
        active.undo()
        resetGameView()
        saveGame()
        refreshGame()
    }
    private fun resetGameView() {
        selected = null; promotionMoves = emptyList(); lastMove = game?.moves?.lastOrNull()
        gameHint = null; gameAnalysis = null; gameError = null; gameMessage = null; replayPly = null
        revision++
    }
    private fun saveGame() { preferences.edit().putString("computerGame", game?.serialize()).apply() }
    fun showGameHint() {
        val active = game ?: return
        if (active.result != GameResult.ACTIVE || active.rules.board.sideToMove != active.learner || replayPly != null) return
        val move = gameAnalysis?.bestMove
        if (move != null && move in active.rules.legalMoves()) { gameHint = move; selected = null }
    }
    fun replayGame(ply: Int) {
        val active = game ?: return
        cancelOpponent()
        replayPly = ply.coerceIn(0, active.moves.size)
        selected = null; promotionMoves = emptyList(); gameHint = null
    }
    fun leaveReplay() { resetGameView(); refreshGame() }
    fun refreshGame() {
        val active = game ?: return
        if (screen != Screen.GAME || replayPly != null || active.result != GameResult.ACTIVE) return
        cancelOpponent()
        gameError = null
        gameAnalysis = null
        val request = generation
        val position = active.positionCommand()
        val turn = active.rules.board.sideToMove
        val computerTurn = turn != active.learner
        thinking = computerTurn
        analyzing = !computerTurn
        val engine = StockfishEngine(File(getApplication<Application>().applicationInfo.nativeLibraryDir, "libstockfish.so"))
        gameEngine = engine
        opponentJob = viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    engine.search(position, turn, active.learner,
                        skill = if (computerTurn) active.difficulty.skill else 20,
                        millis = if (computerTurn) 700 else 3000)
                }
                if (generation != request || game !== active || screen != Screen.GAME || active.positionCommand() != position) return@launch
                thinking = false; analyzing = false
                if (computerTurn) {
                    val move = result.move ?: error("电脑没有返回走法，请重试。")
                    check(active.play(move)) { "电脑返回了无效走法，请重试。" }
                    lastMove = move; saveGame(); revision++
                    refreshGame()
                } else {
                    gameAnalysis = result.analysis
                    if (result.analysis == null) gameError = "暂时没有局面分析，请重试。"
                    revision++
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (generation == request && game === active && screen == Screen.GAME) {
                    thinking = false; analyzing = false
                    gameError = "电脑暂时无法分析。请点击重试；当前对局已保留。"
                    revision++
                }
            } finally { engine.cancel() }
        }
    }
    override fun onCleared() { cancelOpponent(); super.onCleared() }

    fun startDailyPractice() {
        val lessons = daily.lessons()
        startPractice(lessons, "今日练习")
        dailyActive = true
        dailyDate = daily.dateKey
        val remaining = lessons.indexOfFirst { daily.result(it.id) == null }
        if (remaining > 0) { index = remaining; loadLesson() }
    }
    private fun recordDailyResult() {
        if (!dailyActive) return
        val current = session ?: return
        val result = when {
            current.solved && current.hintsUsed == 0 && !current.revealed && !current.hadMistake -> DailyResult.INDEPENDENT
            current.solved -> DailyResult.ASSISTED
            current.showingAnswer -> DailyResult.REVEALED
            else -> return
        }
        daily.record(current.lesson.id, result, dailyDate ?: return)
    }
    fun startPractice(lessons: List<Lesson>, label: String, isDiagnosis: Boolean = false, isThemed: Boolean = false) {
        if (lessons.isEmpty()) return
        studyPractice = false
        dailyActive = false
        dailyDate = null
        batch = lessons
        batchLabel = label
        diagnostic = isDiagnosis
        themed = isThemed
        index = 0
        batchIndependent = 0; batchAssisted = 0; batchRevealed = 0
        outcome.clear()
        loadLesson()
        screen = Screen.PRACTICE
    }
    private fun loadLesson() {
        session = TrainingSession(batch[index], store)
        selected = null; promotionMoves = emptyList(); lastMove = null; lastAttempt = null; demoRules = null
        revision++
    }
    fun next() {
        val current = session ?: return
        if (!current.solved && !current.showingAnswer) return
        val independent = current.solved && !current.revealed && !current.hadMistake && current.hintsUsed == 0
        if (independent) batchIndependent++ else if (current.solved) batchAssisted++ else batchRevealed++
        val count = outcome[current.lesson.topic] ?: (0 to 0)
        outcome[current.lesson.topic] = (count.first + if (independent) 1 else 0) to (count.second + 1)
        if (index + 1 == batch.size) {
            if (diagnostic) preferences.edit().putBoolean("diagnosisDone", true).apply()
            screen = Screen.SUMMARY
        } else { index++; loadLesson() }
    }
    fun diagnosisResults(): List<String> = Topic.entries.mapNotNull { topic -> outcome[topic]?.let { "${topic.label}：独立完成 ${it.first} / ${it.second} 题" } }
    fun hint() { session?.hint(); revision++ }
    fun reveal() { session?.reveal(); recordDailyResult(); lastMove = session?.lastMove; lastAttempt = null; selected = null; demoRules = null; revision++ }
    fun retry() { session?.retry(); lastAttempt = null; selected = null; demoRules = null; lastMove = null; revision++ }
    fun showDemo(moves: List<String>) {
        val current = session ?: return
        demoRules = ChessRules(current.lesson.fen)
        demoMoves = moves; demoStep = 0; selected = null
    }
    fun advanceDemo() {
        val rules = demoRules ?: return
        if (demoStep < demoMoves.size) { rules.play(demoMoves[demoStep]); demoStep++; revision++ }
    }
    fun closeDemo() { demoRules = null; revision++ }
    fun clickSquare(square: String) {
        if (thinking || demoRules != null) return
        val rules = when (screen) {
            Screen.PRACTICE -> session?.rules
            Screen.GAME -> game?.rules
            else -> endgame?.rules
        }
        rules ?: return
        if (screen == Screen.PRACTICE && (session?.solved == true || session?.showingAnswer == true)) return
        if (screen == Screen.ENDGAME && (endgame?.result != EndgameResult.ACTIVE || rules.board.sideToMove != endgame?.learner)) return
        if (screen == Screen.GAME && (replayPly != null || game?.result != GameResult.ACTIVE || rules.board.sideToMove != game?.learner)) return
        val piece = rules.piece(square)
        if (piece != Piece.NONE && piece.pieceSide == rules.board.sideToMove) {
            if (screen == Screen.PRACTICE) lastAttempt = null
            selected = if (selected == square) null else square
            return
        }
        val from = selected ?: return
        val candidate = from + square
        val promotions = rules.legalMoves().filter { it.length == 5 && it.startsWith(candidate) }
        if (promotions.isNotEmpty()) promotionMoves = promotions else submit(candidate)
    }
    fun submit(move: String) {
        promotionMoves = emptyList()
        selected = null
        if (screen == Screen.PRACTICE) {
            val result = session?.submit(move)
            if (result != Attempt.FINISHED) lastAttempt = result
            if (result == Attempt.CORRECT || result == Attempt.CONTINUE) lastMove = session?.lastMove
            if (result == Attempt.CORRECT) recordDailyResult()
        } else if (screen == Screen.GAME) {
            val active = game ?: return
            if (replayPly != null || thinking || active.rules.board.sideToMove != active.learner) return
            if (active.play(move)) {
                cancelOpponent()
                lastMove = move; gameHint = null; gameAnalysis = null; gameError = null; gameMessage = null
                saveGame(); revision++
                refreshGame()
            } else { gameMessage = "这步不能走，请检查王的安全和走棋规则。" }
        } else {
            val active = endgame ?: return
            if (active.play(move)) {
                lastMove = move
                revision++
                if (active.result == EndgameResult.ACTIVE) respond()
            }
        }
        revision++
    }
    fun startEndgame(exercise: Endgame) {
        cancelOpponent()
        endgame = EndgameSession(exercise)
        selected = null; promotionMoves = emptyList(); lastMove = null
        screen = Screen.ENDGAME; revision++
    }
    fun restartEndgame() {
        cancelOpponent(); endgame?.restart()
        selected = null; lastMove = null; promotionMoves = emptyList(); revision++
    }
    private fun respond() {
        val active = endgame ?: return
        val request = generation
        thinking = true
        opponentJob = viewModelScope.launch {
            val move = withContext(Dispatchers.Default) { EndgameOpponent.choose(active.rules.fen, active.learner) }
            if (generation == request && active === endgame && screen == Screen.ENDGAME) {
                if (move != null) { active.play(move); lastMove = move }
                thinking = false; revision++
            }
        }
    }
    private fun cancelOpponent() { generation++; gameEngine?.cancel(); gameEngine = null; opponentJob?.cancel(); thinking = false; analyzing = false }
    fun back() {
        cancelOpponent(); selected = null; promotionMoves = emptyList(); demoRules = null
        screen = when (screen) {
            Screen.STUDY -> Screen.STUDIES
            Screen.COURSE -> Screen.TOPICS
            Screen.ENDGAME -> Screen.ENDGAMES
            Screen.PRACTICE, Screen.SUMMARY -> if (studyPractice) Screen.STUDY else if (themed && course != null) Screen.COURSE else Screen.HOME
            else -> Screen.HOME
        }
        if (screen == Screen.COURSE) resetCourseExample()
    }
    fun openStudy(page: Int) {
        cancelOpponent()
        studyPage = com.chesslearning.course.StudyLibrary.chapter(page).page
        preferences.edit().putInt("studyPage", studyPage).apply()
        screen = Screen.STUDY
    }
    fun startStudyPractice() {
        val chapter = com.chesslearning.course.StudyLibrary.chapter(studyPage)
        val lessons = chapter.practiceLessons()
        if (lessons.isEmpty()) return
        startPractice(lessons, "${chapter.group} · 相关能力练习", isThemed = true)
        studyPractice = true
    }
    fun openCourse(value: CourseTopic) {
        course = value
        val example = Lessons.all.first { it.id == value.exampleLessonId }
        demoRules = ChessRules(example.fen)
        demoMoves = example.demonstration.ifEmpty { listOf(example.answers.first()) }
        demoStep = 0
        screen = Screen.COURSE
    }
    fun resetCourseExample() {
        val value = course ?: return
        val example = Lessons.all.first { it.id == value.exampleLessonId }
        demoRules = ChessRules(example.fen)
        demoMoves = example.demonstration.ifEmpty { listOf(example.answers.first()) }
        demoStep = 0; revision++
    }
}
