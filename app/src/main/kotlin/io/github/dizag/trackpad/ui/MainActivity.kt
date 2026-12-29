package io.github.dizag.trackpad.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.ui.settings.SettingsActivity

/** The trackpad, with the state of the link in a thin bar under it. */
class MainActivity : Activity() {
    private val host get() = application as ScreenHost
    private val firstConnect by lazy {
        FirstConnectPrompt(this, (application as FirstConnectHost).firstConnect)
    }
    private val showState: (LinkState?) -> Unit = { findViewById<TextView>(R.id.state).text = describe(it) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        findViewById<TrackpadView>(R.id.pad).connect(host.touch)
        findViewById<View>(R.id.bar).padForBottomInsets()
        findViewById<View>(R.id.new_computer).setOnClickListener { host.pairing.begin(this) }
        findViewById<View>(R.id.open_settings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
    }

    override fun onStart() {
        super.onStart()
        host.status.observe(showState)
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
        firstConnect.stop()
        super.onStop()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        host.retryLink()
        host.pairing.onPermissionResult(this, requestCode)
    }
}
