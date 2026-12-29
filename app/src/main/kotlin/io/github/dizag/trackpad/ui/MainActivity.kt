package io.github.dizag.trackpad.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.dictation.DictationNote
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.panel.PanelId
import io.github.dizag.trackpad.ui.panel.PanelScreen
import io.github.dizag.trackpad.ui.panel.PanelsHost
import io.github.dizag.trackpad.ui.settings.SettingsActivity
import io.github.dizag.trackpad.ui.settings.SettingsHost

/** The trackpad or a panel of keys, with the strip above or beside it and the state of the link under. */
class MainActivity : TranslatedActivity() {
    private val host get() = application as ScreenHost
    private val dictationHost get() = application as DictationHost
    private val firstConnect by lazy {
        FirstConnectPrompt(this, (application as FirstConnectHost).firstConnect)
    }
    private lateinit var panels: PanelScreen
    private val showState: (LinkState?) -> Unit = {
        findViewById<TextView>(R.id.state).text = describe(it)
        // The design has only the strip and one panel: the bar is for getting a computer.
        findViewById<View>(R.id.bar_content).visibility = if (it is LinkState.Connected) View.GONE else View.VISIBLE
    }

    private val showDictation: (DictationNote?) -> Unit = {
        findViewById<StripView>(R.id.strip).show(describe(it))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        val touch = StaleFingers(host.touch)
        val pad = findViewById<TrackpadView>(R.id.pad)
        pad.connect(touch)
        findViewById<ButtonBarView>(R.id.buttons).connect(host.buttons)
        val strip = findViewById<StripView>(R.id.strip)
        val mic = dictationHost.mic
        strip.connect(
            StripControls(dictationHost.dictation, mic::isGranted, { mic.request(this) }, ::openSettings),
        )
        val panelsHost = application as PanelsHost
        panels = PanelScreen(
            strip,
            findViewById(R.id.panels),
            findViewById(R.id.trackpad),
            findViewById(R.id.arrows),
            findViewById(R.id.numbers),
            panelsHost.panelActions,
            panelsHost.litModifiers,
            panelsHost.wordModifier,
            panelsHost.appHidden,
            touch::drop,
        )
        savedInstanceState?.getString(PANEL)?.let { panels.restore(PanelId.valueOf(it)) }
        strip.connectSettings(::openSettings)
        padForSystemBars()
        findViewById<View>(R.id.new_computer).setOnClickListener { host.pairing.begin(this) }
    }

    /** A turn of the phone makes the screen anew; the panel in use stays. */
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(PANEL, panels.shown.name)
    }

    override fun onStart() {
        super.onStart()
        host.status.observe(showState)
        dictationHost.dictationStatus.observe(showDictation)
        firstConnect.start()
        panels.start()
        showButtons()
    }

    override fun onResume() {
        super.onResume()
        host.retryLink()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) window.hideSystemBars()
    }

    override fun onStop() {
        host.status.stopObserving(showState)
        dictationHost.dictationStatus.stopObserving(showDictation)
        firstConnect.stop()
        panels.stop()
        super.onStop()
    }

    override fun onDestroy() {
        panels.close()
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        host.pairing.onActivityResult(requestCode, resultCode)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        host.retryLink()
        val canPair = host.pairing.onPermissionResult(this, requestCode)
        // No answers at all means the question was interrupted, not refused.
        if (!canPair && grantResults.isNotEmpty()) showPermissionRefused(this)
        dictationHost.mic.onPermissionResult(requestCode, grantResults)
    }

    /** Each part keeps clear of the bars and the cutout only at the sides of the screen it touches. */
    private fun padForSystemBars() {
        val beside = resources.getBoolean(R.bool.strip_at_side)
        findViewById<View>(R.id.strip).padForSystemBars(atRight = !beside, atBottom = beside)
        findViewById<View>(R.id.panels).padForSystemBars(atLeft = !beside, atTop = beside, atBottom = false)
        findViewById<View>(R.id.bar).padForSystemBars(atLeft = !beside, atTop = false)
    }

    private fun showButtons() {
        val wanted = (application as SettingsHost).settingsStore.current.visibleButtons
        findViewById<View>(R.id.buttons).visibility = if (wanted) View.VISIBLE else View.GONE
    }

    // A second request while the settings open does not open them twice.
    private fun openSettings() = startActivity(
        Intent(this, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
    )

    private companion object {
        const val PANEL = "panel"
    }
}
