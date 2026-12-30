package io.github.dizag.trackpad.storage

import android.content.SharedPreferences

/** One value; [default] also if something of another type is stored. */
internal fun <T> SharedPreferences.stored(default: T, read: SharedPreferences.(T) -> T): T = try {
    read(default)
} catch (_: ClassCastException) {
    default
}
