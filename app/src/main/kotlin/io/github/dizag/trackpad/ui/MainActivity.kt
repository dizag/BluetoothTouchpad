package io.github.dizag.trackpad.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.skin.SkinHost
import io.github.dizag.trackpad.skin.SkinSurface
import io.github.dizag.trackpad.ui.panel.KeyGridView
import io.github.dizag.trackpad.ui.panel.MouseButtonsPanel
import io.github.dizag.trackpad.ui.panel.PanelScreen
import io.github.dizag.trackpad.ui.panel.PanelViews
import io.github.dizag.trackpad.ui.panel.PanelsHost
import io.github.dizag.trackpad.ui.settings.SettingsActivity
import io.github.dizag.trackpad.ui.settings.SettingsHost

/** The trackpad or a panel of keys, with the strip above or beside it and the state of the link under. */
class MainActivity : PairingActivity() {
    private val host get() = application as ScreenHost
    private val dictationHost get() = application as DictationHost
    private val skinHost get() = application as SkinHost
    private val firstConnect by lazy {
        FirstConnectPrompt(this, (application as FirstConnectHost).firstConnect)
    }
    private lateinit var panels: PanelScreen
    private val watching = Watching()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        val touch = StaleFingers(host.touch)
        val pad = findViewById<TrackpadView>(R.id.pad)
        pad.connect(touch)
        MouseButtonsPanel(findViewById<KeyGridView>(R.id.buttons), ::getString, host.buttons)
        val strip = findViewById<StripView>(R.id.strip)
        val mic = dictationHost.mic
        strip.connect(
            StripControls(dictationHost.dictation, mic::isGranted, { mic.request(this) }, ::openSettings),
            ::isChangingConfigurations,
        )
        val panelViews = PanelViews(
            findViewById(R.id.panels),
            findViewById(R.id.trackpad),
            findViewById(R.id.arrows),
            findViewById(R.id.numbers),
            findViewById(R.id.letters),
            findViewById(R.id.turn_note),
        )
        panels = PanelScreen(
            findViewById(R.id.panel_buttons),
            panelViews,
            application as PanelsHost,
            ::setRequestedOrientation,
            touch::drop,
        )
        findViewById<View>(R.id.settings_button).setOnClickListener { openSettings() }
        findViewById<View>(R.id.loudlens_button).setOnClickListener { openOnce(host.loudLens) }
        watching.add(host.status, ::showState)
        watching.add(dictationHost.dictationStatus) { strip.show(describe(it)) }
        val skin = findViewById<SkinSurface>(R.id.skin)
        watching.add(skinHost.skinLook) { skin.show(it?.let(skinHost::skinScene)) }
        padForSystemBars()
        findViewById<View>(R.id.new_computer).setOnClickListener { host.pairing.begin(this) }
    }

    override fun onStart() {
        super.onStart()
        watching.start()
        firstConnect.start()
        panels.start()
        showButtons()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) window.hideSystemBars()
    }

    override fun onStop() {
        watching.stop()
        firstConnect.stop()
        panels.stop()
        super.onStop()
    }

    override fun onDestroy() {
        panels.close()
        super.onDestroy()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        dictationHost.mic.onPermissionResult(requestCode, grantResults)
    }

    /** Each part keeps clear of the bars and the cutout only at the sides of the screen it touches. */
    private fun padForSystemBars() {
        val beside = resources.getBoolean(R.bool.strip_at_side)
        findViewById<View>(R.id.strip).padForSystemBars(atRight = !beside, atBottom = beside)
        findViewById<View>(R.id.panels).padForSystemBars(atLeft = !beside, atTop = beside, atBottom = false)
        findViewById<View>(R.id.bar).padForSystemBars(atLeft = !beside, atTop = false, atBottom = beside)
        // Only an upright screen has it.
        findViewById<View?>(R.id.bottom_row)?.padForSystemBars(atTop = false)
    }

    private fun showState(state: LinkState?) {
        findViewById<TextView>(R.id.state).text = describe(state)
        // The design has only the strip and one panel: the bar is for getting a computer.
        findViewById<View>(R.id.bar_content).visibility = if (state is LinkState.Connected) View.GONE else View.VISIBLE
    }

    private fun showButtons() {
        val wanted = (application as SettingsHost).settingsStore.current.visibleButtons
        findViewById<View>(R.id.buttons).visibility = if (wanted) View.VISIBLE else View.GONE
    }

    private fun openSettings() = openOnce(Intent(this, SettingsActivity::class.java))

    /** A second request while the screen opens does not open it twice. */
    private fun openOnce(screen: Intent) = startActivity(screen.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP))
}
