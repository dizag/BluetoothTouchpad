package io.github.dizag.trackpad.ui.settings

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * The steps of a slider over speeds from [min] to [max]. Equal steps multiply the speed by equal
 * amounts, so the middle is the geometric mean of the ends.
 */
class SpeedScale(private val min: Float, private val max: Float) {
    /** The last step; the first is 0. */
    // Few enough that at speeds of 0.25 and up no two steps are written alike.
    val steps = 64

    fun speedAt(step: Int): Float = (min * (max / min).toDouble().pow(step.toDouble() / steps)).toFloat()

    fun stepOf(speed: Float): Int =
        (steps * ln((speed / min).toDouble()) / ln((max / min).toDouble())).roundToInt().coerceIn(0, steps)
}

/** A speed as it is shown: „1,0×“. */
fun speedText(speed: Float): String {
    val symbols = DecimalFormatSymbols(Locale.ROOT).apply { decimalSeparator = ',' }
    return DecimalFormat("0.0#", symbols).format(speed.toDouble()) + "×"
}
