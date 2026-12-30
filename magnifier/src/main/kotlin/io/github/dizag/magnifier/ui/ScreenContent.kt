package io.github.dizag.magnifier.ui

import io.github.dizag.magnifier.CameraCondition
import io.github.dizag.magnifier.CameraPermission
import io.github.dizag.magnifier.Moment
import io.github.dizag.magnifier.R
import io.github.dizag.magnifier.camera.CameraTrouble
import io.github.dizag.magnifier.core.reading.ReadingState
import io.github.dizag.magnifier.core.reading.Stage
import io.github.dizag.magnifier.core.text.ReadingLanguage

/** What the screen shows. The picture of the camera is seen when the page is not. */
data class ScreenContent(
    val showsPage: Boolean,
    val text: String,
    /** Null also while the voice speaks: a screen reader would talk over it. */
    val notice: Notice?,
    val torch: Key,
    val capture: Key,
    val newPhoto: Key,
    val read: Key,
    /** The button for reading silences the voice. */
    val readStops: Boolean,
    /** The language the person chose, or null for the one the page is in. */
    val chosen: ReadingLanguage?,
    /** The screen does not go dark by itself: a cook with flour on the hands also reads with the eyes. */
    val staysAwake: Boolean,
)

/** One of the large buttons. */
enum class Key {
    /** The others share its place. */
    HIDDEN,

    /** Not seen, but nothing else comes in its place. */
    EMPTY,
    DISABLED,
    ENABLED,
    LIT,
}

/** [canGetVoice] is asked only when a voice is missing. */
fun contentOf(moment: Moment<*>, canGetVoice: () -> Boolean): ScreenContent =
    if (moment.photo == null) cameraContent(moment) else pageContent(moment.reading, canGetVoice)

private fun cameraContent(moment: Moment<*>): ScreenContent {
    val camera = moment.camera
    val ready = camera as? CameraCondition.Ready
    val canAct = ready != null && moment.reading.stage != Stage.RECOGNISING
    return ScreenContent(
        showsPage = false,
        text = "",
        notice = when (camera) {
            CameraCondition.Opening -> noticeOf(R.string.camera_opening)
            is CameraCondition.Broken -> troubleNotice(camera.trouble, moment.permission)
            is CameraCondition.Ready -> noticeOf(aimingText(moment.reading.stage))
        },
        torch = when {
            ready?.hasTorch == false -> Key.EMPTY
            canAct && moment.isTorchOn -> Key.LIT
            else -> enabledIf(canAct)
        },
        capture = enabledIf(canAct),
        newPhoto = Key.HIDDEN,
        read = Key.DISABLED,
        readStops = false,
        chosen = moment.reading.chosen,
        staysAwake = camera !is CameraCondition.Broken,
    )
}

private fun pageContent(reading: ReadingState, canGetVoice: () -> Boolean): ScreenContent {
    val isSpeaking = reading.stage == Stage.SPEAKING
    return ScreenContent(
        showsPage = true,
        text = reading.text,
        notice = pageNotice(reading, canGetVoice),
        torch = Key.HIDDEN,
        capture = Key.HIDDEN,
        newPhoto = Key.ENABLED,
        read = enabledIf(isSpeaking || reading.text.isNotEmpty()),
        readStops = isSpeaking,
        chosen = reading.chosen,
        staysAwake = true,
    )
}

private fun enabledIf(can: Boolean) = if (can) Key.ENABLED else Key.DISABLED

private fun aimingText(stage: Stage): Int = when (stage) {
    Stage.AIMING, Stage.SPEAKING, Stage.READY -> R.string.aim
    Stage.RECOGNISING -> R.string.taking_photo
    Stage.NOTHING_FOUND -> R.string.no_text
    Stage.NO_MODEL -> R.string.no_model
    Stage.NO_PHOTO -> R.string.no_photo
    Stage.FAILED -> R.string.page_failed
}

private fun troubleNotice(trouble: CameraTrouble, permission: CameraPermission): Notice = when (trouble) {
    CameraTrouble.NO_PERMISSION -> when (permission) {
        CameraPermission.NOT_ASKED -> noticeOf(R.string.camera_needed, Offer.ALLOW_CAMERA)
        CameraPermission.BEING_ASKED -> noticeOf(R.string.camera_needed)
        CameraPermission.REFUSED -> noticeOf(R.string.camera_refused, Offer.OPEN_SETTINGS)
    }
    CameraTrouble.NO_CAMERA -> noticeOf(R.string.no_camera)
    CameraTrouble.IN_USE -> noticeOf(R.string.camera_in_use)
    CameraTrouble.FAILED -> noticeOf(R.string.camera_failed, Offer.TRY_AGAIN)
}

/** A page that is not complete is told first: half a recipe must not look like a whole one. */
private fun pageNotice(reading: ReadingState, canGetVoice: () -> Boolean): Notice? {
    val rest = if (reading.stage in INCOMPLETE) noticeOf(R.string.rest_failed) else null
    val voice = voiceHint(reading.voice, reading.language, canGetVoice)
    val progress = if (reading.stage == Stage.RECOGNISING) noticeOf(R.string.reading_page) else null
    val told = listOfNotNull(rest, voice).ifEmpty { listOfNotNull(progress) }
    return if (told.isEmpty()) null else Notice(told.flatMap { it.lines }, told.firstNotNullOfOrNull { it.offer })
}

private val INCOMPLETE = setOf(Stage.NO_MODEL, Stage.NO_PHOTO, Stage.FAILED)
