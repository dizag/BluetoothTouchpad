package io.github.dizag.magnifier.voice

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import io.github.dizag.magnifier.core.voice.SoundShape

/** How the phone treats the sound of a voice of the app. */
internal val SPEECH_SOUND: AudioAttributes = AudioAttributes.Builder()
    .setUsage(AudioAttributes.USAGE_MEDIA)
    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
    .build()

/** The loudspeaker or the headphones, through a new track for each piece. */
class TrackSink : SoundSink {
    override fun play(samples: FloatArray, isWanted: () -> Boolean) {
        val track = newTrack()
        try {
            track.play()
            val isWhole = write(samples, track, isWanted) &&
                // The write returns when the buffer takes the last of it, so all before it has left the buffer.
                write(FloatArray(track.bufferSizeInFrames), track, isWanted)
            if (!isWhole) {
                track.pause()
                track.flush()
            }
        } finally {
            track.release()
        }
    }

    /** In short blocks, so that silence comes soon after it is asked for. False when the rest is not wanted. */
    private fun write(samples: FloatArray, track: AudioTrack, isWanted: () -> Boolean): Boolean {
        var at = 0
        while (at < samples.size) {
            if (!isWanted()) return false
            val written = track.write(samples, at, minOf(BLOCK, samples.size - at), AudioTrack.WRITE_BLOCKING)
            check(written > 0) { "The track takes no sound" }
            at += written
        }
        return isWanted()
    }

    private fun newTrack(): AudioTrack {
        val least = AudioTrack.getMinBufferSize(SoundShape.RATE, CHANNELS, ENCODING)
        return AudioTrack.Builder()
            .setAudioAttributes(SPEECH_SOUND)
            .setAudioFormat(
                AudioFormat.Builder().setSampleRate(SoundShape.RATE).setChannelMask(CHANNELS).setEncoding(ENCODING)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(maxOf(least, BUFFER * Float.SIZE_BYTES))
            .build()
    }

    private companion object {
        const val CHANNELS = AudioFormat.CHANNEL_OUT_MONO
        const val ENCODING = AudioFormat.ENCODING_PCM_FLOAT

        /** 20 ms. */
        const val BLOCK = SoundShape.RATE / 50

        /** 200 ms, so that a busy phone does not break the sound. */
        const val BUFFER = SoundShape.RATE / 5
    }
}
