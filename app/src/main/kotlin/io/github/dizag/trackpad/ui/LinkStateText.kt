package io.github.dizag.trackpad.ui

import android.content.Context
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.hid.LinkState

/** The state of the link in words. */
fun Context.describe(state: LinkState?): String = when (state) {
    null -> getString(R.string.state_starting)
    LinkState.Unsupported -> getString(R.string.state_unsupported)
    LinkState.BluetoothOff -> getString(R.string.state_bluetooth_off)
    LinkState.NoPermission -> getString(R.string.state_no_permission)
    LinkState.Busy -> getString(R.string.state_busy)
    LinkState.Waiting -> getString(R.string.state_waiting)
    is LinkState.Connecting -> getString(R.string.state_connecting)
    is LinkState.Connected -> getString(R.string.state_connected, state.name)
}
