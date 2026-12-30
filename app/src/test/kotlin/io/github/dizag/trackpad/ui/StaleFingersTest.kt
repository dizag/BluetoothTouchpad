package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.core.gesture.Finger
import io.github.dizag.trackpad.core.gesture.TouchFrame
import io.github.dizag.trackpad.ports.TouchInput
import kotlin.test.Test
import kotlin.test.assertEquals

class StaleFingersTest {
    private val got = mutableListOf<String>()
    private val stale = StaleFingers(object : TouchInput {
        override fun onFrame(f: TouchFrame) {
            got.add(f.fingers.joinToString(",") { "${it.id}" })
        }

        override fun onCancel() {
            got.add("cancel")
        }
    })

    private fun frame(vararg ids: Int) = stale.onFrame(TouchFrame(0, ids.map { Finger(it, 0f, 0f) }))

    @Test
    fun touchesPassAsTheyAre() {
        frame()
        frame(0)
        frame(0, 1)
        frame()
        stale.onCancel()
        assertEquals(listOf("", "0", "0,1", "", "cancel"), got)
    }

    @Test
    fun aFingerThatWasDownSaysNothingMore() {
        frame(0)
        stale.drop()
        got.clear()
        frame(0)
        frame(0)
        frame()
        assertEquals(emptyList<String>(), got)
    }

    @Test
    fun itsCancelSaysNothingEither() {
        frame(0)
        stale.drop()
        got.clear()
        stale.onCancel()
        assertEquals(emptyList<String>(), got)
        // The next touch is an ordinary one.
        frame(0)
        assertEquals(listOf("0"), got)
    }

    @Test
    fun aNewFingerWorksBesideTheOldOneAsATouchOfItsOwn() {
        frame(0)
        stale.drop()
        got.clear()
        frame(0, 1)
        frame(0, 1)
        frame(0)
        // An empty frame first: the receiver ends the touch it was told to forget.
        assertEquals(listOf("", "1", "1", ""), got)
    }

    @Test
    fun theIdOfALiftedFingerIsUsableAgain() {
        frame(0)
        stale.drop()
        frame()
        got.clear()
        frame()
        frame(0)
        assertEquals(listOf("", "0"), got)
    }

    @Test
    fun droppingWithNoFingerDownChangesNothing() {
        frame(0)
        frame()
        stale.drop()
        got.clear()
        stale.onCancel()
        frame()
        frame(0)
        assertEquals(listOf("cancel", "", "0"), got)
    }
}
