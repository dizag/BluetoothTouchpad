package io.github.dizag.trackpad.bluetooth

import android.content.Context
import io.github.dizag.trackpad.core.hid.HostId

/** The last computer, in the app's private preferences. */
class PreferencesHostMemory(context: Context) : HostMemory {
    private val preferences by lazy { context.getSharedPreferences(FILE, Context.MODE_PRIVATE) }

    override fun recall(): HostId? = preferences.getString(ADDRESS, null)?.let(::HostId)

    override fun remember(host: HostId) {
        preferences.edit().putString(ADDRESS, host.address).apply()
    }

    private companion object {
        const val FILE = "link"
        const val ADDRESS = "last_host"
    }
}
