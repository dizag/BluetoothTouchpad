package io.github.dizag.magnifier.voice

import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper

/** Asks for the sound of the phone for as long as something is read. */
class PhoneAudioFocus(private val manager: AudioManager) : AudioFocus {
    private val mainThread = Handler(Looper.getMainLooper())
    private var held: AudioFocusRequest? = null

    override fun take(onLost: () -> Unit): Boolean {
        lateinit var request: AudioFocusRequest
        request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(SPEECH_SOUND)
            .setOnAudioFocusChangeListener({ if (it in LOSSES && held === request) onLost() }, mainThread)
            .build()
        if (manager.requestAudioFocus(request) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return false
        held = request
        return true
    }

    override fun giveBack() {
        held?.let(manager::abandonAudioFocusRequest)
        held = null
    }

    private companion object {
        /** Not when it is enough to be quieter: a short signal of the phone must not end the reading. */
        val LOSSES = setOf(AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
    }
}
