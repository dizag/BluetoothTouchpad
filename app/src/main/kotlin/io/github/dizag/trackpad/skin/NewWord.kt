package io.github.dizag.trackpad.skin

/** Finds where a new word starts, by the loudness only. */
class NewWord(private val config: SkinConfig) {
    /** The loudness that a new word has to stand out from. */
    private var usual = 0f

    /** The first word need not wait. */
    private var sinceLast = config.turnPause

    /** The last word still stands out, so what is heard is part of it. */
    private var inWord = false

    /** True when a word starts. [level] is the loudness, 0..1. */
    fun step(level: Float, seconds: Float): Boolean {
        usual = ease(usual, level, config.usualRate, seconds)
        sinceLast += seconds
        val standsOut = level - usual > config.wordJump
        val starts = standsOut && !inWord && sinceLast >= config.turnPause
        if (starts) {
            sinceLast = 0f
            inWord = true
        } else if (!standsOut) {
            inWord = false
        }
        return starts
    }
}
