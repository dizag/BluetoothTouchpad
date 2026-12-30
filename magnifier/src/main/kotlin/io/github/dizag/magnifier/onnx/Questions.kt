package io.github.dizag.magnifier.onnx

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import java.nio.FloatBuffer
import java.nio.LongBuffer

/** Makes the tensors of one question to a network with several inputs, and gives their memory back when closed. */
internal class Questions : AutoCloseable {
    private val environment = OrtEnvironment.getEnvironment()
    private val made = mutableListOf<OnnxTensor>()

    fun of(values: LongArray, vararg shape: Int): OnnxTensor =
        kept(OnnxTensor.createTensor(environment, LongBuffer.wrap(values), longs(shape)))

    fun of(values: FloatArray, vararg shape: Int): OnnxTensor =
        kept(OnnxTensor.createTensor(environment, FloatBuffer.wrap(values), longs(shape)))

    /** A table: the library takes truth values only as an array of rows. */
    fun of(values: BooleanArray, rows: Int, columns: Int): OnnxTensor = kept(
        OnnxTensor.createTensor(environment, Array(rows) { values.copyOfRange(it * columns, (it + 1) * columns) }),
    )

    override fun close() = made.forEach { it.close() }

    private fun kept(tensor: OnnxTensor): OnnxTensor = tensor.also { made += it }
}
