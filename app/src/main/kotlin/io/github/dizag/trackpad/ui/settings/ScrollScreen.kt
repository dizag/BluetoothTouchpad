package io.github.dizag.trackpad.ui.settings

import android.view.ViewGroup
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.motion.ScrollConfig
import io.github.dizag.trackpad.core.settings.Settings
import io.github.dizag.trackpad.core.settings.SettingsStore

/** How two fingers scroll; every change is saved as it is made. */
class ScrollScreen(private val store: SettingsStore) : SettingsScreen {
    override fun show(rows: ViewGroup) {
        val now = store.current
        val limits = ScrollConfig()
        rows.addSpeedRow(
            R.string.scroll_speed,
            now.scrollSpeed,
            Settings().scrollSpeed,
            SpeedScale(limits.minSpeed, limits.maxSpeed),
        ) { store.save(store.current.copy(scrollSpeed = it)) }
        rows.addSwitchRow(R.string.scroll_inertia, now.scrollInertia) {
            store.save(store.current.copy(scrollInertia = it))
        }
        rows.addSwitchRow(R.string.scroll_invert, now.scrollInvert) {
            store.save(store.current.copy(scrollInvert = it))
        }
    }
}
