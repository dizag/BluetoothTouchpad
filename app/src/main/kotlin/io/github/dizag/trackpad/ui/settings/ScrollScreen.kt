package io.github.dizag.trackpad.ui.settings

import io.github.dizag.shared.Observed
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.motion.ScrollConfig
import io.github.dizag.trackpad.core.motion.ScrollSettings
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.ProfileEditor
import io.github.dizag.trackpad.core.profile.hasOwnScrollSpeed
import io.github.dizag.trackpad.core.settings.Settings
import io.github.dizag.trackpad.core.settings.SettingsStore
import io.github.dizag.trackpad.ui.connectedProfile

/**
 * How two fingers scroll, on every computer and on the connected one; every change is saved as it
 * is made.
 */
class ScrollScreen(
    private val store: SettingsStore,
    status: Observed<LinkState?>,
    computers: Observed<List<ComputerProfile>?>,
    private val editor: ProfileEditor,
) : LiveScreen() {
    private var state: LinkState? = null
    private var known: List<ComputerProfile>? = null
    private var shown: ComputerProfile? = null
    private val speeds = ScrollConfig().let { SpeedScale(it.minSpeed, it.maxSpeed) }

    init {
        watch(status) {
            state = it
            update()
        }
        watch(computers) {
            known = it
            update()
        }
    }

    /** Only another profile draws again, whatever its speed: a finger may be on the slider. */
    private fun update() {
        val now = connectedProfile(state, known)
        val same = now == shown?.copy(televisionScrollSpeed = now?.televisionScrollSpeed ?: 0f)
        if (same && rows.childCount > 0) return
        shown = now
        rows.removeAllViews()
        addForAll()
        now?.let(::addForConnected)
    }

    private fun addForAll() {
        val now = store.current
        rows.addSpeedRow(
            R.string.scroll_speed,
            now.scrollSpeed,
            Settings().scrollSpeed,
            speeds,
        ) { store.save(store.current.copy(scrollSpeed = it)) }
        rows.addSwitchRow(R.string.scroll_inertia, now.scrollInertia) {
            store.save(store.current.copy(scrollInertia = it))
        }
        rows.addSwitchRow(R.string.scroll_invert, now.scrollInvert) {
            store.save(store.current.copy(scrollInvert = it))
        }
    }

    private fun addForConnected(computer: ComputerProfile) {
        rows.addWheelKind(computer) { finer -> editor.edit(computer.id) { it.copy(finerWheel = finer) } }
        if (computer.hasOwnScrollSpeed) addTelevisionSpeed(computer)
    }

    private fun addTelevisionSpeed(television: ComputerProfile) = rows.addSpeedRow(
        R.string.television_scroll_speed,
        television.televisionScrollSpeed,
        ScrollSettings().speed,
        speeds,
    ) { speed -> editor.edit(television.id) { it.copy(televisionScrollSpeed = speed) } }
}
