package io.github.dizag.trackpad

import io.github.dizag.magnifier.core.text.PageCleaner
import io.github.dizag.magnifier.core.text.PageLine
import io.github.dizag.magnifier.core.text.WordFixer
import io.github.dizag.magnifier.core.voice.BreaksBetweenAmounts
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.layout.LayoutId
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.HostOs
import io.github.dizag.trackpad.core.profile.Language
import io.github.dizag.trackpad.core.profile.LanguageSwitch
import io.github.dizag.trackpad.core.typing.KeysOfProfile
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

    private val profile =
        ComputerProfile(HostId("01"), "PC", HostOs.WINDOWS, layout = LayoutId.BDS, switch = LanguageSwitch.Manual)

    /** The text on a computer with the BDS layout. A line that is null could not be read. */
    private fun typedOf(vararg lines: String?): String {
        val page = lines.mapIndexed { index, text ->
            val top = index * 25f
            PageLine(text.orEmpty(), confidence = 0.95f, left = 0f, top, right = 400f, bottom = top + 20f)
        }
        typed.clear()
        PageTyping(keys, KeysOfProfile { profile }, connected = { true }, onTyped = {}, onState = {})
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
    fun aLineThatCouldNotBeReadIsTypedAsDots() =
        assertEquals("Яйца 2 ... 250 г масло", typedOf("Яйца 2", null, "250 г масло"))

    @Test
    fun anAmountInBracketsStaysApart() =
        assertEquals("1, 200 г, масло", typedOf("1 (200 г) масло"))

    @Test
    fun anAmountAndItsUnitAreTypedOnOneLine() =
        assertEquals("Добавете 250 г брашно", typedOf("Добавете 250", "г брашно"))
}
