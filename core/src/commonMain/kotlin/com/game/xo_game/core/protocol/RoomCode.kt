package com.game.xo_game.core.protocol

import kotlin.random.Random

object RoomCode {
    const val LENGTH = 6
    const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    fun generate(random: Random): String = buildString {
        repeat(LENGTH) { append(ALPHABET[random.nextInt(ALPHABET.length)]) }
    }

    fun normalize(input: String): String? {
        val code = input.filterNot { it.isWhitespace() || it == '-' }.uppercase()
        return code.takeIf { it.length == LENGTH && it.all { char -> char in ALPHABET } }
    }

    fun format(code: String): String = "${code.take(LENGTH / 2)} ${code.drop(LENGTH / 2)}"
}
