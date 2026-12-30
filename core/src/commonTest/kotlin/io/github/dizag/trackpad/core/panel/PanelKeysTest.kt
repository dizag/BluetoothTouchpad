package io.github.dizag.trackpad.core.panel

import io.github.dizag.trackpad.core.FakeScheduler
import io.github.dizag.trackpad.core.hid.FakeLink
import io.github.dizag.trackpad.core.hid.HidReport.Keyboard
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.layout.Layout
import io.github.dizag.trackpad.core.layout.LayoutId
import io.github.dizag.trackpad.core.layout.Layouts
import io.github.dizag.trackpad.core.output.KeyStep
import io.github.dizag.trackpad.core.output.Output
import io.github.dizag.trackpad.core.panel.TextChange.CARET_MOVED
import io.github.dizag.trackpad.core.panel.TextChange.TYPED
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.HostOs
import io.github.dizag.trackpad.core.profile.Language.BULGARIAN
import io.github.dizag.trackpad.core.profile.Language.OTHER
import kotlin.test.Test
import kotlin.test.assertEquals

class PanelKeysTest {
    private val link = FakeLink()
    private val sched = FakeScheduler()
    private val output = Output(link, sched)
    private var profile = ComputerProfile(HostId("01"), "PC", HostOs.MAC, layout = LayoutId.BDS)
    private val heard = mutableListOf<TextChange>()
    private var keys = keys(Layouts::get)

    private fun keys(layouts: (LayoutId) -> Layout) =
        PanelKeys(output, { profile }, heard::add, layouts)

    private fun run() = sched.advanceBy(100)

    private fun sent() = link.sent.map { it as Keyboard }

    private fun usageOf(k: PanelKey): Int {
        link.sent.clear()
        keys.press(k)
        run()
        val report = sent().single()
        keys.release(k)
        run()
        assertEquals(Keyboard(0, 0), sent().last())
        assertEquals(0, report.mods)
        return report.usages.single()
    }

    @Test
    fun letGoReleasesWhatIsUnderAFingerAndTheLiftThenDoesNothing() {
        keys.press(PanelKey.LEFT)
        keys.press(PanelKey.N1)
        run()
        link.sent.clear()
        keys.letGo()
        run()
        assertEquals(listOf(Keyboard(0, Keys.D1), Keyboard(0, 0)), sent())
        keys.release(PanelKey.LEFT)
        keys.release(PanelKey.N1)
        run()
        assertEquals(2, link.sent.size)
    }

    @Test
    fun arrowsAndEditingKeys() {
        assertEquals(
            listOf(0x52, 0x51, 0x50, 0x4F, 0x28, 0x2A),
            listOf(PanelKey.UP, PanelKey.DOWN, PanelKey.LEFT, PanelKey.RIGHT, PanelKey.ENTER, PanelKey.BACKSPACE)
                .map(::usageOf),
        )
    }

    @Test
    fun digitsUseTopRow() {
        assertEquals(0x27, usageOf(PanelKey.N0))
        assertEquals(0x1E, usageOf(PanelKey.N1))
        assertEquals(0x26, usageOf(PanelKey.N9))
        val digits = PanelKey.entries.filter { it >= PanelKey.N1 && it <= PanelKey.N9 }
        assertEquals((0x1E..0x26).toList(), digits.map(::usageOf))
    }

    @Test
    fun signsUseTheKeypad() {
        assertEquals(
            listOf(0x54, 0x55, 0x56, 0x57),
            listOf(PanelKey.DIVIDE, PanelKey.TIMES, PanelKey.MINUS, PanelKey.PLUS).map(::usageOf),
        )
    }

    @Test
    fun pointFollowsBdsOnlyInBulgarian() {
        profile = profile.copy(current = BULGARIAN)
        assertEquals(0x2E, usageOf(PanelKey.POINT))
        assertEquals(Keys.Q, usageOf(PanelKey.COMMA))
        profile = profile.copy(current = OTHER)
        assertEquals(0x37, usageOf(PanelKey.POINT))
        assertEquals(0x36, usageOf(PanelKey.COMMA))
    }

    @Test
    fun aLayoutWithoutTheMarkFallsBack() {
        keys = keys { Layout(it, emptyMap()) }
        profile = profile.copy(current = BULGARIAN)
        assertEquals(0x37, usageOf(PanelKey.POINT))
        assertEquals(0x36, usageOf(PanelKey.COMMA))
    }

