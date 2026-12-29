package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.layout.Layouts
import io.github.dizag.trackpad.core.output.KeyOut
import io.github.dizag.trackpad.core.output.KeyStep
import kotlin.test.Test
import kotlin.test.assertEquals

class LayoutProbeTest {
    private val batches = mutableListOf<List<KeyStep>>()
    private var caps = false
    private var switch: LanguageSwitch = LanguageSwitch.Toggle(KeyStroke(Keys.SPACE, Mods.GUI))
    private val out = object : KeyOut {
        override fun submit(
            batch: List<KeyStep>,
            onSent: (steps: Int) -> Unit,
            onDone: (completed: Boolean) -> Unit,
        ) {
            batches += batch
            onDone(true)
        }
    }
    private val probe = LayoutProbe(out, { caps }, { switch })

    private fun expected(number: Char, id: LayoutId, capsLock: Boolean = false) =
        Layouts.get(id).encode("$number ${Layouts.PROBE}", capsLock).strokes.map { KeyStep.Tap(it) } +
            KeyStep.Tap(KeyStroke(Keys.ENTER, Mods.SHIFT))

    @Test
    fun probeTypesAllVariantsWithoutSwitching() {
        LayoutProbe.VARIANTS.forEach { probe.type(it) }
        assertEquals(
            listOf(
                expected('1', LayoutId.PHONETIC_TRADITIONAL),
                expected('2', LayoutId.PHONETIC_NEW),
                expected('3', LayoutId.BDS),
            ),
            batches.toList(),
        )
    }

    @Test
    fun capsLockIsTakenIntoAccount() {
        caps = true
        probe.type(LayoutId.BDS)
        assertEquals(listOf(expected('3', LayoutId.BDS, capsLock = true)), batches.toList())
    }

    @Test
    fun aComputerThatSwitchesWithCapsLockDoesNotUseItForCapitals() {
        caps = true
        switch = LanguageSwitch.Toggle(KeyStroke(Keys.CAPS_LOCK))
        probe.type(LayoutId.BDS)
        assertEquals(listOf(expected('3', LayoutId.BDS)), batches.toList())
    }

    @Test
    fun whoAskedHearsWhenTheVariantIsOver() {
        val heard = mutableListOf<Boolean>()
        probe.type(LayoutId.BDS) { heard += it }
        assertEquals(listOf(true), heard)
    }
}
