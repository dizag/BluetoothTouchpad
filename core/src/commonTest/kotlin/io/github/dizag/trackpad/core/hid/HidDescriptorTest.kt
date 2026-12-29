package io.github.dizag.trackpad.core.hid

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotSame
import kotlin.test.assertTrue

private const val X = 0x0001_0030
private const val Y = 0x0001_0031
private const val WHEEL = 0x0001_0038
private const val RESOLUTION_MULTIPLIER = 0x0001_0048
private const val AC_PAN = 0x000C_0238
private const val LOGICAL_COLLECTION = 0x02
private const val CONSTANT = 0x01
private const val RELATIVE = 0x04

class HidDescriptorTest {
    private val fine = parse(HidDescriptor.build(fineScroll = true))
    private val coarse = parse(HidDescriptor.build(fineScroll = false))

    private fun ParsedDescriptor.input(usage: Int) =
        fields.single { it.kind == FieldKind.INPUT && usage in it.usages }

    @Test
    fun descriptorSizesMatchReports() {
        for (p in listOf(fine, coarse)) {
            assertEquals(7 * 8, p.inputBits(HidDescriptor.MOUSE_ID))
            assertEquals(8 * 8, p.inputBits(HidDescriptor.KEYBOARD_ID))
            assertEquals(8, p.outputBits(HidDescriptor.KEYBOARD_ID))
        }
        assertEquals(8, fine.featureBits(HidDescriptor.MOUSE_ID))
        assertEquals(0, coarse.featureBits(HidDescriptor.MOUSE_ID))
    }

    @Test
    fun mouseFieldsAreLaidOutAsEncoded() {
        for (p in listOf(fine, coarse)) {
            val mouse = p.fields.filter { it.kind == FieldKind.INPUT && it.reportId == HidDescriptor.MOUSE_ID }

            assertEquals(listOf(3, 5, 32, 8, 8), mouse.map { it.bits })
            assertEquals((0x0009_0001..0x0009_0003).toList(), mouse[0].usages)
            assertEquals(listOf(X, Y), mouse[2].usages)
            assertEquals(listOf(WHEEL), mouse[3].usages)
            assertEquals(listOf(AC_PAN), mouse[4].usages)
        }
    }

    @Test
    fun axesAreRelativeAndRangedLikeTheClamps() {
        for (p in listOf(fine, coarse)) {
            assertEquals(-32767 to 32767, p.input(X).logical)
            assertEquals(-127 to 127, p.input(WHEEL).logical)
            assertEquals(-127 to 127, p.input(AC_PAN).logical)
            for (usage in listOf(X, WHEEL, AC_PAN)) {
                assertEquals(RELATIVE, p.input(usage).flags and RELATIVE)
                // The multiplier's physical range must not leak into the axes.
                assertEquals(0 to 0, p.input(usage).physical)
            }
        }
    }

    @Test
    fun eachScrollAxisSharesALogicalCollectionWithItsOwnMultiplier() {
        val collections = listOf(WHEEL, AC_PAN).map { axis ->
            val collection = fine.input(axis).collections.last()
            assertEquals(LOGICAL_COLLECTION, collection.type)

            val multiplier = fine.fields.single {
                it.kind == FieldKind.FEATURE && it.collections.last() === collection && it.flags and CONSTANT == 0
            }
            assertEquals(listOf(RESOLUTION_MULTIPLIER), multiplier.usages)
            assertEquals(2, multiplier.bits)
            assertEquals(0 to 1, multiplier.logical)
            assertEquals(1 to HidDescriptor.WHEEL_UNITS, multiplier.physical)
            collection
        }

        assertNotSame(collections[0], collections[1])
    }

    @Test
    fun coarseScrollHasNoMultiplier() {
        assertTrue(coarse.fields.none { RESOLUTION_MULTIPLIER in it.usages })
    }

    @Test
    fun keyboardFieldsFollowTheBootLayout() {
        val keyboard = fine.fields.filter { it.reportId == HidDescriptor.KEYBOARD_ID }
        val inputs = keyboard.filter { it.kind == FieldKind.INPUT }
        val outputs = keyboard.filter { it.kind == FieldKind.OUTPUT }

        assertEquals(listOf(8, 8, 48), inputs.map { it.bits })
        assertEquals((0x0007_00E0..0x0007_00E7).toList(), inputs[0].usages)
        assertTrue(Keys.UP_ARROW <= inputs[2].logical.second)
        assertEquals(listOf(5, 3), outputs.map { it.bits })
        assertEquals((0x0008_0001..0x0008_0005).toList(), outputs[0].usages)
    }

    @Test
    fun parserRejectsUnbalancedCollections() {
        val bytes = HidDescriptor.build(fineScroll = true)

        assertFailsWith<IllegalStateException> { parse(bytes.copyOf(bytes.size - 1)) }
        assertFailsWith<IllegalStateException> { parse(bytes + 0xC0.toByte()) }
    }
}
