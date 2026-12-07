package com.game.xo_game.core.protocol

import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.engine.WinLine
import com.game.xo_game.core.series.GameEndReason
import com.game.xo_game.core.series.MoveTimeLimit
import com.game.xo_game.core.series.Seat
import com.game.xo_game.core.series.SeriesLength
import kotlinx.serialization.Serializable

const val PROTOCOL_VERSION = 1

const val QUICK_MATCH_INTRO_MILLIS = 3_000L

@Serializable
enum class Platform { ANDROID, WEB }

@Serializable
enum class Reaction(val label: String) {
    GG("GG"),
    NICE("Nice!"),
    OOPS("Oops"),
    HAHA("Haha"),
    WOW("Wow"),
}

@Serializable
data class PlayerInfo(val id: String, val name: String, val avatar: Int, val platform: Platform)

@Serializable
enum class HostMark { X, O, RANDOM }

@Serializable
data class RoomSettings(
    val length: SeriesLength = SeriesLength.SINGLE_GAME,
    val hostMark: HostMark = HostMark.RANDOM,
    val timeLimit: MoveTimeLimit = MoveTimeLimit.ONLINE_DEFAULT,
)

@Serializable
data class RoomView(
    val code: String,
    val host: PlayerInfo,
    val guest: PlayerInfo?,
    val settings: RoomSettings,
    val expiresAt: Long?,
)

@Serializable
enum class RoomClosedReason { EXPIRED, HOST_LEFT }

@Serializable
enum class MatchMode { QUICK_MATCH, ROOM }

@Serializable
data class MatchInfo(
    val matchId: String,
    val mode: MatchMode,
    val you: Seat,
    val first: PlayerInfo,
    val second: PlayerInfo,
    val length: SeriesLength,
    val timeLimit: MoveTimeLimit,
)

@Serializable
data class Score(val firstWins: Int, val secondWins: Int, val draws: Int)

@Serializable
data class GameSummary(val winner: Seat?, val reason: GameEndReason, val winLines: List<WinLine>)

@Serializable
data class MatchSnapshot(
    val board: List<Mark?>,
    val xSeat: Seat,
    val turn: Seat?,
    val gameNumber: Int,
    val score: Score,
    val moves: List<Int>,
    val lastGame: GameSummary?,
    val turnTimeouts: Int,
    val deadline: Long?,
    val serverTime: Long,
)

@Serializable
enum class MatchEndReason { DECIDED, FORFEIT, DISCONNECTED }

@Serializable
data class MatchResult(val winner: Seat?, val reason: MatchEndReason, val score: Score)

@Serializable
enum class MatchOutcome { WIN, DRAW, LOSS }

@Serializable
data class PlayerStats(
    val games: Int = 0,
    val wins: Int = 0,
    val draws: Int = 0,
    val losses: Int = 0,
    val bestStreak: Int = 0,
    val currentStreak: Int = 0,
) {
    val winRate: Int get() = if (games == 0) 0 else (wins * 100 + games / 2) / games
}

@Serializable
data class HistoryEntry(
    val matchId: String,
    val opponent: PlayerInfo,
    val mode: MatchMode,
    val length: SeriesLength,
    val outcome: MatchOutcome,
    val endedAt: Long,
)

@Serializable
data class ProfileView(
    val stats: PlayerStats,
    val history: List<HistoryEntry>,
    val joinedAt: Long,
    val serverTime: Long,
)

@Serializable
enum class ErrorCode {
    UPDATE_REQUIRED,
    NOT_SIGNED_IN,
    BAD_MESSAGE,
    INVALID_PROFILE,
    ROOM_NOT_FOUND,
    NOT_HOST,
    ROOM_NOT_READY,
    ALREADY_PLAYING,
    NOT_PLAYING,
    NOT_YOUR_TURN,
    CELL_OCCUPIED,
    CELL_OUT_OF_RANGE,
    GAME_OVER,
}
