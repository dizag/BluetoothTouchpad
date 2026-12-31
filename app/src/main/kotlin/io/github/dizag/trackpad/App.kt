package io.github.dizag.trackpad

import android.app.Application
import android.content.Context
import android.content.Intent
import android.util.Log
import io.github.dizag.magnifier.MagnifierHost
import io.github.dizag.magnifier.MagnifierParts
import io.github.dizag.magnifier.core.text.OutletState
import io.github.dizag.magnifier.core.text.TextOutlet
import io.github.dizag.magnifier.ui.MagnifierActivity
import io.github.dizag.shared.Observed
import io.github.dizag.trackpad.audio.AndroidPcmSource
import io.github.dizag.trackpad.audio.MicAccess
import io.github.dizag.trackpad.audio.MicPermission
import io.github.dizag.trackpad.bluetooth.AndroidBondedDevices
import io.github.dizag.trackpad.bluetooth.AndroidHidLink
import io.github.dizag.trackpad.bluetooth.AndroidHidRadio
import io.github.dizag.trackpad.bluetooth.AndroidRadioLinks
import io.github.dizag.trackpad.bluetooth.BluetoothAccess
import io.github.dizag.trackpad.bluetooth.BondedComputers
import io.github.dizag.trackpad.bluetooth.FreshLinkRadio
import io.github.dizag.trackpad.bluetooth.HostChoice
import io.github.dizag.trackpad.bluetooth.HostReports
import io.github.dizag.trackpad.bluetooth.LinkController
import io.github.dizag.trackpad.bluetooth.PairedComputer
import io.github.dizag.trackpad.bluetooth.Pairing
import io.github.dizag.trackpad.bluetooth.PreferencesHostMemory
import io.github.dizag.trackpad.bluetooth.QueuedReconnectPause
import io.github.dizag.trackpad.core.CaretListener
import io.github.dizag.trackpad.core.command.CommandKeys
import io.github.dizag.trackpad.core.command.CommandTable
import io.github.dizag.trackpad.core.command.GestureShortcuts
import io.github.dizag.trackpad.core.command.SwipeMapping
import io.github.dizag.trackpad.core.dictation.DictationActions
import io.github.dizag.trackpad.core.dictation.DictationNote
import io.github.dizag.trackpad.core.gesture.GestureConfig
import io.github.dizag.trackpad.core.gesture.GestureRecognizer
import io.github.dizag.trackpad.core.hid.CapsLock
import io.github.dizag.trackpad.core.hid.LinkControl
import io.github.dizag.trackpad.core.hid.LinkListeners
import io.github.dizag.trackpad.core.motion.Acceleration
import io.github.dizag.trackpad.core.motion.MotionConfig
import io.github.dizag.trackpad.core.motion.ScrollMotion
import io.github.dizag.trackpad.core.output.ButtonOut
import io.github.dizag.trackpad.core.output.CaretButtons
import io.github.dizag.trackpad.core.output.Output
import io.github.dizag.trackpad.core.output.SharedButtons
import io.github.dizag.trackpad.core.panel.PanelId
import io.github.dizag.trackpad.core.panel.PanelMod
import io.github.dizag.trackpad.core.panel.TextChange
import io.github.dizag.trackpad.core.panel.TextOutside
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.CurrentComputer
import io.github.dizag.trackpad.core.profile.FirstConnectAnswers
import io.github.dizag.trackpad.core.profile.FirstConnectQuestion
import io.github.dizag.trackpad.core.profile.KeyboardKindLink
import io.github.dizag.trackpad.core.profile.ProfileEditor
import io.github.dizag.trackpad.core.profile.hostWheel
import io.github.dizag.trackpad.core.profile.scrollSpeed
import io.github.dizag.trackpad.core.profile.swipeNavigates
import io.github.dizag.trackpad.core.profile.takesFullStop
import io.github.dizag.trackpad.core.session.PointerRouter
import io.github.dizag.trackpad.core.session.Session
import io.github.dizag.trackpad.core.settings.SettingsStore
import io.github.dizag.trackpad.core.text.TextComposer
import io.github.dizag.trackpad.core.typing.LayoutProbe
import io.github.dizag.trackpad.core.typing.KeysOfProfile
import io.github.dizag.trackpad.core.typing.PageTyping
import io.github.dizag.trackpad.core.typing.ProbeRun
import io.github.dizag.trackpad.core.typing.ProbeState
import io.github.dizag.trackpad.core.typing.Typist
import io.github.dizag.trackpad.ports.Refreshed
import io.github.dizag.trackpad.ports.TouchInput
import io.github.dizag.trackpad.skin.Skin
import io.github.dizag.trackpad.skin.SkinHost
import io.github.dizag.trackpad.skin.SkinLook
import io.github.dizag.trackpad.skin.SkinScene
import io.github.dizag.trackpad.skin.SkinSettingsStore
import io.github.dizag.trackpad.storage.JsonProfileStore
import io.github.dizag.trackpad.storage.PreferencesLanguageStore
import io.github.dizag.trackpad.storage.PreferencesSettingsStore
import io.github.dizag.trackpad.storage.PreferencesSkinSettingsStore
import io.github.dizag.trackpad.ui.AnswersFromSettings
import io.github.dizag.trackpad.ui.DictationHost
import io.github.dizag.trackpad.ui.DictationStatus
import io.github.dizag.trackpad.ui.FirstConnect
import io.github.dizag.trackpad.ui.FirstConnectBridge
import io.github.dizag.trackpad.ui.FirstConnectHost
import io.github.dizag.trackpad.ui.LanguageStore
import io.github.dizag.trackpad.ui.LanguageWatch
import io.github.dizag.trackpad.ui.LinkStatus
import io.github.dizag.trackpad.ui.ScreenComputers
import io.github.dizag.trackpad.ui.ScreenHost
import io.github.dizag.trackpad.ui.ScreenValue
import io.github.dizag.trackpad.ui.StoredValue
import io.github.dizag.trackpad.ui.TranslatedContext
import io.github.dizag.trackpad.ui.TranslationHost
import io.github.dizag.trackpad.ui.panel.ComputerLabels
import io.github.dizag.trackpad.ui.panel.LettersActions
import io.github.dizag.trackpad.ui.panel.PanelActions
import io.github.dizag.trackpad.ui.panel.PanelInUse
import io.github.dizag.trackpad.ui.panel.PanelLeaving
import io.github.dizag.trackpad.ui.panel.PanelsHost
import io.github.dizag.trackpad.ui.settings.ProbeControl
import io.github.dizag.trackpad.ui.settings.SettingsHost
import java.io.File

