package com.game.xo_game.core.player

import kotlin.random.Random

enum class NameError { TOO_SHORT, TOO_LONG, INVALID_CHARACTERS, INVALID_TAG }

sealed interface NameResult {
    data class Valid(val name: String) : NameResult
    data class Invalid(val error: NameError) : NameResult
}

object GuestNames {
    const val MIN_LENGTH = 2
    const val MAX_LENGTH = 12
    const val TAG_DIGITS = 4
    const val MAX_INPUT_LENGTH = MAX_LENGTH + 1 + TAG_DIGITS

    private val animals = listOf(
        "Fox", "Lion", "Owl", "Panda", "Otter", "Tiger", "Koala", "Wolf", "Bear", "Hawk",
        "Seal", "Lynx", "Moose", "Gecko", "Crab", "Robin", "Bison", "Llama", "Shark", "Mole",
    )

    fun random(random: Random = Random.Default): String = "${animals.random(random)}#${tag(random)}"

    fun tag(random: Random = Random.Default): String =
        random.nextInt(0, 10_000).toString().padStart(TAG_DIGITS, '0')

    fun normalize(input: String, random: Random = Random.Default): NameResult {
        val trimmed = input.trim()
        val base = trimmed.substringBefore('#').trim()
        val tag = if ('#' in trimmed) trimmed.substringAfter('#') else null
        return when {
            base.length < MIN_LENGTH -> NameResult.Invalid(NameError.TOO_SHORT)
            base.length > MAX_LENGTH -> NameResult.Invalid(NameError.TOO_LONG)
            !base.all { it.isLetterOrDigit() || it == '_' } -> NameResult.Invalid(NameError.INVALID_CHARACTERS)
            tag != null && !(tag.length == TAG_DIGITS && tag.all { it in '0'..'9' }) ->
                NameResult.Invalid(NameError.INVALID_TAG)
            else -> NameResult.Valid("$base#${tag ?: tag(random)}")
        }
    }
}
