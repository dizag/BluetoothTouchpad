package io.github.dizag.trackpad.ui.settings

import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.SeekBar
import android.widget.TextView
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.motion.MotionConfig
import io.github.dizag.trackpad.core.settings.Settings
import io.github.dizag.trackpad.ui.padForSystemBars

/** The settings; every change is saved as it is made. */
class SettingsActivity : Activity() {
    private val store get() = (application as SettingsHost).settingsStore
    private val scale = MotionConfig().let { SpeedScale(it.minSpeed, it.maxSpeed) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        findViewById<View>(R.id.settings).padForSystemBars()

        val slider = findViewById<SeekBar>(R.id.speed)
        slider.max = scale.steps
        slider.progress = scale.stepOf(store.current.cursorSpeed)
        show(slider, store.current.cursorSpeed)
        slider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                val speed = scale.speedAt(progress)
                store.save(store.current.copy(cursorSpeed = speed))
                show(bar, speed)
            }

            override fun onStartTrackingTouch(bar: SeekBar) = Unit

            override fun onStopTrackingTouch(bar: SeekBar) = Unit
        })
        findViewById<View>(R.id.speed_reset).setOnClickListener {
            slider.progress = scale.stepOf(Settings().cursorSpeed)
        }
    }

    /** The value beside the slider, and the same value for a screen reader. */
    private fun show(slider: SeekBar, speed: Float) {
        val value = speedText(speed)
        findViewById<TextView>(R.id.speed_value).text = value
        val name = getString(R.string.cursor_speed)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            slider.contentDescription = name
            slider.stateDescription = value
        } else {
            // Without a separate state the value is part of the name.
            slider.contentDescription = "$name, $value"
        }
    }
}
