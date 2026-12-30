package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.TaskQueue
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.LinkListeners
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.CurrentComputer
import io.github.dizag.trackpad.core.profile.FirstConnectQuestion
import io.github.dizag.trackpad.core.profile.HostOs
import io.github.dizag.trackpad.storage.JsonProfileStore
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Rule
import org.junit.rules.TemporaryFolder

class AnswersFromSettingsTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val posted = ArrayDeque<() -> Unit>()
    private val queue = object : TaskQueue {
        override fun post(block: () -> Unit) {
            posted.add(block)
        }
    }
    private val atOnce = Executor { it.run() }

    private val store by lazy { JsonProfileStore(folder.root) { error(it) } }
    private val computer by lazy { CurrentComputer(store) }
    private val bridge: FirstConnectBridge = FirstConnectBridge(ScreenValue(atOnce, null), queue) { question }
    private val question: FirstConnectQuestion by lazy { FirstConnectQuestion(computer, bridge::publish) }
    private val computers by lazy { ScreenComputers(queue, atOnce, { computer }) { store.all() } }
    private val answers by lazy { AnswersFromSettings(bridge, computers::refresh) }

    private fun run() {
        while (posted.isNotEmpty()) posted.removeFirst()()
    }

    // The same as the assumed profile, so nothing else tells the list that it has changed.
    @Test
    fun anAnswerClearsThePendingQuestionAndShowsInTheList() {
        val connected = LinkState.Connected(HostId("AA"), "Mac")
        LinkListeners { listOf(computer, question) }.onState(connected)
        var pending: LinkState.Connected? = null
        bridge.observe { pending = it }
        var list: List<ComputerProfile>? = null
        computers.observe { list = it }
        run()
        assertEquals(connected, pending)

        val profile = ComputerProfile(connected.host, "Mac", HostOs.MAC)
        answers.save(profile)
        run()

        assertNull(pending)
        assertEquals(listOf(profile), list)
    }
}
