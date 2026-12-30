package io.github.dizag.magnifier.ocr

import io.github.dizag.magnifier.Answer
import io.github.dizag.magnifier.LoadedOnce
import io.github.dizag.magnifier.TaskQueue
import io.github.dizag.magnifier.camera.PhotoSource
import io.github.dizag.magnifier.core.ocr.PageRecogniser
import io.github.dizag.magnifier.core.ocr.Picture
import io.github.dizag.magnifier.core.reading.PageReader
import io.github.dizag.magnifier.core.reading.PageResult

/**
 * Photographs a page and recognises it. It is used on the main thread. Once there are photos the [camera] is not needed
 * any more, so letting it go does not end the recognition. [onPhoto] gets the first photo, to be shown at once.
 */
class CameraPageReader<P>(
    private val camera: PhotoSource<P>,
    private val models: LoadedOnce<PageRecogniser>,
    private val main: TaskQueue,
    private val toPicture: (P) -> Picture,
    private val onPhoto: (P) -> Unit,
) : PageReader {
    private var current: Reading? = null

    /** A page still being read is given up. */
    override fun read(onResult: (PageResult) -> Unit) {
        cancel()
        val reading = Reading(onResult)
        current = reading
        camera.take { photos -> if (reading.isWanted) recognise(photos, reading) }
    }

    override fun cancel() {
        current?.isWanted = false
        current = null
    }

    private fun recognise(photos: List<P>, reading: Reading) {
        if (photos.isEmpty()) return reading.give(PageResult.NoPhoto)
        onPhoto(photos.first())
        models.ask({ recogniser -> recogniser.readTo(reading, photos) }) { answer ->
            when (answer) {
                is Answer.Ready -> Unit
                Answer.NotLoaded -> reading.give(PageResult.NoModel)
                Answer.Failed -> reading.give(PageResult.Failed)
            }
        }
    }

    /** On the worker. The photos are not even copied for a page that is given up. */
    private fun PageRecogniser.readTo(reading: Reading, photos: List<P>) {
        if (!reading.isWanted) return
        read(photos.map(toPicture), { reading.isWanted }) { lines, last ->
            main.post { reading.give(PageResult.Part(lines, last)) }
        }
    }

    /** One read. The worker looks at [isWanted], and only the main thread changes it. */
    private class Reading(private val onResult: (PageResult) -> Unit) {
        @Volatile
        var isWanted = true

        fun give(result: PageResult) {
            if (isWanted) onResult(result)
        }
    }
}
