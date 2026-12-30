package io.github.dizag.magnifier.onnx

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtSession

internal fun OrtSession.Result.tensor(name: String): OnnxTensor = get(name).orElseThrow() as OnnxTensor

/** A copy: the memory of the answer is given back when it is closed. */
internal fun OrtSession.Result.floats(name: String): FloatArray = tensor(name).copiedValues()

internal fun OnnxTensor.copiedValues(): FloatArray {
    val numbers = floatBuffer
    return FloatArray(numbers.remaining()).also { numbers.get(it) }
}

internal fun longs(shape: IntArray): LongArray = LongArray(shape.size) { shape[it].toLong() }
