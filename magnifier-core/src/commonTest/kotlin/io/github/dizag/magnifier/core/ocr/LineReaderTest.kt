package io.github.dizag.magnifier.core.ocr

import kotlin.test.Test
import kotlin.test.assertEquals

class LineReaderTest {
    @Test
    fun theNetworkSeesThePreparedStripAndItsScoresBecomeText() {
        var seen: Tensor? = null
        val network = Network { input ->
            seen = input
            Tensor(listOf(1, 1, 3), floatArrayOf(0f, 0.75f, 0f))
        }
        val read = LineReader(network, CtcDecoder(listOf("щ"))).read(pictureOf(400, 48) { _, _ -> WHITE })
        assertEquals(ReadLine("щ", 0.75f), read)
        assertEquals(listOf(1, 3, 48, 400), seen?.shape)
    }
}
