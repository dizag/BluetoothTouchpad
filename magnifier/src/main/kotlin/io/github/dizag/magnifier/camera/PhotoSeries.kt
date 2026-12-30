package io.github.dizag.magnifier.camera

import io.github.dizag.magnifier.TaskQueue

/** What a camera does for a series of photos. Every answer comes later, once, on the main thread. */
interface Lens<out P> {
    /** Null when it did not succeed. */
    fun shoot(onPhoto: (P?) -> Unit)

    /** [onDone] is told whether it worked, when the picture has got used to the new light. */
    fun light(on: Boolean, onDone: (Boolean) -> Unit)
}

/**
 * The order of photos and light: with the torch on a page is photographed with it and then without it, because shiny
 * paper reflects it. A light that was just asked for is waited for before the first photo. The torch then stays off, so
 * that it goes out once and does not blink. [onTorch] is told of each change. All of it on the thread of [main].
 */
class PhotoSeries<P : Any>(
    private val lens: Lens<P>,
    private val main: TaskQueue,
    private val onTorch: (Boolean) -> Unit,
) : PhotoSource<P> {
    private val waiting = ArrayDeque<Take<P>>()
    private var current: Take<P>? = null
    private var isLit = false
    private var isClosed = false

    /** The light was asked for and is not there yet. */
    private var isChanging = false

    /** The number of the latest change of the light; the answer to an earlier one is old. */
    private var change = 0

    override fun take(onPhotos: (List<P>) -> Unit) {
        val take = Take(onPhotos)
        if (isClosed) return give(take)
        waiting += take
        if (current == null) next()
    }

    /** Ignored during a take. */
    fun torch(on: Boolean) {
        if (!isClosed && current == null && on != isLit) light(on) { current?.let(::begin) }
    }

    /** What is not finished gives the photos it has. */
    fun close() {
        if (isClosed) return
        isClosed = true
        (listOfNotNull(current) + waiting).forEach(::give)
        current = null
        waiting.clear()
        if (isLit) tellTorch(false)
    }

    private fun next() {
        val take = waiting.removeFirstOrNull()
        current = take
        if (take != null && !isChanging) begin(take)
    }

    private fun begin(take: Take<P>) = shoot(take) { if (isLit) withoutTorch(take) else finish(take) }

    private fun withoutTorch(take: Take<P>) = light(false) { worked ->
        if (take === current) {
            if (worked) shoot(take) { finish(take) } else finish(take)
        }
    }

    private fun shoot(take: Take<P>, then: () -> Unit) = lens.shoot { photo ->
        if (take === current) {
            photo?.let { take.photos += it }
            then()
        }
    }

    private fun finish(take: Take<P>) {
        give(take)
        next()
    }

    private fun give(take: Take<P>) = main.post { take.onPhotos(take.photos) }

    /** [then] is not told if another change overtakes this one. */
    private fun light(on: Boolean, then: (Boolean) -> Unit) {
        val mine = ++change
        isChanging = true
        tellTorch(on)
        lens.light(on) { worked ->
            if (mine == change) {
                isChanging = false
                if (!worked && !isClosed) tellTorch(!on)
                then(worked)
            }
        }
    }

    private fun tellTorch(on: Boolean) {
        isLit = on
        onTorch(on)
    }

    private class Take<P>(val onPhotos: (List<P>) -> Unit) {
        val photos = mutableListOf<P>()
    }
}
