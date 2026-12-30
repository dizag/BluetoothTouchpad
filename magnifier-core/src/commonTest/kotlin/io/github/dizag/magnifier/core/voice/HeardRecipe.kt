package io.github.dizag.magnifier.core.voice

import kotlin.test.assertEquals

private val normalizer = BulgarianNormalizer(
    VoiceData(
        acronyms = emptyMap(),
        numberStress = emptyMap(),
        latinWords = emptyMap(),
        stressPieces = emptyList(),
        symbols = emptyList(),
    ),
)

/** What is heard of a recipe: each text goes through [KitchenAmounts] and then the other rules. */
internal fun assertSaid(vararg expected: Pair<String, String>) = expected.forEach { (written, said) ->
    assertEquals(said, normalizer.normalize(KitchenAmounts.inWords(written)), written)
}

/** [KitchenAmounts] leaves these texts to the other rules. */
internal fun assertUnchanged(vararg texts: String) = texts.forEach { assertEquals(it, KitchenAmounts.inWords(it)) }
