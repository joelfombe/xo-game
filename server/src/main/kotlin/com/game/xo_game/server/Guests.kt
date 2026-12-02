package com.game.xo_game.server

import com.game.xo_game.core.player.GuestNames
import com.game.xo_game.core.player.NameResult
import com.game.xo_game.core.player.PlayerProfile
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID
import kotlin.random.Random

data class Guest(val id: String, val token: String, val name: String, val avatar: Int)

interface GuestStore {
    fun findByToken(token: String): Guest?
    fun create(name: String, avatar: Int): Guest?
}

class InMemoryGuestStore(private val random: Random = Random.Default) : GuestStore {
    private val byToken = mutableMapOf<String, Guest>()
    private val names = mutableSetOf<String>()
    private val secureRandom = SecureRandom()

    @Synchronized
    override fun findByToken(token: String): Guest? = byToken[token]

    @Synchronized
    override fun create(name: String, avatar: Int): Guest? {
        val valid = (GuestNames.normalize(name, random) as? NameResult.Valid)?.name ?: return null
        if (avatar !in PlayerProfile.AVATAR_RANGE) return null
        val unique = uniqueName(valid) ?: return null
        val guest = Guest(id = UUID.randomUUID().toString(), token = newToken(), name = unique, avatar = avatar)
        byToken[guest.token] = guest
        names += unique
        return guest
    }

    private fun uniqueName(name: String): String? {
        if (name !in names) return name
        val base = name.substringBefore('#')
        return generateSequence { "$base#${GuestNames.tag(random)}" }.take(MAX_TAG_ATTEMPTS).firstOrNull { it !in names }
    }

    private fun newToken(): String {
        val bytes = ByteArray(TOKEN_BYTES).also(secureRandom::nextBytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    private companion object {
        const val TOKEN_BYTES = 24
        const val MAX_TAG_ATTEMPTS = 50
    }
}
