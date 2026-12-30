package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.ManualQueue
import io.github.dizag.trackpad.core.dictation.DictationNote
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

class DictationStatusTest {
    private val screens = ManualQueue()
    private val status = DictationStatus(ScreenValue(Executor { screens.post(it::run) }, null))
    private val one = DictationNote.Text("едно")
    private val two = DictationNote.Listening
    private val seen = mutableListOf<DictationNote?>()
    private val observer: (DictationNote?) -> Unit = { seen.add(it) }

    @Test
    fun aScreenSeesTheLastNoteAndEachNewOne() {
        status.show(one)
        screens.runAll()
        status.observe(observer)
        status.show(two)
        assertEquals(listOf<DictationNote?>(one), seen)
        screens.runAll()
        assertEquals(listOf<DictationNote?>(one, two), seen)
    }

    @Test
    fun aScreenThatStoppedHearsNothing() {
        status.observe(observer)
        status.stopObserving(observer)
        status.show(one)
        screens.runAll()
        assertEquals(listOf<DictationNote?>(null), seen)
    }
}
