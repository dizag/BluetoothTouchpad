package io.github.dizag.trackpad.audio

/** An open microphone that gives 16-bit samples. It is used from one thread. */
interface PcmSource {
    /** Waits for sound and puts it into [buffer]. How many samples came; 0 or less is an error. */
    fun read(buffer: ShortArray): Int

    /** Frees the microphone. */
    fun close()
}
