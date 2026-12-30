package io.github.dizag.magnifier.onnx

/** For what is opened in several steps: closes this one if [next] fails, and leaves it open otherwise. */
internal inline fun <C : AutoCloseable, R> C.closedOnFailure(next: (C) -> R): R = try {
    next(this)
} catch (failure: Throwable) {
    try {
        close()
    } catch (second: Throwable) {
        failure.addSuppressed(second)
    }
    throw failure
}
