package io.github.dizag.magnifier.camera

import java.nio.ByteBuffer
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class GreyFrameTest {
    /** Rows of four pixels and two bytes of padding, which the last row lacks. */
    private val plane = ByteBuffer.wrap(byteArrayOf(1, 2, 3, 4, 0, 0, 5, 6, 7, 8, 0, 0, 9, 10, 11, 12))

    @Test
    fun theRowsAreTakenWithoutTheirPadding() {
        val frame = greyFrame(plane, rowStride = 6, left = 0, top = 0, width = 4, height = 3)
        assertEquals(4 to 3, frame.width to frame.height)
        assertContentEquals(ByteArray(12) { (it + 1).toByte() }, frame.brightness)
    }

    @Test
    fun onlyThePartThatIsSeenIsTaken() {
        val frame = greyFrame(plane, rowStride = 6, left = 1, top = 1, width = 2, height = 2)
        assertContentEquals(byteArrayOf(6, 7, 10, 11), frame.brightness)
    }

    @Test
    fun thePlaneIsLeftAsItWas() {
        greyFrame(plane, rowStride = 6, left = 1, top = 1, width = 2, height = 2)
        assertEquals(0, plane.position())
    }
}
