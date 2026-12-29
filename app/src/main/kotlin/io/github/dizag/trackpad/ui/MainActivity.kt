package io.github.dizag.trackpad.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.ui.settings.SettingsActivity

/** The trackpad, with the dictation strip above it and the state of the link under it. */
class MainActivity : Activity() {
    private val host get() = application as ScreenHost
    private val dictationHost get() = application as DictationHost
    private val firstConnect by lazy {
        FirstConnectPrompt(this, (application as FirstConnectHost).firstConnect)
    }
    private val showState: (LinkState?) -> Unit = { findViewById<TextView>(R.id.state).text = describe(it) }

    private val showDictation: (String) -> Unit = { findViewById<StripView>(R.id.strip).show(it) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        findViewById<TrackpadView>(R.id.pad).connect(host.touch)
        findViewById<StripView>(R.id.strip).apply {
            padForTopInsets()
            connect(StripControls(this@MainActivity, dictationHost.dictation, dictationHost.mic, ::openSettings))
        }
        findViewById<View>(R.id.bar).padForBottomInsets()
        findViewById<View>(R.id.new_computer).setOnClickListener { host.pairing.begin(this) }
        findViewById<View>(R.id.open_settings).setOnClickListener { openSettings() }
    }

    override fun onStart() {
        super.onStart()
        host.status.observe(showState)
        dictationHost.dictationStatus.observe(showDictation)
        firstConnect.start()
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
        super.onStop()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        host.retryLink()
        host.pairing.onPermissionResult(this, requestCode)
        dictationHost.mic.onPermissionResult(requestCode, grantResults)
    }

    private fun openSettings() = startActivity(Intent(this, SettingsActivity::class.java))
}
