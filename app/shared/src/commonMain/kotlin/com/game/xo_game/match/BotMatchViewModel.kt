package com.game.xo_game.match

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.game.xo_game.core.bot.Bot
import com.game.xo_game.core.bot.Difficulty
import com.game.xo_game.core.bot.createBot
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.player.PlayerProfile
import com.game.xo_game.core.series.GameRecord
import com.game.xo_game.core.series.Seat
import com.game.xo_game.core.series.Series
import com.game.xo_game.core.series.SeriesLength
import com.game.xo_game.core.series.SeriesResult
import com.game.xo_game.core.series.SeriesStatus
import com.game.xo_game.feedback.GameCue
import com.game.xo_game.i18n.tr
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class BotMatchViewModel(
    private val profile: PlayerProfile,
    private val difficulty: Difficulty,
    yourFirstMark: Mark,
    private val random: Random = Random.Default,
    private val thinkTime: ClosedRange<Duration> = 450.milliseconds..800.milliseconds,
    private val bot: Bot = difficulty.createBot(random),
    private val onFinished: (Outcome) -> Unit = {},
) : ViewModel() {

    private var series = Series.start(
        length = SeriesLength.SINGLE_GAME,
        firstXSeat = if (yourFirstMark == Mark.X) YOU else BOT,
    )
    private var earlierRecords: List<GameRecord> = emptyList()
    private var botJob: Job? = null

    private val _state = MutableStateFlow(render())
    val state: StateFlow<MatchUiState> = _state.asStateFlow()

    private val _cues = Channel<GameCue>(Channel.BUFFERED)
    val cues: Flow<GameCue> = _cues.receiveAsFlow()

    init {
        scheduleBotIfNeeded()
    }

    fun play(cell: Int) {
        if (series.turnSeat != YOU) return
        val next = series.play(YOU, cell) as? SeriesResult.Accepted ?: return
        _cues.trySend(GameCue.Move(series.markOf(YOU), byYou = true))
        apply(next.series)
    }

    fun resign() {
        val next = series.resign(YOU) as? SeriesResult.Accepted ?: return
        apply(next.series)
    }

    fun leave() {
        botJob?.cancel()
        val next = series.forfeit(YOU) as? SeriesResult.Accepted ?: return
        series = next.series
        _state.value = render()
    }

    fun rematch() {
        if (!series.isOver) return
        botJob?.cancel()
        earlierRecords = earlierRecords + series.records
        series = series.rematch()
        _state.value = render()
        scheduleBotIfNeeded()
    }

    private fun apply(next: Series) {
        val wasPlaying = series.status is SeriesStatus.Playing
        series = next
        val rendered = render()
        _state.value = rendered
        val result = rendered.result
        if (wasPlaying && result != null) {
            botJob?.cancel()
            _cues.trySend(GameCue.GameOver(result.outcome))
            onFinished(result.outcome)
        }
        scheduleBotIfNeeded()
    }

    private fun scheduleBotIfNeeded() {
        if (series.turnSeat != BOT || botJob?.isActive == true) return
        botJob = viewModelScope.launch {
            delay(randomThinkTime())
            val current = series
            if (current.turnSeat != BOT) return@launch
            val cell = bot.chooseMove(current.game)
            val next = current.play(BOT, cell) as? SeriesResult.Accepted ?: return@launch
            botJob = null
            _cues.trySend(GameCue.Move(current.markOf(BOT), byYou = false))
            apply(next.series)
        }
    }

    private fun randomThinkTime(): Duration {
        val min = thinkTime.start.inWholeMilliseconds
        val max = thinkTime.endInclusive.inWholeMilliseconds
        return if (max <= min) thinkTime.start else random.nextLong(min, max + 1).milliseconds
    }

    private fun render(): MatchUiState = MatchUiState(
        title = tr("vs Bot"),
        subtitle = difficulty.label,
        you = PlayerCard(
            name = tr("{0} (you)", profile.name),
            detail = tr("Guest · Unrated"),
            avatar = profile.avatar,
            mark = series.markOf(YOU),
        ),
        opponent = PlayerCard(
            name = tr("Bot"),
            detail = difficulty.label,
            avatar = BOT_AVATAR,
            mark = series.markOf(BOT),
        ),
        opponentShortName = tr("Bot"),
        cells = series.game.board.toList(),
        winningCells = series.winningCells(),
        hintCells = if (series.turnFor(YOU) == Turn.YOU) series.hintCells() else emptySet(),
        turn = series.turnFor(YOU),
        moves = series.moveEntries(YOU),
        tally = (earlierRecords + series.records).tallyFor(YOU),
        result = series.resultFor(YOU),
        canResign = series.status is SeriesStatus.Playing,
    )

    private companion object {
        val YOU = Seat.FIRST
        val BOT = Seat.SECOND
        const val BOT_AVATAR = 4
    }
}

val Difficulty.label: String
    get() = when (this) {
        Difficulty.EASY -> tr("Easy")
        Difficulty.MEDIUM -> tr("Medium")
        Difficulty.IMPOSSIBLE -> tr("Impossible")
    }
