package io.github.dizag.magnifier

import io.github.dizag.magnifier.camera.Aiming
import io.github.dizag.magnifier.camera.CameraEvents
import io.github.dizag.magnifier.camera.CameraTrouble
import io.github.dizag.magnifier.camera.PhotoSource
import io.github.dizag.magnifier.core.reading.FrameLook
import io.github.dizag.magnifier.core.reading.PageReader
import io.github.dizag.magnifier.core.reading.ReadingActions
import io.github.dizag.magnifier.core.reading.ReadingFlow
import io.github.dizag.magnifier.core.reading.ReadingState
import io.github.dizag.magnifier.core.reading.Speaker
import io.github.dizag.magnifier.core.reading.Stage
import io.github.dizag.magnifier.core.text.PageCleaner
import io.github.dizag.shared.TaskQueue

/** What the magnifier needs of the screen. */
interface MagnifierScreen<in P> {
    fun show(moment: Moment<P>)

    /** The person is to be asked; the answer goes to [Magnifier.cameraAnswered]. */
    fun askForCamera()
}

/**
 * All that outlives a turn of the phone: the page, its photo, the voice and what was done by hand. Screens and cameras
 * come and go. It brings the reading, the aiming and the camera together, on the main thread, and keeps everything in
 * memory only. [release] lets go what the voice holds.
 */
class Magnifier<P : Any>(
    reader: (camera: PhotoSource<P>, onPhoto: (P) -> Unit) -> PageReader,
    cleaner: PageCleaner,
    speaker: Speaker,
    main: TaskQueue,
    private val release: () -> Unit,
) : CameraEvents, AutoCloseable {
    private val link = CameraLink<P>(main)
    private val aiming = Aiming(link::torch) { reading.capture() }
    private var moment = Moment<P>()
    private var screen: MagnifierScreen<P>? = null

    /** What the person can do about the page. */
    val reading: ReadingActions =
        ReadingFlow(reader(link) { change(moment.copy(photo = it)) }, cleaner, speaker, ::onReading)

    init {
        aiming.opened()
    }

    /** [screen] is told at once how things are. */
    fun seenOn(screen: MagnifierScreen<P>) {
        this.screen = screen
        screen.show(moment)
    }

    fun unseen() {
        screen = null
    }

    /** The screen is seen, for the first time or again. It aims with a new camera, or leaves the page as it is. */
    fun come() = attend()

    /** The person went away. It is not to be called when the phone is only turned. */
    fun leave() = reading.leave()

    /** The camera of the present screen, which is still to say whether it opens. */
    fun connect(photos: PhotoSource<P>, light: (Boolean) -> Unit) = link.connect(photos, light)

    fun disconnect() {
        link.disconnect()
        change(moment.copy(camera = CameraCondition.Opening, isTorchOn = false))
    }

    fun torchByHand(on: Boolean) = aiming.torchByHand(on)

    fun askForCamera() {
        change(moment.copy(permission = CameraPermission.BEING_ASKED))
        screen?.askForCamera()
    }

    /** Null when the question was interrupted, so that there is no answer. After a yes the screen opens the camera. */
    fun cameraAnswered(isAllowed: Boolean?) = change(
        moment.copy(
            camera = if (isAllowed == true && moment.camera == NOT_ALLOWED) CameraCondition.Opening else moment.camera,
            permission = if (isAllowed == false) CameraPermission.REFUSED else CameraPermission.NOT_ASKED,
        ),
    )

    override fun onReady(hasTorch: Boolean) = change(
        moment.copy(camera = CameraCondition.Ready(hasTorch), permission = CameraPermission.NOT_ASKED),
    )

    override fun onTrouble(trouble: CameraTrouble) {
        change(moment.copy(camera = CameraCondition.Broken(trouble)))
        if (trouble == CameraTrouble.NO_PERMISSION && moment.permission == CameraPermission.NOT_ASKED) askForCamera()
    }

    override fun onLook(look: FrameLook) = aiming.onFrame(look)

    override fun onTorch(on: Boolean) = change(moment.copy(isTorchOn = on))

    override fun close() {
        unseen()
        reading.newPhoto()
        release()
    }

    private fun onReading(now: ReadingState) {
        val before = moment.reading.attention
        val photo = moment.photo.takeIf { now.attention == Attention.PAGE }
        change(moment.copy(reading = now, photo = photo))
        if (now.attention != before) attend()
    }

    private fun attend() = when (moment.reading.attention) {
        Attention.NEW_PAGE -> aiming.begin()
        Attention.SAME_PAGE -> aiming.beginAgain()
        Attention.PAGE -> aiming.pause()
    }

    private fun change(next: Moment<P>) {
        if (next == moment) return
        moment = next
        screen?.show(next)
    }
}

private val NOT_ALLOWED = CameraCondition.Broken(CameraTrouble.NO_PERMISSION)

/** What the magnifier looks for. */
private enum class Attention {
    NEW_PAGE,

    /** The photo gave no text, and the camera still sees the same. */
    SAME_PAGE,

    /** A page is being photographed, read or shown. */
    PAGE,
}

private val ReadingState.attention: Attention
    get() = when (stage) {
        Stage.AIMING -> Attention.NEW_PAGE
        Stage.RECOGNISING, Stage.SPEAKING, Stage.READY -> Attention.PAGE
        Stage.NOTHING_FOUND, Stage.NO_MODEL, Stage.NO_PHOTO, Stage.FAILED ->
            if (text.isEmpty()) Attention.SAME_PAGE else Attention.PAGE
    }
