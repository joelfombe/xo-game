package com.game.xo_game.core.series

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MoveTimeLimitTest {

    @Test
    fun offHasNoSeconds() {
        assertNull(MoveTimeLimit.OFF.seconds)
    }

    @Test
    fun localOptionsAreOffTenAndFifteenSeconds() {
        assertEquals(listOf(null, 10, 15), MoveTimeLimit.LOCAL_OPTIONS.map { it.seconds })
        assertEquals(MoveTimeLimit.OFF, MoveTimeLimit.LOCAL_DEFAULT)
    }

    @Test
    fun roomOptionsAreTenFifteenThirtyAndOff() {
        assertEquals(listOf(10, 15, 30, null), MoveTimeLimit.ROOM_OPTIONS.map { it.seconds })
        assertEquals(15, MoveTimeLimit.ONLINE_DEFAULT.seconds)
    }

    @Test
    fun lowTimeWarningFitsInsideEveryLimit() {
        MoveTimeLimit.entries.mapNotNull { it.seconds }.forEach {
            assertTrue(MoveTimeLimit.LOW_TIME_SECONDS < it)
        }
    }
}
