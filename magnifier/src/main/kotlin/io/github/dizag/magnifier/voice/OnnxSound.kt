package io.github.dizag.magnifier.voice

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtSession
import io.github.dizag.magnifier.core.voice.SoundNetwork
import io.github.dizag.magnifier.onnx.Questions
import io.github.dizag.magnifier.onnx.floats
import io.github.dizag.magnifier.onnx.tensor

/** [text] gives each sound its length and character, [decoder] makes the wave of them. */
internal class OnnxSound(private val text: OrtSession, private val decoder: OrtSession) : SoundNetwork {
    override fun wave(ids: LongArray, align: (durations: FloatArray) -> FloatArray): FloatArray =
        Questions().use { ask ->
            val voice = ask.of(longArrayOf(WOMAN), 1)
            text.run(mapOf("tokens" to ask.of(ids, 1, ids.size), "voice" to voice)).use { sounds ->
                val table = align(sounds.floats("dur"))
                val columns = table.size / ids.size
                val inputs = mapOf(
                    "h" to sounds.tensor("h"),
                    "t_en" to sounds.tensor("t_en"),
                    "aln" to ask.of(table, 1, ids.size, columns),
                    "voice" to voice,
                )
                decoder.run(inputs + masks(columns, ask), setOf("wav")).use { it.floats("wav") }
            }
        }

    /** Some decoders take several waves at once and are told where each of them ends. Here there is only one. */
    private fun masks(columns: Int, ask: Questions): Map<String, OnnxTensor> {
        val length = 2 * columns
        return MASKS.filter { it in decoder.inputNames }.associateWith { ask.of(FloatArray(length) { 1f }, 1, length) }
    }

    private companion object {
        /** The first of the voices of the model. */
        const val WOMAN = 0L
        val MASKS = listOf("fmask", "nmask")
    }
}
