package io.github.dizag.magnifier.ocr

import io.github.dizag.magnifier.LoadedOnce
import io.github.dizag.magnifier.ManualQueue
import io.github.dizag.magnifier.camera.PhotoSource
import io.github.dizag.magnifier.core.ocr.CtcDecoder
import io.github.dizag.magnifier.core.ocr.LineReader
import io.github.dizag.magnifier.core.ocr.Network
import io.github.dizag.magnifier.core.ocr.PageRecogniser
import io.github.dizag.magnifier.core.ocr.Parallel
import io.github.dizag.magnifier.core.ocr.Picture
import io.github.dizag.magnifier.core.ocr.Tensor
import io.github.dizag.magnifier.core.reading.PageResult
import io.github.dizag.magnifier.core.reading.PageResult.Failed
import io.github.dizag.magnifier.core.reading.PageResult.NoModel
import io.github.dizag.magnifier.core.reading.PageResult.NoPhoto
import io.github.dizag.magnifier.core.reading.PageResult.Part
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A photo is the number of the lines printed on it. */
class CameraPageReaderTest {
    private val worker = ManualQueue()
    private val main = ManualQueue()
    private val camera = FakeCamera()
    private val shown = mutableListOf<Int>()
    private val made = mutableListOf<Int>()
    private val results = mutableListOf<PageResult>()

    /** What happens while the lines are being found. */
    private var duringDetection = {}

    private val detection = Network { input ->
        duringDetection()
        val (_, _, height, width) = input.shape
        Tensor(listOf(1, 1, height, width), FloatArray(width * height) { if (input.values[it] < 0f) 0.9f else 0f })
    }
    private var strips = 0
    private val letters = Network { strips++; Tensor(listOf(1, 1, 3), floatArrayOf(0f, 0.9f, 0f)) }
    private val lines = LineReader(letters, CtcDecoder(listOf("сол")))

    private fun reader(load: () -> PageRecogniser = { PageRecogniser(detection, lines, { lines }, InOrder) }) =
        CameraPageReader(
            camera,
            LoadedOnce(load, worker, main, "Recognition") {},
            main,
            toPicture = { made += it; page(it) },
            onPhoto = { shown += it },
        )

    private fun page(lines: Int): Picture {
        val pixels = IntArray(SIDE * SIDE) { index ->
            val x = index % SIDE
            val y = index / SIDE
            val onLine = y / 60 < lines && y % 60 in 30..45 && x in 100..540
            if (onLine) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        }
        return Picture(SIDE, SIDE, pixels)
    }

    private val sizes get() = results.map { (it as Part).lines.size to it.last }

    private fun runAll() {
        worker.runAll()
        main.runAll()
    }

    @Test
    fun noPhotoIsSaid() {
        reader().read { results += it }
        camera.give()
        runAll()
        assertEquals(listOf<PageResult>(NoPhoto), results)
        assertEquals(emptyList(), shown)
    }

    @Test
    fun thePhotoIsShownBeforeItIsRead() {
        reader().read { results += it }
        camera.give(3, 2)
        assertEquals(listOf(3), shown)
        assertEquals(emptyList(), made) // not on the thread of the screen
    }

    @Test
    fun partsComeInOrderOnMain() {
        reader().read { results += it }
        camera.give(10)
        worker.runAll()
        assertEquals(emptyList(), results)
        main.runAll()
        assertEquals(listOf(3 to false, 6 to false, 1 to true), sizes)
        assertEquals("сол", (results.first() as Part).lines.first().text)
    }

    @Test
    fun allPhotosAreGivenToTheRecognition() {
        reader().read { results += it }
        camera.give(0, 2) // the first has nothing to read, as when the torch is reflected
        runAll()
        assertEquals(listOf(0, 2), made)
        assertEquals(listOf(2 to true), sizes)
    }

    @Test
    fun aMissingModelAndAFailureAreToldApart() {
        reader { error("no file") }.read { results += it }
        camera.give(1)
        runAll()
        duringDetection = { throw OutOfMemoryError() }
        reader().read { results += it }
        camera.give(1)
        runAll()
        assertEquals(listOf<PageResult>(NoModel, Failed), results)
    }

    @Test
    fun cancelledBeforeThePhotoNothingIsDone() {
        val reader = reader()
        reader.read { results += it }
        reader.cancel()
        camera.give(3)
        runAll()
        assertEquals(emptyList(), shown + made)
        assertEquals(emptyList(), results)
    }

    @Test
    fun cancelledWhileWaitingForTheWorkerNothingIsDone() {
        val reader = reader()
        reader.read { results += it }
        camera.give(3)
        reader.cancel()
        runAll()
        assertEquals(emptyList(), made)
        assertEquals(emptyList(), results)
    }

    @Test
    fun cancelStopsTheWork() {
        val reader = reader()
        reader.read { results += it }
        camera.give(3)
        duringDetection = { reader.cancel() }
        runAll()
        assertEquals(0, strips)
        assertEquals(emptyList(), results)
    }

    @Test
    fun resultsOnTheirWayDoNotArriveAfterCancel() {
        val reader = reader()
        reader.read { results += it }
        camera.give(10)
        worker.runAll()
        reader.cancel()
        main.runAll()
        assertEquals(emptyList(), results)
    }

    @Test
    fun cancelFromInsideAResultStopsTheRest() {
        val reader = reader()
        reader.read { results += it; reader.cancel() }
        camera.give(10)
        runAll()
        assertEquals(1, results.size)
    }

    @Test
    fun aNewReadDirectlyAfterCancelGetsOnlyItsOwnPage() {
        val reader = reader()
        val old = mutableListOf<PageResult>()
        reader.read { old += it }
        camera.give(10)
        worker.runAll()
        reader.cancel()
        reader.read { results += it }
        camera.give(2)
        runAll()
        assertTrue(old.isEmpty())
        assertEquals(listOf(2 to true), sizes)
    }

    @Test
    fun aPhotoOfACancelledReadIsNotTakenForTheNewOne() {
        val reader = reader()
        reader.read { results += it }
        reader.cancel()
        reader.read { results += it }
        camera.give(5)
        camera.give(1)
        runAll()
        assertEquals(listOf(1), shown)
        assertEquals(listOf(1 to true), sizes)
        assertFalse(camera.isWaiting)
    }

    private class FakeCamera : PhotoSource<Int> {
        private val takes = ArrayDeque<(List<Int>) -> Unit>()
        val isWaiting get() = takes.isNotEmpty()

        override fun take(onPhotos: (List<Int>) -> Unit) {
            takes += onPhotos
        }

        fun give(vararg photos: Int) = takes.removeFirst()(photos.toList())
    }

    private object InOrder : Parallel {
        override fun <T, R> map(items: List<T>, work: (T) -> R): List<R> = items.map(work)
    }

    private companion object {
        const val SIDE = 640
    }
}
