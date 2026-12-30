package io.github.dizag.trackpad.core.dictation

import io.github.dizag.trackpad.core.Buzz
import io.github.dizag.trackpad.core.CaretListener
import io.github.dizag.trackpad.core.FakeScheduler
import io.github.dizag.trackpad.core.gesture.Gestures
import io.github.dizag.trackpad.core.gesture.TouchFrame
import io.github.dizag.trackpad.core.hid.FakeLink
import io.github.dizag.trackpad.core.hid.HidReport
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.LinkListeners
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.motion.HostWheel
import io.github.dizag.trackpad.core.motion.ScrollConfig
import io.github.dizag.trackpad.core.motion.ScrollMotion
import io.github.dizag.trackpad.core.motion.ScrollSettings
import io.github.dizag.trackpad.core.output.Output
import io.github.dizag.trackpad.core.panel.PanelInput
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.HostOs
import io.github.dizag.trackpad.core.session.Session
import io.github.dizag.trackpad.core.text.TextComposer
import io.github.dizag.trackpad.core.typing.Typist
import io.github.dizag.trackpad.core.typing.SpokenLanguage.BULGARIAN
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The link's news on its way to the dictation, with the real session, output and flow. */
class LinkWatchTest {
    private val link = FakeLink()
    private val scheduler = FakeScheduler()
    private val output = Output(link, scheduler)
    private val recorder = FakeRecorder()
    private val recognizer = FakeRecognizer()
    private val status = FakeStatus()
    private val haptics = FakeHaptics()

    private val profile = ComputerProfile(HostId("01"), "PC", HostOs.MAC)
    private val composer = TextComposer { true }
    private val typist =
        Typist(output, { profile }, { _, _ -> }, { false }, { KeyStroke(Keys.ENTER, Mods.SHIFT) })
    private val watch: LinkWatch = LinkWatch { flow.linkLost() }
    private val flow: DictationFlow = DictationFlow(
        recorder, recognizer, composer, typist, haptics, status, scheduler, watch::isConnected,
        {},
    )
    private val session = Session(
        object : Gestures {
            override fun onFrame(f: TouchFrame) = Unit
            override fun cancel() = Unit
        },
        output,
        ScrollMotion(output, scheduler, { ScrollConfig() }, { ScrollSettings() }, { HostWheel.EVEN }),
        CaretListener {
            typist.caretMoved()
            composer.caretMoved()
        },
        PanelInput {},
    )
    private val listeners = LinkListeners { listOf(watch, session) }

    private val connected = LinkState.Connected(HostId("01"), "PC")

    private fun dictate(text: String) {
        flow.press(BULGARIAN)
        scheduler.advanceBy(200)
        flow.release(BULGARIAN)
        recognizer.answer(text)
    }

    /** Still being typed when the next one is recognised. */
    private val long = "едно ".repeat(20)

    private fun buzzes() = haptics.played.count { it == Buzz.NO_LINK }

    private fun keyboardReports() = link.sent.count { it is HidReport.Keyboard }

    @Test
    fun isConnectedOnlyWhileTheLinkSaysSo() {
        assertFalse(watch.isConnected)
        listeners.onState(connected)
        assertTrue(watch.isConnected)
        listeners.onState(LinkState.Waiting)
        assertFalse(watch.isConnected)
    }

    @Test
    fun onlyALossIsReported() {
        var losses = 0
        val watch = LinkWatch { losses++ }
        watch.onState(LinkState.Waiting)
        watch.onState(connected)
        assertEquals(0, losses)
        watch.onState(LinkState.Waiting)
        watch.onState(LinkState.BluetoothOff)
        assertEquals(1, losses)
    }

    @Test
    fun aLossStopsWhatWasSpokenFromBeingTyped() {
        listeners.onState(connected)
        dictate(long)
        dictate("две")
        listeners.onState(LinkState.Waiting)
        listeners.onState(connected)
        link.sent.clear()
        scheduler.advanceBy(60_000)
        assertEquals(0, keyboardReports())
        assertEquals("две", status.field)
    }

    /** The order of the app when no screen is left: the flow, then the session, then the link stops. */
    @Test
    fun hidingTypesNothingMoreAndBuzzesOnce() {
        listeners.onState(connected)
        dictate(long)
        flow.press(BULGARIAN)
        scheduler.advanceBy(200)
        flow.linkLost()
        session.onHidden()
        listeners.onState(LinkState.Waiting)
        // Once for the dictation that was typed, once for the one still running.
        assertEquals(2, recorder.stops)
        link.sent.clear()
        scheduler.advanceBy(60_000)
        assertEquals(0, keyboardReports())
        assertEquals(1, buzzes())
    }
}
