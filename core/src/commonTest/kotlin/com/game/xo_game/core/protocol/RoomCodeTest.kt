package com.game.xo_game.core.protocol

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RoomCodeTest {

    @Test
    fun generatedCodesUseOnlyUnambiguousCharacters() {
        val random = Random(1)
        repeat(500) {
            val code = RoomCode.generate(random)
            assertEquals(RoomCode.LENGTH, code.length)
            assertTrue(code.all { it in RoomCode.ALPHABET }, code)
            assertEquals(code, RoomCode.normalize(code))
        }
        assertTrue("0O1I".none { it in RoomCode.ALPHABET })
    }

    @Test
    fun normalizeAcceptsSpacesDashesAndLowerCase() {
        assertEquals("K7Q4ZP", RoomCode.normalize(" k7q 4zp "))
        assertEquals("K7Q4ZP", RoomCode.normalize("K7Q-4ZP"))
    }

    @Test
    fun normalizeRejectsWrongLengthOrCharacters() {
        assertNull(RoomCode.normalize("K7Q4Z"))
        assertNull(RoomCode.normalize("K7Q4ZPX"))
        assertNull(RoomCode.normalize("K7Q4Z!"))
        assertNull(RoomCode.normalize("K7Q4Z0"))
    }

    @Test
    fun formatSplitsTheCodeInTwoHalves() {
        assertEquals("K7Q 4ZP", RoomCode.format("K7Q4ZP"))
    }
}
