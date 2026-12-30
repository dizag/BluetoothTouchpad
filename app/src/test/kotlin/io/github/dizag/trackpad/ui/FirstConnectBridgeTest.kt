package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.TaskQueue
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.FirstConnectAnswers
import io.github.dizag.trackpad.core.profile.HostOs
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

class FirstConnectBridgeTest {
    private val coreTasks = mutableListOf<() -> Unit>()
    private val screenTasks = mutableListOf<Runnable>()
    private val answers = mutableListOf<Any>()
    private val bridge = FirstConnectBridge(
        pending = ScreenValue(Executor { screenTasks.add(it) }, null),
        core = object : TaskQueue {
            override fun post(block: () -> Unit) {
                coreTasks.add(block)
            }
        },
        answers = {
            object : FirstConnectAnswers {
                override fun save(profile: ComputerProfile) {
                    answers.add(profile)
                }

                override fun dismiss(host: HostId) {
                    answers.add(host)
                }
            }
        },
    )
    private val computer = LinkState.Connected(HostId("01"), "PC")

    private fun runScreens() {
        screenTasks.forEach(Runnable::run)
        screenTasks.clear()
    }

    @Test
    fun theQuestionReachesAnObserverOnTheScreensThread() {
        val seen = mutableListOf<LinkState.Connected?>()
        bridge.observe { seen.add(it) }
        bridge.publish(computer)
        assertEquals(listOf<LinkState.Connected?>(null), seen)
        runScreens()
        assertEquals(listOf(null, computer), seen)
    }

    @Test
    fun aLaterObserverGetsThePendingQuestionAndAStoppedOneNothing() {
        bridge.publish(computer)
        val seen = mutableListOf<LinkState.Connected?>()
        val observer: (LinkState.Connected?) -> Unit = { seen.add(it) }
        bridge.observe(observer)
        bridge.stopObserving(observer)
        runScreens()
        assertEquals(listOf<LinkState.Connected?>(computer), seen)
    }

    @Test
    fun theAnswersGoToTheCoreThread() {
        val profile = ComputerProfile(computer.host, computer.name, HostOs.WINDOWS)
        bridge.save(profile)
        bridge.dismiss(computer.host)
        assertEquals(emptyList(), answers)
        coreTasks.forEach { it() }
        assertEquals(listOf(profile, computer.host), answers)
    }
}
