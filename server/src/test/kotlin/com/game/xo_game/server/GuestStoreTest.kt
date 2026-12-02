package com.game.xo_game.server

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GuestStoreTest {

    private val store = InMemoryGuestStore(Random(1))

    @Test
    fun aGuestIsFoundByItsToken() {
        val guest = assertNotNull(store.create("Fox#4821", 1))
        assertEquals(guest, store.findByToken(guest.token))
        assertNull(store.findByToken("unknown"))
    }

    @Test
    fun aNameWithoutTagGetsOne() {
        val guest = assertNotNull(store.create("Fox", 0))
        assertTrue(Regex("Fox#\\d{4}").matches(guest.name), guest.name)
    }

    @Test
    fun aTakenNameGetsANewTag() {
        val first = assertNotNull(store.create("Fox#4821", 0))
        val second = assertNotNull(store.create("Fox#4821", 0))
        assertNotEquals(first.name, second.name)
        assertTrue(second.name.startsWith("Fox#"))
    }

    @Test
    fun tokensAndIdsAreUnique() {
        val guests = List(100) { assertNotNull(store.create("Owl", 0)) }
        assertEquals(100, guests.map { it.token }.toSet().size)
        assertEquals(100, guests.map { it.id }.toSet().size)
    }

    @Test
    fun invalidProfilesAreRefused() {
        assertNull(store.create("x", 0))
        assertNull(store.create("Fox", 5))
        assertNull(store.create("Fox!", 0))
    }
}
