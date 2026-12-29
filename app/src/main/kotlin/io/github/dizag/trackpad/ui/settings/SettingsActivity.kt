package io.github.dizag.trackpad.ui.settings

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.ui.TranslatedActivity
import io.github.dizag.trackpad.ui.padForSystemBars
import io.github.dizag.trackpad.ui.showPermissionRefused

/** The list of the settings screens, or with [EXTRA_SCREEN] one of them. */
class SettingsActivity : TranslatedActivity(), SettingsNavigation {
    private val host get() = application as SettingsHost
    private var live: LiveScreen? = null

    /** A screen is on its way over this one. */
    private var opening = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        findViewById<View>(R.id.settings).padForSystemBars()

        val asked = intent.getStringExtra(EXTRA_SCREEN)
        val entry = settingsEntries.find { it.key == asked }
        rename(getString(entry?.title ?: R.string.settings))
        val rows = findViewById<ViewGroup>(R.id.rows)
        if (entry == null) {
            settingsEntries.filter { it.listed }.forEach { rows.addLinkRow(it.title) { open(it.key) } }
        } else {
            val computer = intent.getStringExtra(EXTRA_COMPUTER)?.let(::HostId)
            val screen = entry.create(host, SettingsRequest(computer, this))
            screen.show(rows)
            live = screen as? LiveScreen
        }
    }

    override fun onStart() {
        super.onStart()
        live?.start()
    }

    // The permission may have been given in the phone's settings in the meantime.
    override fun onResume() {
        super.onResume()
        opening = false
        host.retryLink()
    }

    override fun onStop() {
        live?.stop()
        super.onStop()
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
    }

    override fun openComputer(id: HostId) = open(COMPUTER_SCREEN, id)

    override fun pair() = host.pairing.begin(this)

    override fun rename(title: CharSequence) {
        setTitle(title)
        findViewById<TextView>(R.id.settings_title).text = title
    }

    override fun languageChanged() = recreate()

    override fun close() = finish()

    // A second tap on a row, before its screen covers this one, opens nothing more.
    private fun open(key: String, computer: HostId? = null) {
        if (opening) return
        opening = true
        startActivity(
            Intent(this, SettingsActivity::class.java)
                .putExtra(EXTRA_SCREEN, key)
                .putExtra(EXTRA_COMPUTER, computer?.address),
        )
    }

    companion object {
        const val EXTRA_SCREEN = "screen"
        const val EXTRA_COMPUTER = "computer"
    }
}
