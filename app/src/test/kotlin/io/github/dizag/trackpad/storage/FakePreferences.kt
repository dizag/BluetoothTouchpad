package io.github.dizag.trackpad.storage

import android.content.SharedPreferences

/** The few calls the stores make, over a map. */
internal class FakePreferences : SharedPreferences {
    val values = mutableMapOf<String, Any>()
    var reads = 0

    override fun getFloat(key: String, defValue: Float): Float {
        reads++
        return values[key]?.let { it as Float } ?: defValue
    }

    override fun getBoolean(key: String, defValue: Boolean): Boolean =
        values[key]?.let { it as Boolean } ?: defValue

    override fun getString(key: String, defValue: String?): String? =
        values[key]?.let { it as String } ?: defValue

    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private val pending = mutableMapOf<String, Any>()

        override fun putFloat(key: String, value: Float) = apply { pending[key] = value }

        override fun putBoolean(key: String, value: Boolean) = apply { pending[key] = value }

        override fun putString(key: String, value: String?) = apply { pending[key] = value!! }

        override fun apply() {
            values.putAll(pending)
        }

        override fun commit(): Boolean = unused()
        override fun putStringSet(key: String, values: MutableSet<String>?): SharedPreferences.Editor = unused()
        override fun putInt(key: String, value: Int): SharedPreferences.Editor = unused()
        override fun putLong(key: String, value: Long): SharedPreferences.Editor = unused()
        override fun remove(key: String): SharedPreferences.Editor = unused()
        override fun clear(): SharedPreferences.Editor = unused()
    }

    override fun getAll(): MutableMap<String, *> = unused()
    override fun getStringSet(key: String, defValues: MutableSet<String>?): MutableSet<String> = unused()
    override fun getInt(key: String, defValue: Int): Int = unused()
    override fun getLong(key: String, defValue: Long): Long = unused()
    override fun contains(key: String): Boolean = unused()
    override fun registerOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener,
    ) = unused()

    override fun unregisterOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener,
    ) = unused()
}

private fun unused(): Nothing = error("The stores do not call this")
