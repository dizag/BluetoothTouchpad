package io.github.dizag.trackpad.skin

import io.github.dizag.trackpad.core.gesture.Finger

/** More than fingers on two hands: some of them may still be fading. */
private const val MOST = 16

/**
 * How strongly each finger presses: more and more once it is down, and less and less after it, where
 * it last was. Allocates nothing, as it runs for every frame. A finger too many is left out.
 */
class Presses(private val config: SkinConfig) {
    var size = 0
        private set

    private val ids = IntArray(MOST)
    private val x = FloatArray(MOST)
    private val y = FloatArray(MOST)
    private val down = BooleanArray(MOST)
    private val force = FloatArray(MOST)

    fun x(press: Int): Float = x[press]

    fun y(press: Int): Float = y[press]

    /** 0..1, never 0 after a [step]. */
    fun force(press: Int): Float = force[press]

    /** Every finger that is down now. */
    fun touch(fingers: List<Finger>) {
        down.fill(false)
        for (i in fingers.indices) put(fingers[i])
    }

    /** True while a press still changes. */
    fun step(seconds: Float): Boolean {
        val left = wayLeft(config.pressRate, seconds)
        var changing = false
        var kept = 0
        for (i in 0 until size) {
            val target = if (down[i]) 1f else 0f
            force[i] = settle(force[i], target, left, config.restPress)
            if (force[i] != target) changing = true
            if (force[i] > 0f) move(i, kept++)
        }
        size = kept
        return changing
    }

    private fun put(finger: Finger) {
        var place = 0
        while (place < size && ids[place] != finger.id) place++
        if (place == MOST) return
        if (place == size) {
            ids[place] = finger.id
            force[place] = 0f
            size++
        }
        x[place] = finger.x
        y[place] = finger.y
        down[place] = true
    }

    private fun move(from: Int, to: Int) {
        ids[to] = ids[from]
        x[to] = x[from]
        y[to] = y[from]
        down[to] = down[from]
        force[to] = force[from]
    }
}
