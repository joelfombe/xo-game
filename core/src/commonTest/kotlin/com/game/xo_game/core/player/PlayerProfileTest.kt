package com.game.xo_game.core.player

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PlayerProfileTest {

    @Test
    fun shortNameDropsTheTag() {
        assertEquals("Fox", PlayerProfile("Fox#4821", 0).shortName)
    }

    @Test
    fun shortNameKeepsNamesWithoutTag() {
        assertEquals("Fox", PlayerProfile("Fox", 0).shortName)
    }

    @Test
    fun shortNameFallsBackToFullNameWhenOnlyTagIsPresent() {
        assertEquals("#4821", PlayerProfile("#4821", 0).shortName)
    }

    @Test
    fun rejectsBlankNames() {
        assertFailsWith<IllegalArgumentException> { PlayerProfile(" ", 0) }
    }

    @Test
    fun rejectsAvatarsOutsideThePalette() {
        assertFailsWith<IllegalArgumentException> { PlayerProfile("Fox#4821", -1) }
        assertFailsWith<IllegalArgumentException> { PlayerProfile("Fox#4821", PlayerProfile.AVATAR_COUNT) }
    }
}
