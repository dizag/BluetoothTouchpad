package io.github.dizag.magnifier.core.ocr

/** A trained network with one input and one output. It may be asked from several threads at once. */
fun interface Network {
    fun run(input: Tensor): Tensor
}
