package io.github.dizag.magnifier.onnx

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import io.github.dizag.magnifier.core.ocr.Network
import io.github.dizag.magnifier.core.ocr.Tensor
import java.nio.FloatBuffer

/** Asks [session], which must have one input and one output. Closing this closes it. */
class OnnxNetwork(private val session: OrtSession) : Network, AutoCloseable {
    private val inputName = session.inputNames.single()
    private val outputName = session.outputNames.single()

    /** Keeps nothing between the questions, and the session itself takes several at once. */
    override fun run(input: Tensor): Tensor = tensorOf(input).use { question ->
        session.run(mapOf(inputName to question), setOf(outputName)).use { valuesOf(it.get(0) as OnnxTensor) }
    }

    override fun close() = session.close()

    private fun tensorOf(input: Tensor): OnnxTensor = OnnxTensor.createTensor(
        OrtEnvironment.getEnvironment(),
        FloatBuffer.wrap(input.values),
        LongArray(input.shape.size) { input.shape[it].toLong() },
    )

    /** A copy: the memory of [answer] is given back when it is closed. */
    private fun valuesOf(answer: OnnxTensor): Tensor {
        val numbers = answer.floatBuffer
        return Tensor(answer.info.shape.map { it.toInt() }, FloatArray(numbers.remaining()).also { numbers.get(it) })
    }
}
