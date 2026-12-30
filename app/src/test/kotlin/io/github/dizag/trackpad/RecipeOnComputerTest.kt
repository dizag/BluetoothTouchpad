package io.github.dizag.trackpad

import io.github.dizag.magnifier.core.text.PageCleaner
import io.github.dizag.magnifier.core.text.PageLine
import io.github.dizag.magnifier.core.text.WordFixer
import io.github.dizag.magnifier.core.voice.BreaksBetweenAmounts
import io.github.dizag.trackpad.core.profile.Language
import io.github.dizag.trackpad.core.typing.PageTyping
import io.github.dizag.trackpad.core.typing.TextTyping
import io.github.dizag.trackpad.core.typing.TypeResult
import kotlin.test.Test
import kotlin.test.assertEquals

/** From the lines of a printed recipe, as far from each other as in a list, to what is typed of them. */
class RecipeOnComputerTest {
    private val typed = StringBuilder()
    private val keys = object : TextTyping {
        override fun type(text: String, language: Language, onDone: (TypeResult) -> Unit) {
            typed.append(text)
            onDone(TypeResult(completed = true, skipped = ""))
        }
    }

    private fun typedOf(vararg lines: String): String {
        val page = lines.mapIndexed { index, text ->
            PageLine(text, confidence = 0.95f, left = 0f, top = index * 25f, right = 400f, bottom = index * 25f + 20f)
        }
        typed.clear()
        PageTyping(keys, connected = { true }, onTyped = {}, onState = {})
            .send(PageCleaner(WordFixer { false }, BreaksBetweenAmounts).clean(page).text)
        return typed.toString()
    }

    @Test
    fun twoAmountsOneUnderTheOtherAreTypedOnTwoLines() {
        assertEquals("Порции: 4\n250 г масло", typedOf("Порции: 4", "250 г масло"))
        assertEquals("Яйца 2\n1/2 ч.л. сол", typedOf("Яйца 2", "½ ч.л. сол"))
        assertEquals("Eggs 2\n1/2 tsp salt", typedOf("Eggs 2", "½ tsp salt"))
    }

    @Test
    fun anAmountAndItsUnitAreTypedOnOneLine() =
        assertEquals("Добавете 250 г брашно", typedOf("Добавете 250", "г брашно"))
}
