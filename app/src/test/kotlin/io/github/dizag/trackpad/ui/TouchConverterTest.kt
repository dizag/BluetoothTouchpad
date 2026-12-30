package io.github.dizag.trackpad.ui

import android.view.MotionEvent
import io.github.dizag.trackpad.core.gesture.Finger
import io.github.dizag.trackpad.core.gesture.TouchFrame
import io.github.dizag.trackpad.ports.TouchInput
import kotlin.test.Test
import kotlin.test.assertEquals

class TouchConverterTest {
    /** An event of pointers given in px; [history] holds earlier samples of the same pointers. */
    private class Event(
        override val action: Int,
        override val timeMs: Long,
        private vararg val pointers: Triple<Int, Float, Float>,
        override val actionIndex: Int = 0,
        private val history: List<Pair<Long, List<Pair<Float, Float>>>> = emptyList(),
    ) : MotionSource {
        override val pointerCount get() = pointers.size
        override val historySize get() = history.size
        override fun id(pointer: Int) = pointers[pointer].first
        override fun x(pointer: Int) = pointers[pointer].second
        override fun y(pointer: Int) = pointers[pointer].third
        override fun historicalTimeMs(sample: Int) = history[sample].first
        override fun historicalX(pointer: Int, sample: Int) = history[sample].second[pointer].first
        override fun historicalY(pointer: Int, sample: Int) = history[sample].second[pointer].second
    }

    private val frames = mutableListOf<TouchFrame>()
    private var cancels = 0
    private val converter = TouchConverter(
        pxPerDp = 2f,
        object : TouchInput {
            override fun onFrame(f: TouchFrame) {
                frames.add(f)
            }

            override fun onCancel() {
                cancels++
            }
        },
    )

    private fun frame(timeMs: Long, vararg fingers: Finger) = TouchFrame(timeMs, fingers.toList())

    @Test
    fun downStartsFromNoFingersAndIsInDp() {
        converter.accept(Event(MotionEvent.ACTION_DOWN, 10, Triple(0, 20f, 40f)))
        assertEquals(listOf(frame(10), frame(10, Finger(0, 10f, 20f))), frames)
    }

    @Test
    fun historicalSamplesComeFirstWithTheirOwnTimes() {
        converter.accept(
            Event(
                MotionEvent.ACTION_MOVE,
                18,
                Triple(0, 30f, 0f),
                Triple(1, 8f, 8f),
                history = listOf(
                    10L to listOf(10f to 0f, 2f to 2f),
                    14L to listOf(20f to 0f, 4f to 4f),
                ),
            ),
        )
        assertEquals(
            listOf(
                frame(10, Finger(0, 5f, 0f), Finger(1, 1f, 1f)),
                frame(14, Finger(0, 10f, 0f), Finger(1, 2f, 2f)),
                frame(18, Finger(0, 15f, 0f), Finger(1, 4f, 4f)),
            ),
            frames,
        )
    }

    @Test
    fun aSecondPointerArrivesWithTheFirst() {
        converter.accept(
            Event(MotionEvent.ACTION_POINTER_DOWN, 20, Triple(0, 2f, 2f), Triple(1, 4f, 4f), actionIndex = 1),
        )
        assertEquals(listOf(frame(20, Finger(0, 1f, 1f), Finger(1, 2f, 2f))), frames)
    }

    @Test
    fun liftingOnePointerLeavesTheOthers() {
        converter.accept(
            Event(MotionEvent.ACTION_POINTER_UP, 30, Triple(0, 2f, 2f), Triple(1, 4f, 4f), actionIndex = 0),
        )
        assertEquals(
            listOf(frame(30, Finger(0, 1f, 1f), Finger(1, 2f, 2f)), frame(30, Finger(1, 2f, 2f))),
            frames,
        )
    }

    @Test
    fun upKeepsTheLastPositionAndThenNoFingers() {
        converter.accept(Event(MotionEvent.ACTION_UP, 40, Triple(0, 6f, 8f)))
        assertEquals(listOf(frame(40, Finger(0, 3f, 4f)), frame(40)), frames)
    }

    @Test
    fun cancelGivesNoFrames() {
        converter.accept(Event(MotionEvent.ACTION_CANCEL, 50, Triple(0, 6f, 8f)))
        assertEquals(1, cancels)
        assertEquals(emptyList(), frames)
    }

    @Test
    fun otherActionsAreNotTouches() {
        converter.accept(Event(MotionEvent.ACTION_OUTSIDE, 60, Triple(0, 6f, 8f)))
        assertEquals(0, cancels)
        assertEquals(emptyList(), frames)
    }
}
