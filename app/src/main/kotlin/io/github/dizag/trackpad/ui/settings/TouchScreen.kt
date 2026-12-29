package io.github.dizag.trackpad.ui.settings

import android.view.ViewGroup
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.motion.MotionConfig
import io.github.dizag.trackpad.core.settings.Settings
import io.github.dizag.trackpad.core.settings.SettingsStore

/** What the fingers do; every change is saved as it is made. */
class TouchScreen(private val store: SettingsStore) : SettingsScreen {
    override fun show(rows: ViewGroup) {
        val now = store.current
        val limits = MotionConfig()
        rows.addSpeedRow(
            R.string.cursor_speed,
            now.cursorSpeed,
            Settings().cursorSpeed,
            SpeedScale(limits.minSpeed, limits.maxSpeed),
        ) { store.save(store.current.copy(cursorSpeed = it)) }
        rows.addSpeedRow(
            R.string.cursor_acceleration,
            now.cursorAcceleration,
            Settings().cursorAcceleration,
            SpeedScale(limits.minAcceleration, limits.maxAcceleration),
        ) { store.save(store.current.copy(cursorAcceleration = it)) }
        rows.addSwitchRow(R.string.hold_drag, now.holdDrag) {
            store.save(store.current.copy(holdDrag = it))
        }
        rows.addSwitchRow(R.string.fast_drag, now.fastDrag, R.string.fast_drag_note) {
            store.save(store.current.copy(fastDrag = it))
        }
        rows.addSwitchRow(R.string.visible_buttons, now.visibleButtons) {
            store.save(store.current.copy(visibleButtons = it))
        }
        rows.addChoiceRow(
            R.string.three_fingers,
            Option(R.string.three_fingers_desktops),
            Option(R.string.three_fingers_navigate),
            now.swipeNavigates,
        ) { store.save(store.current.copy(swipeNavigates = it)) }
        rows.addSwitchRow(R.string.key_vibration, now.keyVibration) {
            store.save(store.current.copy(keyVibration = it))
        }
    }
}
