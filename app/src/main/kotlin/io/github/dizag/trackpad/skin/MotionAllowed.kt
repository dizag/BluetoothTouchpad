package io.github.dizag.trackpad.skin

import android.animation.ValueAnimator
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import io.github.dizag.trackpad.ui.Observed

/** False in battery saver and when animations are switched off in the system. */
class MotionAllowed(private val context: Context) : Observed<Boolean> {
    private val observers = mutableSetOf<(Boolean) -> Unit>()
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val now = isAllowed()
            observers.forEach { it(now) }
        }
    }

    override fun observe(observer: (Boolean) -> Unit) {
        if (observers.isEmpty()) {
            context.registerReceiver(receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        }
        observers += observer
        observer(isAllowed())
    }

    override fun stopObserving(observer: (Boolean) -> Unit) {
        if (observers.remove(observer) && observers.isEmpty()) context.unregisterReceiver(receiver)
    }

    private fun isAllowed() =
        ValueAnimator.areAnimatorsEnabled() && !context.getSystemService(PowerManager::class.java).isPowerSaveMode
}
