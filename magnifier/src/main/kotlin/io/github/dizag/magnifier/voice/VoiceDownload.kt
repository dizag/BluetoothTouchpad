package io.github.dizag.magnifier.voice

import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech

/** The way to a missing voice: the engine's own list of voices, or else the settings of the phone. */
class VoiceDownload(private val context: Context) {
    /** Null when nothing can open. */
    fun intent(): Intent? =
        SCREENS.map { Intent(it) }.firstOrNull { it.resolveActivity(context.packageManager) != null }

    private companion object {
        val SCREENS = listOf(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA, "com.android.settings.TTS_SETTINGS")
    }
}
