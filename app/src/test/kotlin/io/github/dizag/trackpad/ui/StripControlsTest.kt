package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.core.dictation.DictationActions
import io.github.dizag.trackpad.core.typing.SpokenLanguage
import kotlin.test.Test
import kotlin.test.assertEquals

class StripControlsTest {
    private val said = mutableListOf<String>()
    private var granted = false
    private val dictation = object : DictationActions {
        override fun press(spoken: SpokenLanguage) {
            said.add("press $spoken")
        }

        override fun release(spoken: SpokenLanguage) {
            said.add("release $spoken")
        }

        override fun cancel(spoken: SpokenLanguage) {
            said.add("cancel $spoken")
        }

        override fun enter() {
            said.add("enter")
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
        controls.talkDown(SpokenLanguage.FRENCH)
        assertEquals(listOf("ask"), said)
    }

    @Test
    fun withThePermissionAPressRecords() {
        granted = true
        controls.talkDown(SpokenLanguage.FRENCH)
        controls.talkUp(SpokenLanguage.FRENCH)
        assertEquals(listOf("press FRENCH", "release FRENCH"), said)
    }

    @Test
    fun anInterruptedHoldIsNotReleased() {
        granted = true
        controls.talkDown(SpokenLanguage.FRENCH)
        controls.talkCancelled(SpokenLanguage.FRENCH)
        assertEquals(listOf("press FRENCH", "cancel FRENCH"), said)
    }

    @Test
    fun theFieldsEventsGoToDictationAndSettings() {
        controls.swipedLeft()
        controls.swipedRight()
        controls.held()
        controls.tapped()
        assertEquals(listOf("undo", "retype", "settings", "enter"), said)
    }
}
