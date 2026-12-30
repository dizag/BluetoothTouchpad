package io.github.dizag.magnifier.ocr

import android.content.res.AssetManager
import io.github.dizag.magnifier.core.ocr.CtcDecoder
import io.github.dizag.magnifier.core.ocr.LineReader
import io.github.dizag.magnifier.core.ocr.PageRecogniser
import io.github.dizag.magnifier.core.ocr.Parallel
import io.github.dizag.magnifier.onnx.OnnxFile
import io.github.dizag.magnifier.onnx.OnnxNetwork
import io.github.dizag.magnifier.onnx.closedOnFailure

/** The PP-OCRv5 networks that tools/fetch-magnifier.sh puts in the assets. */
class PaddleModels(private val assets: AssetManager, private val parallel: Parallel) {
    /** What is opened stays open as long as the process. The Latin letters are opened on the first need, once. */
    fun open(): PageRecogniser = network("detection", DETECTION_THREADS).closedOnFailure { detection ->
        val latin by lazy { reader("latin") }
        PageRecogniser(detection, reader("eslav"), { latin }, parallel)
    }

    /** The characters come first: if they cannot be read, no network is left open. */
    private fun reader(letters: String): LineReader {
        val decoder = CtcDecoder(assets.open("$FOLDER/$letters.txt").bufferedReader().use { it.readLines() })
        return LineReader(network(letters, READING_THREADS), decoder)
    }

    private fun network(name: String, threads: Int): OnnxNetwork =
        OnnxFile(assets, "$FOLDER/$name.onnx").open(threads).closedOnFailure { OnnxNetwork(it) }

    private companion object {
        const val FOLDER = "ocr"

        /** The page is one question, so the threads share it. */
        const val DETECTION_THREADS = 4

        /** The lines are many small questions, asked at once by [parallel]. */
        const val READING_THREADS = 1
    }
}
