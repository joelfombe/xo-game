package com.game.xo_game.i18n

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.game.xo_game.settings.AppLanguage

object Language {
    var current by mutableStateOf(AppLanguage.ENGLISH)
}

fun tr(english: String): String = when (Language.current) {
    AppLanguage.ENGLISH -> english
    AppLanguage.PORTUGUESE -> Portuguese[english] ?: english
}

fun tr(english: String, vararg args: Any?): String =
    args.foldIndexed(tr(english)) { index, text, arg -> text.replace("{$index}", arg.toString()) }

internal val PortugueseTables: List<Map<String, String>> = listOf(
    onlinePt,
    homePt,
    matchPt,
    commonPt,
)

internal val Portuguese: Map<String, String> by lazy { PortugueseTables.fold(emptyMap()) { all, table -> all + table } }
