package com.game.xo_game.core.series

enum class MoveTimeLimit(val seconds: Int?) {
    OFF(null),
    TEN_SECONDS(10),
    FIFTEEN_SECONDS(15),
    THIRTY_SECONDS(30);

    companion object {
        const val LOW_TIME_SECONDS = 5

        val LOCAL_OPTIONS: List<MoveTimeLimit> = listOf(OFF, TEN_SECONDS, FIFTEEN_SECONDS)
        val ROOM_OPTIONS: List<MoveTimeLimit> = listOf(TEN_SECONDS, FIFTEEN_SECONDS, THIRTY_SECONDS, OFF)
        val ONLINE_DEFAULT: MoveTimeLimit = FIFTEEN_SECONDS
        val LOCAL_DEFAULT: MoveTimeLimit = OFF
    }
}
