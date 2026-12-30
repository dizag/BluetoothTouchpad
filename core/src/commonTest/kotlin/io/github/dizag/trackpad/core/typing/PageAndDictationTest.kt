package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.output.FakeKeyOut
import io.github.dizag.trackpad.core.panel.TextChange
import io.github.dizag.trackpad.core.panel.TextOutside
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.HostOs
import io.github.dizag.trackpad.core.profile.Language
import io.github.dizag.trackpad.core.profile.LanguageSwitch
import io.github.dizag.trackpad.core.text.TextComposer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A page and the dictation type at the same caret, with the parts that the application puts together. */
class PageAndDictationTest {
    private val profile = ComputerProfile(HostId("01"), "PC", HostOs.MAC, switch = LanguageSwitch.Manual)
    private val out = FakeKeyOut()
    private val typist = Typist(out, { profile }, { _, _ -> }, { false }, { KeyStroke(Keys.ENTER, Mods.SHIFT) })
    private val composer = TextComposer { true }
    private val outside = TextOutside(typist, composer)
    private val page = PageTyping(
        typist,
        KeysOfProfile { profile },
        connected = { true },
        onTyped = { outside.changed(TextChange.TYPED) },
        onState = {},
    )

    private fun dictate(words: String): String =
        composer.compose(words, SpokenLanguage.BULGARIAN).also { typist.type(it, Language.BULGARIAN) {} }

    @Test
    fun theUndoOfTheDictationTakesNothingOfThePageBack() {
        dictate("рецепта")
        page.send("200 г брашно")
        val typed = out.batches.size

        assertFalse(typist.undo())
        assertEquals(typed, out.batches.size)
    }

    @Test
    fun theNextDictationGoesOnAfterThePage() {
        dictate("рецепта точка")
        page.send("200 г брашно")
        assertEquals(" и мед", dictate("и мед"))
        assertTrue(typist.undo())
    }
}
