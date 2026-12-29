package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.core.dictation.DictationActions
import kotlin.test.Test
import kotlin.test.assertEquals

class StripControlsTest {
    private val said = mutableListOf<String>()
    private var granted = false
    private val dictation = object : DictationActions {
        override fun press() {
            said.add("press")
        }

        override fun release() {
            said.add("release")
        }

        override fun undo() {
            said.add("undo")
        }

        override fun retype() {
            said.add("retype")
        }
    }
    private val controls = StripControls(dictation, { granted }, { said.add("ask") }, { said.add("settings") })

    @Test
    fun withoutThePermissionAPressOnlyAsks() {
        controls.talkDown()
        assertEquals(listOf("ask"), said)
    }

    @Test
    fun withThePermissionAPressRecords() {
        granted = true
        controls.talkDown()
        controls.talkUp()
        assertEquals(listOf("press", "release"), said)
    }

    @Test
    fun theFieldsEventsGoToDictationAndSettings() {
        controls.swipedLeft()
        controls.swipedRight()
        controls.held()
        assertEquals(listOf("undo", "retype", "settings"), said)
    }
}
