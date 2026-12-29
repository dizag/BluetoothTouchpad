package io.github.dizag.trackpad.ui

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.TextView
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.hid.LinkState

/** A temporary screen for checking the link. */
class MainActivity : Activity() {
    private val host get() = application as ScreenHost
    private val showState: (LinkState?) -> Unit = { findViewById<TextView>(R.id.state).text = describe(it) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        findViewById<View>(R.id.move_right).setOnClickListener { host.moveCursorRight() }
        findViewById<View>(R.id.new_computer).setOnClickListener { host.pairing.begin(this) }
    }

    override fun onStart() {
        super.onStart()
        host.status.observe(showState)
    }

    override fun onResume() {
        super.onResume()
        host.retryLink()
    }

    override fun onStop() {
        host.status.stopObserving(showState)
        super.onStop()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        host.retryLink()
        host.pairing.onPermissionResult(this, requestCode)
    }
}