    @Test
    fun theShiftOfAMarkDoesNotGetIntoTheDigitAfterIt() {
        shiftedComma()
        keys.press(PanelKey.COMMA)
        keys.press(PanelKey.N1)
        keys.release(PanelKey.COMMA)
        run()
        assertEquals(listOf(Keyboard(Mods.SHIFT, Keys.Q), Keyboard(0, 0), Keyboard(0, Keys.D1)), sent())
    }

    private fun shiftedComma() {
        keys = keys { Layout(it, mapOf(',' to KeyStroke(Keys.Q, Mods.SHIFT))) }
        profile = profile.copy(current = BULGARIAN)
    }

    @Test
    fun aShiftedStrokeTakesItsShiftWithIt() {
        shiftedComma()
        keys.press(PanelKey.COMMA)
        run()
        keys.release(PanelKey.COMMA)
        run()
        assertEquals(listOf(Keyboard(Mods.SHIFT, Keys.Q), Keyboard(0, 0)), sent())
    }

    @Test
    fun aShiftedStrokeLeavesTheUsersShiftDown() {
        shiftedComma()
        output.mod(Mods.SHIFT, true)
        keys.press(PanelKey.COMMA)
        run()
        keys.release(PanelKey.COMMA)
        run()
        assertEquals(Keyboard(Mods.SHIFT, 0), sent().last())
    }

    @Test
    fun aShiftTakenWhileTheKeyIsDownStaysAfterIt() {
        shiftedComma()
        keys.press(PanelKey.COMMA)
        run()
        output.mod(Mods.SHIFT, true)
        keys.release(PanelKey.COMMA)
        run()
        assertEquals(Keyboard(Mods.SHIFT, 0), sent().last())
    }

    @Test
    fun releaseLetsGoOfWhatWasSentEvenIfTheLanguageChanged() {
        profile = profile.copy(current = BULGARIAN)
        keys.press(PanelKey.POINT)
        run()
        profile = profile.copy(current = OTHER)
        keys.release(PanelKey.POINT)
        run()
        assertEquals(listOf(Keyboard(0, 0x2E), Keyboard(0, 0)), sent())
    }

    @Test
    fun aSecondPressAndAStrayReleaseDoNothing() {
        keys.release(PanelKey.UP)
        keys.press(PanelKey.UP)
        keys.press(PanelKey.UP)
        run()
        keys.release(PanelKey.UP)
        keys.release(PanelKey.UP)
        run()
        assertEquals(listOf(Keyboard(0, Keys.UP_ARROW), Keyboard(0, 0)), sent())
        assertEquals(listOf(CARET_MOVED), heard)
    }

    @Test
    fun clearForgetsWithoutSending() {
        keys.press(PanelKey.UP)
        run()
        keys.clear()
        keys.release(PanelKey.UP)
        run()
        assertEquals(listOf(Keyboard(0, Keys.UP_ARROW)), sent())
        // The caller lets the output's keys go, as clear() expects.
        output.letGo()
        keys.press(PanelKey.UP)
        assertEquals(listOf(CARET_MOVED, CARET_MOVED), heard)
    }

    @Test
    fun arrowsAndEnterMoveTheCaretTheRestType() {
        val caret = setOf(PanelKey.UP, PanelKey.DOWN, PanelKey.LEFT, PanelKey.RIGHT, PanelKey.ENTER)
        PanelKey.entries.forEach {
            heard.clear()
            keys.press(it)
            keys.release(it)
            assertEquals(listOf(if (it in caret) CARET_MOVED else TYPED), heard, it.name)
        }
    }

    @Test
    fun aKeyTouchedWhileATextIsTypedIsNotAKeyOfThePanel() {
        output.submit(listOf(KeyStep.Tap(KeyStroke(Keys.A))))
        keys.press(PanelKey.LEFT)
        keys.press(PanelKey.N1)
        run()
        assertEquals(emptyList(), heard)
        // The typing is over: the same key is pressed anew, without a release in between.
        link.sent.clear()
        keys.press(PanelKey.LEFT)
        run()
        assertEquals(Keyboard(0, Keys.LEFT_ARROW), sent().single())
        assertEquals(listOf(CARET_MOVED), heard)
    }
}
