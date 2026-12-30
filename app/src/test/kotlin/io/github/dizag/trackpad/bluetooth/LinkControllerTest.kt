package io.github.dizag.trackpad.bluetooth

import io.github.dizag.trackpad.core.hid.HidReport
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.LinkState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LinkControllerTest {
    private val mac = HostId("AA")
    private val pc = HostId("BB")
    private val radio = FakeRadio()
    private val scheduler = ManualScheduler()
    private val listener = RecordingListener()
    private val picker = FakePicker()
    private val remembered = mutableListOf<HostId>()
    private val logged = mutableListOf<String>()
    private val link = LinkController(
        radio,
        scheduler,
        listener,
        HostReports(listener),
        picker,
        remember = { remembered += it },
        log = { logged += it },
    )
    private val move = HidReport.Mouse(0, 50, 0, 0, 0)

    private val state get() = listener.states.lastOrNull()
    private val profile get() = radio.profile

    /** With [known] the picker has a computer to offer. */
    private fun register(known: HostId? = null) {
        if (known != null) picker.known = known
        link.start()
        profile.events.onReady()
        profile.events.onRegistration(true)
    }

    private fun connected(host: HostId, on: FakeProfile = profile) =
        on.events.onConnection(host, "Mac", ConnectionPhase.CONNECTED)

    private fun lost(host: HostId) = profile.events.onConnection(host, "Mac", ConnectionPhase.DISCONNECTED)

    private fun connects(host: HostId) = profile.calls.count { it == "connect ${host.address}" }

    @Test
    fun `a known computer is connected to after registration`() {
        picker.known = mac
        register()

        assertEquals(listOf("register", "connect AA"), profile.calls)
        assertEquals(LinkState.Connecting(mac), state)
    }

    @Test
    fun `the computer is picked only once registered, so Bluetooth coming on finds it`() {
        radio.available = Availability.OFF
        link.start()
        assertEquals(emptyList(), picker.asked)

        picker.known = mac
        radio.power(true)
        profile.events.onReady()
        profile.events.onRegistration(true)

        assertEquals(listOf("register", "connect AA"), profile.calls)
    }

    @Test
    fun `every registration asks again, preferring the latest computer`() {
        register()
        connected(mac)
        link.stop()
        register()

        assertEquals(listOf(null, mac), picker.asked)
    }

    @Test
    fun `registration leads to waiting`() {
        register()

        assertEquals(listOf<LinkState>(LinkState.Waiting), listener.states)
        assertEquals(listOf("register"), profile.calls)
    }

    @Test
    fun `an accepted register call alone is not success`() {
        link.start()
        profile.events.onReady()

        assertNull(state)
    }

    @Test
    fun `what blocks the link is reported without opening the profile`() {
        val expected = mapOf(
            Availability.NO_ADAPTER to LinkState.Unsupported,
            Availability.NO_PERMISSION to LinkState.NoPermission,
            Availability.OFF to LinkState.BluetoothOff,
        )
        for ((availability, blocked) in expected) {
            radio.available = availability
            link.start()

            assertEquals(blocked, state)
            assertEquals(0, radio.profiles.size)
        }
    }

    @Test
    fun `starting again retries once the permission is granted`() {
        radio.available = Availability.NO_PERMISSION
        link.start()
        radio.available = Availability.READY

        register(mac)

        assertEquals(LinkState.Connecting(mac), state)
    }

    @Test
    fun `starting again while running does nothing`() {
        register()

        link.start()

        assertEquals(1, radio.profiles.size)
    }

    @Test
    fun `a refused profile means unsupported`() {
        radio.refusesProfile = true

        link.start()

        assertEquals(LinkState.Unsupported, state)
    }

    @Test
    fun `no profile within three seconds means unsupported and a late one is ignored`() {
        link.start()
        scheduler.advance(2_999)
        assertNull(state)

        scheduler.advance(1)
        profile.events.onReady()

        assertEquals(LinkState.Unsupported, state)
        assertEquals(listOf("close"), profile.calls)
    }

    @Test
    fun `a profile that answered in time does not time out`() {
        register()

        scheduler.advance(10_000)

        assertEquals(LinkState.Waiting, state)
    }

    @Test
    fun `register refused every time means busy`() {
        repeat(5) { radio.registerAnswers += false }
        link.start()
        profile.events.onReady()

        scheduler.advance(2_000)

        assertEquals(LinkState.Busy, state)
        assertEquals("close", profile.calls.last())
    }

    @Test
    fun `register refused once while the old registration leaves is retried`() {
        radio.registerAnswers += false
        link.start()
        profile.events.onReady()
        assertNull(state)

        scheduler.advance(250)
        profile.events.onRegistration(true)

        assertEquals(LinkState.Waiting, state)
    }

    @Test
    fun `losing the registration to someone else means busy`() {
        register()

        profile.events.onRegistration(false)

        assertEquals(LinkState.Busy, state)
    }

    @Test
    fun `losing the registration because bluetooth goes off is not busy`() {
        register()
        radio.available = Availability.OFF

        profile.events.onRegistration(false)

        assertEquals(LinkState.BluetoothOff, state)
    }

    @Test
    fun `our own stop is not busy`() {
        register()
        val old = profile

        link.stop()
        old.events.onRegistration(false)

        assertEquals(LinkState.Waiting, state)
        assertEquals("close", old.calls.last())
    }

    @Test
    fun `callbacks of an earlier start do not affect a later one`() {
        register()
        val old = profile
        link.stop()
        register()
        connected(mac)

        old.events.onRegistration(false)
        old.events.onLost()
        old.events.onReady()
        old.events.onConnection(mac, "Mac", ConnectionPhase.DISCONNECTED)

        assertEquals(LinkState.Connected(mac, "Mac"), state)
        assertEquals(2, radio.profiles.size)
    }

    @Test
    fun `the last computer is connected after registration`() {
        register(mac)
        connected(mac)

        assertEquals(listOf("register", "connect AA"), profile.calls)
        assertEquals(
            listOf(LinkState.Waiting, LinkState.Connecting(mac), LinkState.Connected(mac, "Mac")),
            listener.states,
        )
    }

    @Test
    fun `a refused connect leaves the link waiting and is tried again`() {
        register()
        profile.connects = false

        link.connect(mac)
        assertEquals(LinkState.Waiting, state)
        assertEquals(1, connects(mac))

        scheduler.advance(1_000)
        assertEquals(2, connects(mac))
        profile.connects = true
        scheduler.advance(2_000)
        assertEquals(LinkState.Connecting(mac), state)
        assertEquals(listOf(LinkState.Waiting, LinkState.Connecting(mac)), listener.states)
    }

    @Test
    fun `a computer that drops the connect is tried again, each time later`() {
        register(mac)
        for ((count, delay) in listOf(1L, 2, 5, 10, 20, 30, 30).withIndex()) {
            lost(mac)
            assertEquals(LinkState.Waiting, state)
            scheduler.advance(delay * 1000 - 1)
            assertEquals(count + 1, connects(mac))
            scheduler.advance(1)
            assertEquals(count + 2, connects(mac))
        }
    }

    @Test
    fun `a lost link comes back by itself, with the delays from the beginning`() {
        register(mac)
        repeat(3) {
            lost(mac)
            scheduler.advance(5_000)
        }
        connected(mac)
        val before = connects(mac)

        lost(mac)
        scheduler.advance(1_000)

        assertEquals(before + 1, connects(mac))
        connected(mac)
        assertEquals(LinkState.Connected(mac, "Mac"), state)
    }

    @Test
    fun `a connect nobody answers is tried again`() {
        register(mac)

        scheduler.advance(16_000)

        assertEquals(listOf("register", "connect AA", "disconnect AA", "connect AA"), profile.calls)
        assertEquals(LinkState.Connecting(mac), state)
    }

    @Test
    fun `stopping during a delay ends the tries`() {
        register(mac)
        lost(mac)

        link.stop()
        scheduler.advance(120_000)

        assertEquals(1, connects(mac))
        assertEquals(1, radio.profiles.size)
    }

    @Test
    fun `a registration lost during a delay ends the tries`() {
        register(mac)
        lost(mac)

        profile.events.onRegistration(false)
        scheduler.advance(120_000)

        assertEquals(1, connects(mac))
        assertEquals(LinkState.Busy, state)
    }

    @Test
    fun `bluetooth going off during a delay ends the tries and coming on connects at once`() {
        register(mac)
        lost(mac)
        val old = profile

        radio.power(false)
        scheduler.advance(120_000)
        assertEquals(1, old.calls.count { it == "connect AA" })

        radio.power(true)
        profile.events.onReady()
        profile.events.onRegistration(true)
        assertEquals(1, connects(mac))
    }

    @Test
    fun `another computer chosen during a delay is tried at once and becomes the target`() {
        register(mac)
        lost(mac)

        link.connect(pc)
        assertEquals(LinkState.Connecting(pc), state)
        lost(pc)
        scheduler.advance(2_000)

        assertEquals(1, connects(mac))
        assertEquals(2, connects(pc))
    }

    @Test
    fun `another computer that connects during a delay ends the tries`() {
        register(mac)
        lost(mac)

        connected(pc)
        scheduler.advance(120_000)

        assertEquals(LinkState.Connected(pc, "Mac"), state)
        assertEquals(1, connects(mac))
    }

    @Test
    fun `nobody is tried while a computer is connecting by itself`() {
        register(mac)
        lost(mac)

        profile.events.onConnection(pc, "PC", ConnectionPhase.CONNECTING)
        scheduler.advance(5_000)
        assertEquals(1, connects(mac))
        lost(pc)
        scheduler.advance(2_000)

        assertEquals(2, connects(mac))
    }

    @Test
    fun `the screen coming back tries at once`() {
        register(mac)
        repeat(4) {
            lost(mac)
            scheduler.advance(10_000)
        }
        lost(mac)
        val before = connects(mac)

        link.start()
        assertEquals(before + 1, connects(mac))
        link.start()
        assertEquals(before + 1, connects(mac))
    }

    @Test
    fun `with no computer to pick nothing is tried until there is one`() {
        register()
        scheduler.advance(120_000)
        assertEquals(listOf("register"), profile.calls)

        picker.known = mac
        link.start()

        assertEquals(1, connects(mac))
    }

    @Test
    fun `pairing holds the tries, also against the screen coming back`() {
        register(mac)
        lost(mac)

        link.reconnectPause.pause(120_000)
        link.start()
        scheduler.advance(119_999)
        assertEquals(1, connects(mac))

        scheduler.advance(1)
        assertEquals(2, connects(mac))
    }

    @Test
    fun `pairing holds the first try of a new registration`() {
        link.reconnectPause.pause(120_000)
        register(mac)
        assertEquals(0, connects(mac))

        link.reconnectPause.resume()
        assertEquals(1, connects(mac))
    }

    @Test
    fun `a computer chosen while pairing is tried at once`() {
        register(mac)
        lost(mac)
        link.reconnectPause.pause(120_000)

        link.connect(pc)

        assertEquals(1, connects(pc))
        lost(pc)
        scheduler.advance(2_000)
        assertEquals(2, connects(pc))
        assertEquals(1, connects(mac))
    }

    @Test
    fun `the new computer that connects ends the pairing`() {
        register()
        link.reconnectPause.pause(120_000)
        connected(pc)

        lost(pc)
        scheduler.advance(1_000)

        assertEquals(1, connects(pc))
    }

    @Test
    fun `each try and its outcome is logged without saying which computer`() {
        register(mac)
        lost(mac)
        scheduler.advance(16_000)
        profile.connects = false
        scheduler.advance(2_000)
        profile.connects = true
        scheduler.advance(5_000)
        connected(mac)
        lost(mac)

        assertEquals(
            listOf(
                "connect: asked", "connect: failed",
                "connect: asked", "no answer in 15 s",
                "connect: refused",
                "connect: asked", "connected", "link lost",
            ),
            logged,
        )
    }

    @Test
    fun `a computer connected for a moment during a switch is not remembered`() {
        register(mac)
        link.connect(pc)

        connected(mac)
        lost(mac)
        assertEquals(emptyList(), remembered)

        profile.events.onConnection(pc, "PC", ConnectionPhase.CONNECTED)
        assertEquals(listOf(pc), remembered)
    }

    @Test
    fun `each connected computer is remembered, a failed one is not`() {
        register(mac)
        lost(mac)
        assertEquals(emptyList(), remembered)

        connected(mac)
        lost(mac)
        connected(pc)

        assertEquals(listOf(mac, pc), remembered)
    }

    @Test
    fun `when the chosen computer cannot be reached the first can be chosen again`() {
        register(mac)
        connected(mac)

        link.connect(pc)
        profile.events.onConnection(mac, "Mac", ConnectionPhase.DISCONNECTED)
        profile.events.onConnection(pc, "PC", ConnectionPhase.CONNECTING)
        profile.events.onConnection(pc, "PC", ConnectionPhase.DISCONNECTED)
        assertEquals(LinkState.Waiting, state)

        link.connect(mac)
        assertEquals("connect AA", profile.calls.last())
        connected(mac)
        assertEquals(LinkState.Connected(mac, "Mac"), state)
    }

    @Test
    fun `switching computers disconnects the first before connecting the second`() {
        register(mac)
        connected(mac)

        link.connect(pc)
        assertEquals("disconnect AA", profile.calls.last())
        profile.events.onConnection(mac, "Mac", ConnectionPhase.DISCONNECTED)

        assertEquals("connect BB", profile.calls.last())
        assertEquals(LinkState.Connecting(pc), state)
    }

    @Test
    fun `connecting the connected computer again does nothing`() {
        register(mac)
        connected(mac)

        link.connect(mac)

        assertEquals(listOf("register", "connect AA"), profile.calls)
    }

    @Test
    fun `a refused disconnect still connects the next computer`() {
        register(mac)
        connected(mac)
        profile.disconnects = false

        link.connect(pc)

        assertEquals("connect BB", profile.calls.last())
        assertEquals(LinkState.Connecting(pc), state)
    }

    @Test
    fun `a disconnect nobody confirms still connects the next computer`() {
        register(mac)
        connected(mac)
        link.connect(pc)

        scheduler.advance(15_000)

        assertEquals("connect BB", profile.calls.last())
        assertEquals(LinkState.Connecting(pc), state)
    }

    @Test
    fun `a connect nobody answers ends in waiting and can be tried again`() {
        register(mac)

        scheduler.advance(15_000)
        assertEquals(LinkState.Waiting, state)
        link.connect(mac)

        assertEquals(listOf("register", "connect AA", "disconnect AA", "connect AA"), profile.calls)
        assertEquals(LinkState.Connecting(mac), state)
    }

    @Test
    fun `a connection that was made does not time out`() {
        register(mac)
        connected(mac)

        scheduler.advance(60_000)

        assertEquals(LinkState.Connected(mac, "Mac"), state)
        assertEquals(listOf("register", "connect AA"), profile.calls)
    }

    @Test
    fun `another computer is ignored while one is connected`() {
        register()
        connected(mac)

        profile.events.onConnection(pc, "PC", ConnectionPhase.CONNECTING)
        profile.events.onConnection(pc, "PC", ConnectionPhase.CONNECTED)
        profile.events.onConnection(pc, "PC", ConnectionPhase.DISCONNECTED)

        assertEquals(LinkState.Connected(mac, "Mac"), state)
        assertTrue(link.send(move))
        assertEquals("send AA 1", profile.calls.last())
    }

    @Test
    fun `the computer is remembered over stop and start`() {
        register()
        connected(mac)
        link.stop()

        register()

        assertEquals("connect AA", profile.calls.last())
    }

    @Test
    fun `reports go only to a connected computer`() {
        register()
        assertFalse(link.send(move))

        connected(mac)
        assertTrue(link.send(move))
        assertEquals("send AA 1", profile.calls.last())

        profile.events.onConnection(mac, "Mac", ConnectionPhase.DISCONNECTED)
        assertFalse(link.send(move))
        assertEquals(LinkState.Waiting, state)
    }

    @Test
    fun `sending calls no listener`() {
        register()
        connected(mac)
        profile.sends = false
        val states = listener.states.size

        assertFalse(link.send(move))

        assertEquals(states, listener.states.size)
        assertEquals(emptyList(), listener.events)
    }

    @Test
    fun `bluetooth off and on brings the link back with the same computer`() {
        register()
        connected(mac)
        val old = profile

        radio.power(false)
        assertEquals(LinkState.BluetoothOff, state)
        assertEquals("close", old.calls.last())
        assertFalse(link.send(move))

        radio.power(true)
        profile.events.onReady()
        profile.events.onRegistration(true)

        assertEquals("connect AA", profile.calls.last())
    }

    @Test
    fun `a lost profile is opened again`() {
        register()

        profile.events.onLost()

        assertEquals(2, radio.profiles.size)
    }

    @Test
    fun `a profile lost while connected no longer shows the connection`() {
        register()
        connected(mac)

        profile.events.onLost()

        assertEquals(LinkState.Waiting, state)
        assertFalse(link.send(move))
    }

    @Test
    fun `stop releases everything and power changes are no longer watched`() {
        register()
        connected(mac)

        link.stop()

        assertEquals(listOf("disconnect AA", "close"), profile.calls.takeLast(2))
        assertNull(radio.onPower)
        assertEquals(LinkState.Waiting, state)
        assertFalse(link.send(move))
    }
}
