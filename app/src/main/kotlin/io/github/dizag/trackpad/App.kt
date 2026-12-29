package io.github.dizag.trackpad

import android.app.Application
import io.github.dizag.trackpad.bluetooth.AndroidBondedDevices
import io.github.dizag.trackpad.bluetooth.AndroidHidLink
import io.github.dizag.trackpad.bluetooth.AndroidHidRadio
import io.github.dizag.trackpad.bluetooth.BluetoothAccess
import io.github.dizag.trackpad.bluetooth.ConnectedHostRecorder
import io.github.dizag.trackpad.bluetooth.HostChoice
import io.github.dizag.trackpad.bluetooth.HostReports
import io.github.dizag.trackpad.bluetooth.LinkController
import io.github.dizag.trackpad.bluetooth.Pairing
import io.github.dizag.trackpad.bluetooth.PreferencesHostMemory
import io.github.dizag.trackpad.core.command.CommandKeys
import io.github.dizag.trackpad.core.command.CommandTable
import io.github.dizag.trackpad.core.command.GestureShortcuts
import io.github.dizag.trackpad.core.command.SwipeMapping
import io.github.dizag.trackpad.core.gesture.GestureConfig
import io.github.dizag.trackpad.core.gesture.GestureRecognizer
import io.github.dizag.trackpad.core.hid.LinkListeners
import io.github.dizag.trackpad.core.motion.Acceleration
import io.github.dizag.trackpad.core.motion.MotionConfig
import io.github.dizag.trackpad.core.motion.ScrollMotion
import io.github.dizag.trackpad.core.motion.ScrollSettings
import io.github.dizag.trackpad.core.output.Output
import io.github.dizag.trackpad.core.profile.CurrentComputer
import io.github.dizag.trackpad.core.profile.FirstConnectQuestion
import io.github.dizag.trackpad.core.profile.HostOs
import io.github.dizag.trackpad.core.session.PointerRouter
import io.github.dizag.trackpad.core.session.Session
import io.github.dizag.trackpad.core.settings.SettingsStore
import io.github.dizag.trackpad.storage.JsonProfileStore
import io.github.dizag.trackpad.storage.PreferencesSettingsStore
import io.github.dizag.trackpad.ui.FirstConnect
import io.github.dizag.trackpad.ui.FirstConnectBridge
import io.github.dizag.trackpad.ui.FirstConnectHost
import io.github.dizag.trackpad.ui.LinkStatus
import io.github.dizag.trackpad.ui.ScreenHost
import io.github.dizag.trackpad.ui.settings.SettingsHost
import java.io.File

/** Puts the concrete parts together and keeps the link up while a screen is open. */
class App : Application(), ScreenHost, SettingsHost, FirstConnectHost {
    private val core by lazy { CoreThread() }
    private val access by lazy { BluetoothAccess(this) }
    private val probe by lazy { latencyProbe(core::nowMs) }
    private val hostMemory by lazy { PreferencesHostMemory(this) }
    private val recorder by lazy { ConnectedHostRecorder(hostMemory) }
    private val computer by lazy { CurrentComputer(JsonProfileStore(File(filesDir, "computers"))) }
    private val firstConnectBridge by lazy { FirstConnectBridge(mainExecutor, core) { question } }
    private val question: FirstConnectQuestion by lazy {
        FirstConnectQuestion(computer, firstConnectBridge::publish)
    }
    // The computer goes first: the others ask it about the state they are hearing of.
    private val listeners = LinkListeners { listOf(computer, question, status, session, recorder) }
    private val link: AndroidHidLink by lazy {
        val reports = HostReports(listeners)
        val radio = AndroidHidRadio(this, core, access, reports)
        val picker = HostChoice(access, AndroidBondedDevices(this), hostMemory)
        val controller = LinkController(radio, core, listeners, reports, picker)
        AndroidHidLink(core, sender = controller, control = controller)
    }
    private val session: Session by lazy {
        val output = Output(probe.link(link), core)
        val gestureConfig = GestureConfig()
        val motionConfig = MotionConfig()
        val acceleration = Acceleration { settingsStore.current.applyTo(motionConfig) }
        val haptics = AndroidHaptics(this, mainExecutor)
        val pointer = probe.pointer(output)
        val scrollSettings = ScrollSettings()
        val scroll = ScrollMotion(
            pointer,
            core,
            config = { motionConfig.scroll },
            settings = { scrollSettings },
            hostIsMac = { computer.profile().os == HostOs.MAC },
        )
        val commands = CommandTable()
        val shortcuts = GestureShortcuts(
            SwipeMapping { settingsStore.current.swipeNavigates },
            CommandKeys(output) { command ->
                val profile = computer.profile()
                commands.stroke(profile.os, command, profile.overrides)
            },
        )
        val router = PointerRouter(pointer, acceleration, scroll, haptics, shortcuts)
        val gestures = GestureRecognizer({ gestureConfig }, core, inertia = scroll, emit = router::on)
        Session(gestures, probe.releasable(output), scroll)
    }

    override val settingsStore: SettingsStore by lazy {
        PreferencesSettingsStore { getSharedPreferences("settings", MODE_PRIVATE) }
    }
    override val firstConnect: FirstConnect get() = firstConnectBridge
    override val status by lazy { LinkStatus(mainExecutor) }
    override val pairing: Pairing get() = access
    override val touch by lazy { CoreTouchInput(core, probe) { session } }

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(
            ScreenCounter(onFirst = ::retryLink, onNone = ::hide),
        )
    }

    // No computer is named here: the link picks one each time it registers.
    override fun retryLink() = link.start(lastHost = null)

    private fun hide() {
        // Both go through the core thread in this order, so the release still reaches the computer.
        core.post { session.onHidden() }
        link.stop()
    }
}
