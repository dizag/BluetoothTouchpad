package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.output.KeyStep
import io.github.dizag.trackpad.core.profile.Language
import io.github.dizag.trackpad.core.profile.Language.BULGARIAN
import io.github.dizag.trackpad.core.profile.Language.OTHER
import io.github.dizag.trackpad.core.profile.LanguageSwitch
import kotlin.test.Test
import kotlin.test.assertEquals

class LanguageRouteTest {
    private val next = KeyStroke(1)
    private val toBg = KeyStroke(2)
    private val back = KeyStroke(3)
    private val pause = KeyStep.Pause(120)

    private fun tap(s: KeyStroke) = KeyStep.Tap(s)

    private fun route(before: List<KeyStep>, after: List<KeyStep>, leaves: Language?) =
        LanguageRoute(before, after, leaves)

    @Test
    fun manualDoesNothingAndKnowsNothing() {
        for (target in Language.entries) for (current in Language.entries) for (usual in Language.entries) {
            assertEquals(route(emptyList(), emptyList(), null), LanguageSwitch.Manual.route(target, current, usual))
        }
    }

    @Test
    fun toggle() {
        val toggle = LanguageSwitch.Toggle(next)
        val switch = listOf(tap(next), pause)
        assertEquals(route(switch, listOf(tap(next)), OTHER), toggle.route(BULGARIAN, OTHER, OTHER))
        assertEquals(route(emptyList(), listOf(tap(next)), OTHER), toggle.route(BULGARIAN, BULGARIAN, OTHER))
        assertEquals(route(switch, emptyList(), BULGARIAN), toggle.route(BULGARIAN, OTHER, BULGARIAN))
        assertEquals(route(emptyList(), emptyList(), BULGARIAN), toggle.route(BULGARIAN, BULGARIAN, BULGARIAN))
    }

    @Test
    fun directWithAUsualOtherLanguageSwitchesWhateverTheGuess() {
        val direct = LanguageSwitch.Direct(toBg, back)
        val expected = route(listOf(tap(toBg), pause), listOf(tap(back)), OTHER)
        assertEquals(expected, direct.route(BULGARIAN, OTHER, OTHER))
        assertEquals(expected, direct.route(BULGARIAN, BULGARIAN, OTHER))
    }

    @Test
    fun directInAUsualBulgarianSwitchesWhateverTheGuessAndNeverBack() {
        val direct = LanguageSwitch.Direct(toBg, back)
        val expected = route(listOf(tap(toBg), pause), emptyList(), BULGARIAN)
        assertEquals(expected, direct.route(BULGARIAN, OTHER, BULGARIAN))
        assertEquals(expected, direct.route(BULGARIAN, BULGARIAN, BULGARIAN))
    }

    @Test
    fun directWithoutBackStaysInBulgarian() {
        assertEquals(
            route(listOf(tap(toBg), pause), emptyList(), BULGARIAN),
            LanguageSwitch.Direct(toBg, null).route(BULGARIAN, OTHER, OTHER),
        )
    }

    @Test
    fun toggleToTheOtherLanguage() {
        val toggle = LanguageSwitch.Toggle(next)
        val switch = listOf(tap(next), pause)
        assertEquals(route(emptyList(), emptyList(), OTHER), toggle.route(OTHER, OTHER, OTHER))
        assertEquals(route(switch, emptyList(), OTHER), toggle.route(OTHER, BULGARIAN, OTHER))
        assertEquals(route(switch, listOf(tap(next)), BULGARIAN), toggle.route(OTHER, BULGARIAN, BULGARIAN))
    }

    @Test
    fun directToTheOtherLanguageUsesItsOwnCombination() {
        val direct = LanguageSwitch.Direct(toBg, back)
        val expected = route(listOf(tap(back), pause), listOf(tap(toBg)), BULGARIAN)
        assertEquals(expected, direct.route(OTHER, BULGARIAN, BULGARIAN))
        assertEquals(expected, direct.route(OTHER, OTHER, BULGARIAN))
        assertEquals(route(listOf(tap(back), pause), emptyList(), OTHER), direct.route(OTHER, OTHER, OTHER))
    }

    @Test
    fun directWithoutBackHasNoWayToTheOtherLanguage() {
        val direct = LanguageSwitch.Direct(toBg, null)
        assertEquals(route(emptyList(), emptyList(), null), direct.route(OTHER, BULGARIAN, BULGARIAN))
    }
}