/** Puts the concrete parts together and keeps the link up while a screen is open. */
class App :
    Application(),
    ScreenHost,
    DictationHost,
    SettingsHost,
    FirstConnectHost,
    PanelsHost,
    SkinHost,
    TranslationHost,
    MagnifierHost {
    private val core by lazy { CoreThread() }
    private val access by lazy {
        BluetoothAccess(this, QueuedReconnectPause(core) { linkController.reconnectPause })
    }
    private val probe by lazy { latencyProbe(core::nowMs) }
    private val bondedDevices by lazy { AndroidBondedDevices(this) }
    private val hostMemory by lazy { PreferencesHostMemory(this) }
    private val profiles by lazy { JsonProfileStore(File(filesDir, "computers")) { Log.w("Storage", it) } }
    private val computer: CurrentComputer by lazy {
        CurrentComputer(profiles) {
            // Heard on the core thread. The old modifier is let go before the label changes.
            panels.wordModChanged()
            computerLabels.profileChanged(it)
            knownComputers.refresh()
        }
    }
    private val knownComputers by lazy {
        ScreenComputers(core, mainExecutor, { computer }) { profiles.all() }
    }
    private val capsLock = CapsLock()
    private val composer = TextComposer(
        endsWithFullStop = { computer.profile().os.takesFullStop },
        spokenPunctuation = { settingsStore.current.spokenPunctuation },
    )
    private val firstConnectBridge by lazy { FirstConnectBridge(ScreenValue(mainExecutor, null), core) { question } }
    private val question: FirstConnectQuestion by lazy {
        FirstConnectQuestion(computer, firstConnectBridge::publish)
    }
    // The computer goes first: the others ask it about the state they are hearing of.
    // The dictation goes before the session, which drops the typing when the link is lost. A page being typed hears of
    // the loss last, when its typing is already dropped.
    private val listeners = LinkListeners {
        listOf(computer, capsLock, question, status, dictationParts.linkListener, session, pageTyping)
    }
    private val linkController: LinkController by lazy {
        val reports = HostReports(listeners)
        val log: (String) -> Unit = { Log.i("Link", it) }
        val radio = FreshLinkRadio(
            AndroidHidRadio(this, core, access, reports),
            AndroidRadioLinks(this, core),
            core,
            log,
        )
        val picker = HostChoice(access, bondedDevices, hostMemory)
        LinkController(
            radio,
            core,
            listeners,
            reports,
            picker,
            remember = hostMemory::remember,
            log = log,
        )
    }
    private val link by lazy { AndroidHidLink(core, sender = linkController, control = linkController) }
    private val output by lazy { Output(KeyboardKindLink(timedKeys(probe.link(link), core), computer::profile), core) }
    private val typist by lazy {
        Typist(
            panels.typingOut(output),
            computer::profile,
            computer::saveLanguage,
            capsLock::isOn,
        ) { settingsStore.current.newLineStroke() }
    }
    private val textOutside by lazy { TextOutside(typist, composer) }
    private val outletState by lazy { ScreenValue<OutletState>(mainExecutor, OutletState.Closed) }
    /** Core thread only. */
    private val pageTyping by lazy {
        PageTyping(
            typist,
            KeysOfProfile(computer::profile),
            connected = ::isConnected,
            onTyped = { textOutside.changed(TextChange.TYPED) },
            onState = { outletState.set(it.forOutlet()) },
        )
    }
    private val caret = CaretListener { textOutside.changed(TextChange.CARET_MOVED) }
    private val panels: Panels by lazy {
        Panels(
            core,
            output,
            core,
            connected = ::isConnected,
            profile = computer::profile,
            onText = { textOutside.changed(it) },
            leave = { session.leavePanel() },
            onLit = litModifiers::set,
            onLettersLit = litLettersModifiers::set,
            onPressed = keyVibration::pressed,
        )
    }
    private val probeState by lazy { ScreenValue(mainExecutor, ProbeState.IDLE) }
    private val probeRun by lazy {
        ProbeRun(
            LayoutProbe(panels.typingOut(output), capsLock::isOn) { computer.profile().switch },
            connected = ::isConnected,
            dictating = { !typist.isIdle },
            caret = caret,
            onState = probeState::set,
        )
    }
    /** The buttons are held by the gestures and by the visible ones. Core thread only. */
    private val sharedButtons by lazy {
        SharedButtons(probe.pointer(output), probe.releasable(output))
    }
    private val barTarget by lazy { CaretButtons(sharedButtons.holder(), caret) }
    private val haptics by lazy { AndroidHaptics(this, mainExecutor) }
    private val keyVibration by lazy { KeyVibration(haptics) { settingsStore.current.keyVibration } }
    private val dictationParts by lazy {
        Dictation(
            open = { AndroidPcmSource.open(this)?.let(skin::watching) },
            assets,
            core,
            core,
            composer,
            typist,
            haptics,
            dictationStatus,
            listener = { panels.hold.letGo() },
        )
    }
    private val skin by lazy { Skin(this, { skinSettingsStore.current }) { Log.w("Skin", it) } }
    private val session: Session by lazy {
        val gestureConfig = GestureConfig()
        val motionConfig = MotionConfig()
        val acceleration = Acceleration { settingsStore.current.applyTo(motionConfig) }
        val pointer = sharedButtons.holder()
        val scroll = ScrollMotion(
            pointer,
            core,
            config = { motionConfig.scroll },
            settings = {
                val chosen = settingsStore.current.scrollSettings()
                chosen.copy(speed = computer.profile().scrollSpeed(ofComputers = chosen.speed))
            },
            hostWheel = { computer.profile().hostWheel },
        )
        val commands = CommandTable()
        val shortcuts = GestureShortcuts(
            SwipeMapping { computer.profile().os.swipeNavigates(settingsStore.current.swipeNavigates) },
            CommandKeys(output) { command ->
                val profile = computer.profile()
                commands.stroke(profile.os, command, profile.overrides)
            },
        )
        val router = PointerRouter(pointer, acceleration, scroll, haptics, shortcuts, caret)
        val gestures = GestureRecognizer(
            { settingsStore.current.applyTo(gestureConfig) },
            core,
            inertia = scroll,
            emit = router::on,
        )
        Session(gestures, sharedButtons, scroll, caret, panels.forSession)
    }

    override val settingsStore: SettingsStore by lazy {
        PreferencesSettingsStore { getSharedPreferences("settings", MODE_PRIVATE) }
    }
    override val skinSettingsStore: SkinSettingsStore by lazy {
        PreferencesSkinSettingsStore { getSharedPreferences("skin", MODE_PRIVATE) }
    }
    override val languageStore: LanguageStore by lazy {
        PreferencesLanguageStore { getSharedPreferences("language", MODE_PRIVATE) }
    }
    override val computers: Observed<List<ComputerProfile>?> get() = knownComputers
    override val pairedComputers: Refreshed<List<PairedComputer>> by lazy {
        StoredValue(core, mainExecutor, emptyList(), BondedComputers(access, bondedDevices)::paired)
    }
    override val profileEditor: ProfileEditor get() = knownComputers
    override val linkControl: LinkControl get() = link
    override val newComputerAnswers: FirstConnectAnswers by lazy {
        AnswersFromSettings(firstConnectBridge, knownComputers::refresh)
    }
    override val layoutProbe: ProbeControl by lazy { CoreProbe(core, probeState) { probeRun } }
    override val firstConnect: FirstConnect get() = firstConnectBridge
    override val status by lazy { LinkStatus(ScreenValue(mainExecutor, null)) }
    override val pairing: Pairing get() = access
    override val touch: TouchInput by lazy { skin.watching(CoreTouchInput(core, probe) { session }) }
    override val skinLook: Observed<SkinLook?> get() = skin.skinLook
    override val buttons: ButtonOut by lazy { CoreButtons(core) { barTarget } }
    override val dictation: DictationActions get() = dictationParts.input
    override val dictationStatus by lazy { DictationStatus(ScreenValue(mainExecutor, null)) }
    override val mic: MicPermission by lazy {
        MicAccess(this) { dictationStatus.show(DictationNote.MicRefused) }
    }

    override val panelActions: PanelActions get() = panels.actions
    override val lettersActions: LettersActions get() = panels.lettersActions
    override val panelInUse by lazy { PanelInUse(ScreenValue(mainExecutor, PanelId.TRACKPAD)) }
    override val panelLeaving: PanelLeaving get() = panels.leaving
    override val litModifiers by lazy { ScreenValue(mainExecutor, emptySet<PanelMod>()) }
    override val litLettersModifiers by lazy { ScreenValue(mainExecutor, 0) }
    override val computerLabels by lazy { ComputerLabels(mainExecutor, ::isConnected) }

    /** Not made before the magnifier is opened: its threads and models are its own. */
    override val magnifierParts by lazy { MagnifierParts(this) }
    override val outlet: TextOutlet by lazy { PageOutlet(core, outletState) { pageTyping } }
    override val loudLens: Intent get() = Intent(this, MagnifierActivity::class.java)

    override fun onCreate() {
        super.onCreate()
        // Made now so that the model is loaded by the first press.
        dictationParts
        registerActivityLifecycleCallbacks(
            ScreenCounter(onFirst = ::retryLink, onNone = ::hide),
        )
        registerActivityLifecycleCallbacks(LanguageWatch { languageStore.current })
    }

    override fun skinScene(look: SkinLook): SkinScene = skin.skinScene(look)

    override fun retryLink() = link.start()

    override fun inChosenLanguage(base: Context): Context = TranslatedContext(base, languageStore.current)

    /** Core thread only. */
    private fun isConnected() = computer.connectedHost != null

    private fun hide() {
        panelInUse.appHidden()
        // Both go through the core thread in this order, so the release still reaches the computer.
        // The dictation goes first: the session drops the typing, and no waiting text may follow.
        core.post {
            dictationParts.onHidden()
            session.onHidden()
        }
        link.stop()
    }
}
