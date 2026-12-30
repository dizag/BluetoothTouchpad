package io.github.dizag.magnifier.core.ocr

/** Reads a line cut out by [LineCutter] with one network and the characters it knows. */
class LineReader(private val network: Network, private val decoder: CtcDecoder) {
    fun read(strip: Picture): ReadLine = decoder.decode(network.run(RecognitionInput.of(strip)))
}
