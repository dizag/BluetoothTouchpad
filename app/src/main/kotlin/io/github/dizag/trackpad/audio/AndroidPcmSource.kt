package io.github.dizag.trackpad.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import io.github.dizag.trackpad.core.dictation.SAMPLE_RATE

/** The microphone of the phone: 16 kHz, mono. */
class AndroidPcmSource private constructor(private val record: AudioRecord) : PcmSource {
    override fun read(buffer: ShortArray): Int = record.read(buffer, 0, buffer.size)

    override fun close() = record.release()

    companion object {
        /** Half a second of room at two bytes a sample, so a busy phone does not drop sound. */
        private const val BUFFER_BYTES = SAMPLE_RATE

        /** Null without the permission or when the microphone does not start. */
        fun open(context: Context): AndroidPcmSource? {
            val permission = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            if (permission != PackageManager.PERMISSION_GRANTED) return null
            val smallest = AudioRecord.getMinBufferSize(
                SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
            )
            if (smallest <= 0) return null
            val record = AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                maxOf(smallest, BUFFER_BYTES),
            )
            var recording = false
            try {
                if (record.state == AudioRecord.STATE_INITIALIZED) record.startRecording()
                recording = record.recordingState == AudioRecord.RECORDSTATE_RECORDING
            } finally {
                if (!recording) record.release()
            }
            return if (recording) AndroidPcmSource(record) else null
        }
    }
}
