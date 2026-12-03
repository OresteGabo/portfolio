package dev.orestegabo.portfolio.investments

import kotlin.test.Test
import kotlin.test.assertEquals

/** Preserve lookup values and encounter order: equally specific templates use catalogue order. */
class FrenchStringsContractTest {
    @Test
    fun completeOrderedCatalogueKeepsItsEstablishedValuesAndTemplatePriority() {
        val orderedPairs = frenchStrings.entries.map { (source, translation) -> listOf(source, translation) }
        val fingerprint = importPdfDigest(JsonList(orderedPairs).toString().encodeToByteArray())
        assertEquals(2112, orderedPairs.size)
        // Freeze before removing overwritten declarations; update only for reviewed translation changes.
        assertEquals("6676c7006bf2150ad543d406b13d91985dfe5bd61daf44e445f34cf6aa28656c", fingerprint)
    }

    @Test
    fun formerlyRepeatedKeysRetainTheirLastValuesAndFirstEncounterPositions() {
        val keys = frenchStrings.keys.toList()
        val expected =
            listOf(
                Triple("Unrealized gain / loss", "Gain / perte latent(e)", 288),
                Triple("Subscriptions closed", "Souscriptions closes", 514),
                Triple("Tenor (years)", "Durée (années)", 538),
                Triple("Updated", "À jour", 577),
                Triple("Unlock with {0}", "Déverrouiller avec {0}", 775),
            )
        for ((key, translation, position) in expected) {
            assertEquals(translation, frenchStrings[key], key)
            assertEquals(position, keys.indexOf(key), key)
        }
        assertEquals("Déverrouiller avec fingerprint", localized("Unlock with fingerprint", "fr"))
    }
}
