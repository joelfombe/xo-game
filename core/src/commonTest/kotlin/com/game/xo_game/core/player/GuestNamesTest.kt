package com.game.xo_game.core.player

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class GuestNamesTest {

    private fun valid(input: String, random: Random = Random(1)): String =
        assertIs<NameResult.Valid>(GuestNames.normalize(input, random)).name

    private fun error(input: String): NameError =
        assertIs<NameResult.Invalid>(GuestNames.normalize(input)).error

    @Test
    fun randomNamesAreValidAndTagged() {
        val random = Random(42)
        repeat(500) {
            val name = GuestNames.random(random)
            assertTrue(Regex("^[A-Za-z]+#\\d{4}$").matches(name), name)
            assertEquals(name, valid(name))
        }
    }

    @Test
    fun keepsAnExistingTag() {
        assertEquals("Fox#4821", valid("Fox#4821"))
        assertEquals("Fox#0007", valid("  Fox#0007  "))
    }

    @Test
    fun addsATagWhenMissing() {
        val name = valid("Joel")
        assertTrue(Regex("^Joel#\\d{4}$").matches(name), name)
    }

    @Test
    fun tagIsDeterministicForTheSameRandom() {
        assertEquals(valid("Joel", Random(3)), valid("Joel", Random(3)))
    }

    @Test
    fun acceptsLettersFromOtherAlphabetsDigitsAndUnderscore() {
        assertEquals("João_2#1234", valid("João_2#1234"))
    }

    @Test
    fun trimsSpacesAroundTheBase() {
        assertEquals("Fox#4821", valid(" Fox #4821"))
    }

    @Test
    fun rejectsShortNames() {
        assertEquals(NameError.TOO_SHORT, error(""))
        assertEquals(NameError.TOO_SHORT, error("   "))
        assertEquals(NameError.TOO_SHORT, error("A"))
        assertEquals(NameError.TOO_SHORT, error("#4821"))
    }

    @Test
    fun acceptsTheLengthLimits() {
        assertEquals("Ab#1234", valid("Ab#1234"))
        assertEquals("Abcdefghijkl#1234", valid("Abcdefghijkl#1234"))
    }

    @Test
    fun rejectsLongNames() {
        assertEquals(NameError.TOO_LONG, error("Abcdefghijklm"))
    }

    @Test
    fun rejectsSpacesAndSymbolsInsideTheName() {
        assertEquals(NameError.INVALID_CHARACTERS, error("Big Fox"))
        assertEquals(NameError.INVALID_CHARACTERS, error("Fox!"))
        assertEquals(NameError.INVALID_CHARACTERS, error("Fox-1"))
    }

    @Test
    fun rejectsMalformedTags() {
        assertEquals(NameError.INVALID_TAG, error("Fox#"))
        assertEquals(NameError.INVALID_TAG, error("Fox#123"))
        assertEquals(NameError.INVALID_TAG, error("Fox#12345"))
        assertEquals(NameError.INVALID_TAG, error("Fox#12a4"))
        assertEquals(NameError.INVALID_TAG, error("Fox#12#34"))
    }

    @Test
    fun maxInputLengthFitsTheLongestValidName() {
        assertEquals(GuestNames.MAX_INPUT_LENGTH, "Abcdefghijkl#1234".length)
    }
}
