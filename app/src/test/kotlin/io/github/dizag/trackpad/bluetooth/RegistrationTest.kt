package io.github.dizag.trackpad.bluetooth

import io.github.dizag.trackpad.core.hid.LinkState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Getting and keeping the registration, through the controller. */
class RegistrationTest {
    private val radio = FakeRadio()
    private val scheduler = ManualScheduler()
    private val listener = RecordingListener()
    private val link = LinkController(radio, scheduler, listener, HostReports(listener), FakePicker(), {}, {})

    private val state get() = listener.states.lastOrNull()
    private val profile get() = radio.profile
    private val asked get() = profile.calls.count { it == "register" }

    private fun ask() {
        link.start(null)
        profile.events.onReady()
    }

    @Test
    fun `a quick stop and start registers again`() {
        val service = FakeHidService(scheduler)
        val link = LinkController(service, scheduler, listener, HostReports(listener), FakePicker(), {}, {})
        link.start(null)
        service.answerProfile()
        scheduler.advance(50)
        link.stop()

        link.start(null)
        service.answerProfile()
        scheduler.advance(5_000)

        assertEquals(listOf<LinkState>(LinkState.Waiting), listener.states)
    }

    @Test
    fun `a refusal is taken back before asking again`() {
        radio.registerAnswers += false
        ask()

        scheduler.advance(250)

        assertEquals(listOf("register", "unregister", "register"), profile.calls)
    }

    @Test
    fun `a no before any yes is tried again`() {
        ask()

        profile.events.onRegistration(false)
        assertNull(state)
        scheduler.advance(250)
        profile.events.onRegistration(true)

        assertEquals(LinkState.Waiting, state)
        assertEquals(listOf("register", "unregister", "register"), profile.calls)
    }

    @Test
    fun `another no while waiting to ask again changes nothing`() {
        ask()

        repeat(3) { profile.events.onRegistration(false) }
        scheduler.advance(250)

        assertEquals(2, asked)
        assertNull(state)
    }

    @Test
    fun `a request nobody answers is tried again`() {
        ask()

        scheduler.advance(2_250)

        assertEquals(listOf("register", "unregister", "register"), profile.calls)
    }

    @Test
    fun `requests nobody answers end in busy, from which a start recovers`() {
        ask()

        scheduler.advance(30_000)
        assertEquals(LinkState.Busy, state)
        assertEquals("close", profile.calls.last())

        ask()
        profile.events.onRegistration(true)
        assertEquals(LinkState.Waiting, state)
    }

    @Test
    fun `an answered request does not time out`() {
        ask()
        profile.events.onRegistration(true)

        scheduler.advance(30_000)

        assertEquals(listOf("register"), profile.calls)
        assertEquals(LinkState.Waiting, state)
    }

    @Test
    fun `stop ends the retries`() {
        ask()
        val old = profile

        link.stop()
        scheduler.advance(30_000)

        assertEquals(listOf("register", "close"), old.calls)
        assertNull(state)
    }
}
