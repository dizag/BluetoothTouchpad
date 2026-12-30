package io.github.dizag.magnifier.onnx

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class ClosedOnFailureTest {
    private class Resource(private val onClose: () -> Unit = {}) : AutoCloseable {
        var closes = 0

        override fun close() {
            closes++
            onClose()
        }
    }

    @Test
    fun staysOpenWhenAllGoesWell() {
        val resource = Resource()

        assertEquals("made", resource.closedOnFailure { "made" })

        assertEquals(0, resource.closes)
    }

    @Test
    fun isClosedWhenTheNextStepFails() {
        val resource = Resource()
        val failure = UnsatisfiedLinkError()

        assertSame(failure, assertFailsWith<UnsatisfiedLinkError> { resource.closedOnFailure { throw failure } })

        assertEquals(1, resource.closes)
    }

    @Test
    fun failureToCloseDoesNotHideTheFirstOne() {
        val second = IllegalStateException()
        val resource = Resource { throw second }

        val failure = assertFailsWith<UnsatisfiedLinkError> {
            resource.closedOnFailure { throw UnsatisfiedLinkError() }
        }

        assertEquals(listOf<Throwable>(second), failure.suppressed.toList())
    }
}
