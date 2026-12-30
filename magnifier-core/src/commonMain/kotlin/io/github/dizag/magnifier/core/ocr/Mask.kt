package io.github.dizag.magnifier.core.ocr

/** For each point of a picture made smaller, how surely it lies in a line of text: 0 to 1. */
class Mask(val width: Int, val height: Int, val values: FloatArray)
