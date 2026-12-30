package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.layout.LayoutId
import io.github.dizag.trackpad.core.layout.Layouts
import io.github.dizag.trackpad.core.output.KeyStep
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.HostOs
import io.github.dizag.trackpad.core.profile.Language
import io.github.dizag.trackpad.core.profile.LanguageSwitch
import kotlin.test.Test
import kotlin.test.assertEquals

class TypingPlannerTest {
    private val enter = KeyStroke(Keys.ENTER)
    private val planner = TypingPlanner({ false }, { enter })
    private val profile = ComputerProfile(HostId("01"), "PC", HostOs.WINDOWS, layout = LayoutId.BDS)

    private fun taps(text: String) =
        Layouts.get(LayoutId.BDS).encode(text, false).strokes.map { KeyStep.Tap(it) }

    @Test
    fun linesAndSkippedKeepTheirOrder() {
        val plan = planner.plan("а€\n£б", Language.BULGARIAN, profile)
        assertEquals(taps("а") + KeyStep.Tap(enter) + taps("б"), plan.steps)
        assertEquals("€£", plan.skipped)
        assertEquals(3, plan.typed)
    }

    @Test
    fun erasingGoesBeforeEverythingAndIsNotCountedAsTyped() {
        val toggled = profile.copy(switch = LanguageSwitch.Toggle(KeyStroke(1)))
        val plan = planner.plan("а", Language.BULGARIAN, toggled, erase = 2)
        assertEquals(
            planner.erase(2) + KeyStep.Tap(KeyStroke(1)) + KeyStep.Pause(120) + taps("а") +
                KeyStep.Tap(KeyStroke(1)),
            plan.steps,
        )
        assertEquals(1, plan.typed)
        assertEquals(Language.OTHER, plan.languageAfter(plan.steps.size))
    }

    @Test
    fun anAccentOnAMacIsTwoStrokesAndOneCharacter() {
        val mac = profile.copy(os = HostOs.MAC, current = Language.OTHER, usual = Language.OTHER)
        val plan = planner.plan("é", Language.OTHER, mac)
        assertEquals(
            listOf(KeyStep.Tap(KeyStroke(Keys.E, Mods.ALT)), KeyStep.Tap(KeyStroke(Keys.E))),
            plan.steps,
        )
        assertEquals(1, plan.typed)
    }

    @Test
    fun elsewhereTheLetterIsPlain() {
        val plan = planner.plan("é", Language.OTHER, profile)
        assertEquals(listOf(KeyStep.Tap(KeyStroke(Keys.E))), plan.steps)
    }
}
