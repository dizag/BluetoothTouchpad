package io.github.dizag.trackpad.core.profile

import kotlinx.serialization.json.Json

/** A profile as text, for keeping it. */
object ProfileJson {
    private val json = Json {
        // A newer version of the app may have written more.
        ignoreUnknownKeys = true
        // A changed default must not change what was stored.
        encodeDefaults = true
    }

    fun encode(profile: ComputerProfile): String = json.encodeToString(profile)

    /** Null if [text] is not a whole profile with known values. */
    fun decode(text: String): ComputerProfile? = try {
        json.decodeFromString<ComputerProfile>(text)
    } catch (_: IllegalArgumentException) {
        // SerializationException is one of these.
        null
    }
}
