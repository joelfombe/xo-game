package com.game.xo_game.server

import com.game.xo_game.core.player.GuestNames
import com.game.xo_game.core.player.NameResult
import com.game.xo_game.core.player.PlayerProfile
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID
import kotlin.random.Random

data class Guest(val id: String, val token: String, val name: String, val avatar: Int, val createdAt: Long = 0)

interface GuestStore {
    fun findByToken(token: String): Guest?
    fun create(name: String, avatar: Int): Guest?
    fun update(guest: Guest, name: String, avatar: Int): Guest?
}

class InMemoryGuestStore(
    private val random: Random = Random.Default,
    private val clock: () -> Long = System::currentTimeMillis,
) : GuestStore {
    private val byToken = mutableMapOf<String, Guest>()
    private val names = mutableSetOf<String>()
    private val secureRandom = SecureRandom()

    @Synchronized
    override fun findByToken(token: String): Guest? = byToken[token]

    @Synchronized
    override fun create(name: String, avatar: Int): Guest? {
        val valid = validGuest(name, avatar, random) ?: return null
        val unique = uniqueName(valid, random) { it in names } ?: return null
        val guest = Guest(UUID.randomUUID().toString(), newToken(secureRandom), unique, avatar, clock())
        byToken[guest.token] = guest
        names += unique
        return guest
    }

    @Synchronized
    override fun update(guest: Guest, name: String, avatar: Int): Guest? {
        val valid = validGuest(name, avatar, random) ?: return null
        val unique = if (valid == guest.name) valid else uniqueName(valid, random) { it in names } ?: return null
        val updated = guest.copy(name = unique, avatar = avatar)
        names -= guest.name
        names += unique
        byToken[guest.token] = updated
        return updated
    }
}

internal fun validGuest(name: String, avatar: Int, random: Random): String? {
    val valid = (GuestNames.normalize(name, random) as? NameResult.Valid)?.name ?: return null
    return valid.takeIf { avatar in PlayerProfile.AVATAR_RANGE }
}

internal fun uniqueName(name: String, random: Random, taken: (String) -> Boolean): String? {
    if (!taken(name)) return name
    val base = name.substringBefore('#')
    return generateSequence { "$base#${GuestNames.tag(random)}" }.take(MAX_TAG_ATTEMPTS).firstOrNull { !taken(it) }
}

internal fun newToken(secureRandom: SecureRandom): String {
    val bytes = ByteArray(TOKEN_BYTES).also(secureRandom::nextBytes)
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
}

private const val TOKEN_BYTES = 24
private const val MAX_TAG_ATTEMPTS = 50
