package io.github.dizag.trackpad.skin

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import io.github.dizag.trackpad.core.Cancellable

/** Battery saver goes on or off. */
class SaverSignal(private val context: Context) : Signal {
    override fun watch(onSignal: () -> Unit): Cancellable {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = onSignal()
        }
        context.registerReceiver(receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        return object : Cancellable {
            override fun cancel() = context.unregisterReceiver(receiver)
        }
    }
}
