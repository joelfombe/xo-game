package com.game.xo_game.i18n

import com.game.xo_game.settings.AppLanguage
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TranslateTest {

    @AfterTest
    fun reset() {
        Language.current = AppLanguage.ENGLISH
    }

    @Test
    fun englishIsReturnedAsIsAndPortugueseIsLookedUp() {
        assertEquals("Cancel", tr("Cancel"))
        Language.current = AppLanguage.PORTUGUESE
        assertEquals("Cancelar", tr("Cancel"))
        assertEquals("Not translated", tr("Not translated"))
    }

    @Test
    fun placeholdersAreFilledInBothLanguages() {
        assertEquals("a b", tr("{0} {1}", "a", "b"))
    }

    @Test
    fun translationsKeepEveryPlaceholder() {
        val placeholder = Regex("\\{\\d+}")
        Portuguese.forEach { (english, portuguese) ->
            assertEquals(
                placeholder.findAll(english).map { it.value }.toSet(),
                placeholder.findAll(portuguese).map { it.value }.toSet(),
                "Placeholders differ for \"$english\"",
            )
        }
    }

    @Test
    fun tablesNeverDisagree() {
        val seen = mutableMapOf<String, String>()
        PortugueseTables.forEach { table ->
            table.forEach { (english, portuguese) ->
                val earlier = seen.put(english, portuguese)
                assertTrue(earlier == null || earlier == portuguese, "\"$english\" has two translations: \"$earlier\" and \"$portuguese\"")
            }
        }
    }
}
