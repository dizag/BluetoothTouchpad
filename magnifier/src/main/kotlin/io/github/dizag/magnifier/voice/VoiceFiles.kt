package io.github.dizag.magnifier.voice

import ai.onnxruntime.OrtSession
import android.content.res.AssetManager
import io.github.dizag.magnifier.core.voice.SentenceVoice
import io.github.dizag.magnifier.core.voice.voiceData
import io.github.dizag.magnifier.onnx.OnnxFile
import io.github.dizag.magnifier.onnx.closedOnFailure

/** The Bulgarian voice that tools/fetch-magnifier.sh puts in the assets. [rewrite] is as in [VoiceModel]. */
class VoiceFiles(private val assets: AssetManager, private val rewrite: (String) -> String = { it }) {
    /**
     * What is opened stays open as long as the process. The dictionaries come first: if they cannot be read, no network
     * is left open.
     */
    fun open(): SentenceVoice {
        val data = voiceData { name -> assets.open("$FOLDER/$name").bufferedReader().use { it.readLines() } }
        return network("stress").closedOnFailure { stress ->
            network("text").closedOnFailure { text ->
                network("decoder").closedOnFailure { VoiceModel(stress, text, it, data, rewrite) }
            }
        }
    }

    private fun network(name: String): OrtSession = OnnxFile(assets, "$FOLDER/$name.onnx").open(THREADS)

    private companion object {
        const val FOLDER = "voice"

        /** The networks work one after the other, so each may have all of them. */
        const val THREADS = 4
    }
}
