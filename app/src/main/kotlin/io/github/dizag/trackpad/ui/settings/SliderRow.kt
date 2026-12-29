package io.github.dizag.trackpad.ui.settings

import android.os.Build
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import io.github.dizag.trackpad.R

/** A speed on a slider of [scale], with its value and a way back to [default]. */
fun ViewGroup.addSpeedRow(
    name: Int,
    speed: Float,
    default: Float,
    scale: SpeedScale,
    onChange: (Float) -> Unit,
) {
    val row = LayoutInflater.from(context).inflate(R.layout.row_speed, this, false)
    row.findViewById<TextView>(R.id.speed_name).setText(name)
    val slider = row.findViewById<SeekBar>(R.id.speed)
    val locale = resources.configuration.locales[0]
    fun show(value: Float) = row.showSpeed(slider, context.getString(name), speedText(value, locale))

    slider.isSaveEnabled = false
    slider.max = scale.steps
    slider.progress = scale.stepOf(speed)
    show(speed)
    slider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
            val chosen = scale.speedAt(progress)
            onChange(chosen)
            show(chosen)
        }

        override fun onStartTrackingTouch(bar: SeekBar) = Unit

        override fun onStopTrackingTouch(bar: SeekBar) = Unit
    })
    val reset = row.findViewById<Button>(R.id.speed_reset)
    reset.text = context.getString(R.string.speed_reset, speedText(default, locale))
    reset.setOnClickListener {
        slider.progress = scale.stepOf(default)
        // The step only comes close to it, and the slider may have been there already.
        onChange(default)
        show(default)
    }
    addView(row)
}

/** The value beside the slider, and the same value for a screen reader. */
private fun View.showSpeed(slider: SeekBar, name: String, value: String) {
    findViewById<TextView>(R.id.speed_value).text = value
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        slider.contentDescription = name
        slider.stateDescription = value
    } else {
        // Without a separate state the value is part of the name.
        slider.contentDescription = "$name, $value"
    }
}
