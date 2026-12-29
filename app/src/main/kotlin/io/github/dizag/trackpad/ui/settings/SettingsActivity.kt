package io.github.dizag.trackpad.ui.settings

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.ui.padForSystemBars

/** The list of the settings screens, or with [EXTRA_SCREEN] one of them. */
class SettingsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        findViewById<View>(R.id.settings).padForSystemBars()

        val asked = intent.getStringExtra(EXTRA_SCREEN)
        val entry = settingsEntries.find { it.key == asked }
        val title = entry?.title ?: R.string.settings
        setTitle(title)
        findViewById<TextView>(R.id.settings_title).setText(title)
        val rows = findViewById<ViewGroup>(R.id.rows)
        if (entry == null) {
            settingsEntries.forEach { rows.addLinkRow(it.title) { open(it) } }
        } else {
            entry.create(application as SettingsHost).show(rows)
        }
    }

    private fun open(entry: SettingsEntry) = startActivity(
        Intent(this, SettingsActivity::class.java).putExtra(EXTRA_SCREEN, entry.key),
    )

    companion object {
        const val EXTRA_SCREEN = "screen"
    }
}
