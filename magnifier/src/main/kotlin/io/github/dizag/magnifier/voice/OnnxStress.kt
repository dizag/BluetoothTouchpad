package io.github.dizag.magnifier.voice

import ai.onnxruntime.OrtSession
import io.github.dizag.magnifier.core.voice.StressBatch
import io.github.dizag.magnifier.core.voice.StressNetwork
import io.github.dizag.magnifier.onnx.Questions
import io.github.dizag.magnifier.onnx.floats

internal class OnnxStress(private val session: OrtSession) : StressNetwork {
    override fun scores(batch: StressBatch): FloatArray = Questions().use { ask ->
        val words = batch.wordCount
        val inputs = mapOf(
            "ids" to ask.of(batch.ids, 1, batch.ids.size),
            "att" to ask.of(batch.att, 1, batch.ids.size),
            "tok_word" to ask.of(batch.tokWord, 1, batch.ids.size),
            "chars" to ask.of(batch.chars, words, batch.letterCount),
            "vpos" to ask.of(batch.vpos, words, batch.vowelCount),
            "vmask" to ask.of(batch.vmask, words, batch.vowelCount),
            "cap" to ask.of(batch.cap, words),
        )
        session.run(inputs, setOf("logits")).use { it.floats("logits") }
    }
}
