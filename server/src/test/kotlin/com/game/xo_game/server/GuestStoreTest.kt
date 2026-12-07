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
    fun aGuestCanChangeNameAndAvatar() {
        val fox = assertNotNull(store.create("Fox#4821", 0))
        val owl = assertNotNull(store.create("Owl#1111", 1))
        val renamed = assertNotNull(store.update(fox, "Hawk#2000", 3))
        assertEquals(Guest(fox.id, fox.token, "Hawk#2000", 3, fox.createdAt), renamed)
        assertEquals(renamed, store.findByToken(fox.token))
        val clash = assertNotNull(store.update(renamed, owl.name, 3))
        assertNotEquals(owl.name, clash.name)
        assertNull(store.update(clash, "x", 0))
        assertNotNull(store.create("Fox#4821", 0)).also { assertEquals("Fox#4821", it.name) }
    }

    @Test
    fun invalidProfilesAreRefused() {
        assertNull(store.create("x", 0))
        assertNull(store.create("Fox", 5))
        assertNull(store.create("Fox!", 0))
    }
}
