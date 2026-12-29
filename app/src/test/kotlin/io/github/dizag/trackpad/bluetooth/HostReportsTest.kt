package io.github.dizag.trackpad.bluetooth

import io.github.dizag.trackpad.core.hid.HidReport
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HostReportsTest {
    private val listener = RecordingListener()
    private val reports = HostReports(listener)

    private fun set(type: ReportType, id: Int, vararg data: Int) =
        reports.set(type, id, ByteArray(data.size) { data[it].toByte() })

    private fun get(type: ReportType, id: Int) = reports.get(type, id)

    @Test
    fun `feature report 1 switches fine scroll`() {
        assertTrue(set(ReportType.FEATURE, 1, 0x05))
        assertTrue(set(ReportType.FEATURE, 1, 0x00))

        assertEquals(listOf("fineScroll true", "fineScroll false"), listener.events)
    }

    @Test
    fun `caps lock is bit 1 of output report 2`() {
        assertTrue(set(ReportType.OUTPUT, 2, 0x02))
        assertTrue(set(ReportType.OUTPUT, 2, 0x05))

        assertEquals(listOf("capsLock true", "capsLock false"), listener.events)
    }

    @Test
    fun `other reports are refused`() {
        assertFalse(set(ReportType.FEATURE, 2, 1))
        assertFalse(set(ReportType.OUTPUT, 1, 2))
        assertFalse(set(ReportType.INPUT, 1, 1))
        assertFalse(set(ReportType.FEATURE, 1))
        assertNull(get(ReportType.FEATURE, 2))
        assertNull(get(ReportType.INPUT, 3))
        assertEquals(emptyList(), listener.events)
    }

    @Test
    fun `every report is readable with its own length before anything happened`() {
        assertContentEquals(ByteArray(7), get(ReportType.INPUT, 1))
        assertContentEquals(ByteArray(8), get(ReportType.INPUT, 2))
        assertContentEquals(ByteArray(1), get(ReportType.FEATURE, 1))
        assertContentEquals(ByteArray(1), get(ReportType.OUTPUT, 2))
    }

    @Test
    fun `reading returns the last state`() {
        set(ReportType.FEATURE, 1, 0x05)
        set(ReportType.OUTPUT, 2, 0x02)
        reports.sent(HidReport.Keyboard(2, 4).encode())

        assertContentEquals(byteArrayOf(0x05), get(ReportType.FEATURE, 1))
        assertContentEquals(byteArrayOf(0x02), get(ReportType.OUTPUT, 2))
        assertContentEquals(byteArrayOf(2, 0, 4, 0, 0, 0, 0, 0), get(ReportType.INPUT, 2))
    }

    @Test
    fun `reading the mouse keeps the buttons and repeats no movement`() {
        reports.sent(HidReport.Mouse(1, 50, -50, 3, 4).encode())

        assertContentEquals(byteArrayOf(1, 0, 0, 0, 0, 0, 0), get(ReportType.INPUT, 1))
    }

    @Test
    fun `reset forgets the computer and says what it switched off`() {
        set(ReportType.FEATURE, 1, 0x05)
        reports.sent(HidReport.Mouse(1, 0, 0, 0, 0).encode())
        listener.events.clear()

        reports.reset()
        reports.reset()

        assertEquals(listOf("fineScroll false"), listener.events)
        assertContentEquals(ByteArray(7), get(ReportType.INPUT, 1))
        assertContentEquals(ByteArray(1), get(ReportType.FEATURE, 1))
    }
}
