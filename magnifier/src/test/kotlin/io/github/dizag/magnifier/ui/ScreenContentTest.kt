package io.github.dizag.magnifier.ui

import io.github.dizag.magnifier.CameraCondition
import io.github.dizag.magnifier.CameraPermission
import io.github.dizag.magnifier.Moment
import io.github.dizag.magnifier.R
import io.github.dizag.magnifier.camera.CameraTrouble
import io.github.dizag.magnifier.core.reading.ReadingState
import io.github.dizag.magnifier.core.reading.Stage
import io.github.dizag.magnifier.core.reading.VoiceNote
import io.github.dizag.magnifier.core.text.OutletState
import io.github.dizag.magnifier.core.text.OutletState.Closed
import io.github.dizag.magnifier.core.text.OutletState.Open
import io.github.dizag.magnifier.core.text.OutletState.Sending
import io.github.dizag.magnifier.core.text.OutletState.Stopping
import io.github.dizag.magnifier.core.text.ReadingLanguage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScreenContentTest {
    private val ready = CameraCondition.Ready(hasTorch = true)

    private fun live(
        stage: Stage = Stage.AIMING,
        camera: CameraCondition = ready,
        isTorchOn: Boolean = false,
        permission: CameraPermission = CameraPermission.NOT_ASKED,
        outlet: OutletState = Open(),
    ) = contentOf(
        Moment<String>(reading(stage, ""), null, camera, isTorchOn, permission),
        outlet,
        canGetVoice = { true },
    )

    private fun page(
        stage: Stage,
        text: String = "Two eggs.",
        voice: VoiceNote? = null,
        camera: CameraCondition = ready,
        outlet: OutletState = Open(),
        linesLeftOut: Int = 0,
        isRecognising: Boolean = stage == Stage.RECOGNISING,
    ): ScreenContent {
        val reading = reading(stage, text, voice).copy(linesLeftOut = linesLeftOut, isRecognising = isRecognising)
        return contentOf(Moment(reading, "photo", camera), outlet, canGetVoice = { true })
    }

    private fun reading(stage: Stage, text: String, voice: VoiceNote? = null) =
        ReadingState(stage, text, ReadingLanguage.ENGLISH, null, voice)

    private fun says(vararg texts: Int, offer: Offer? = null) = Notice(texts.map { Line(it) }, offer)

    @Test
    fun aimingShowsTheCameraAndItsButtons() {
        val content = live()
        assertFalse(content.showsPage)
        assertEquals(says(R.string.aim), content.notice)
        assertEquals(Key.ENABLED, content.torch)
        assertEquals(Key.ENABLED, content.capture)
        assertEquals(Key.HIDDEN, content.newPhoto)
        assertEquals(Key.DISABLED, content.read)
        assertFalse(content.readStops)
    }

    @Test
    fun theTorchButtonShowsTheLight() {
        assertEquals(Key.LIT, live(isTorchOn = true).torch)
    }

    /** Otherwise Capture would stand where New photo comes, and a second press would throw the page away. */
    @Test
    fun withoutATorchItsPlaceStaysEmpty() {
        for (stage in listOf(Stage.AIMING, Stage.RECOGNISING)) {
            val content = live(stage, camera = CameraCondition.Ready(hasTorch = false))
            assertEquals(Key.EMPTY, content.torch)
            assertEquals(Key.HIDDEN, content.newPhoto)
        }
        val page = page(Stage.RECOGNISING, camera = CameraCondition.Ready(hasTorch = false))
        assertEquals(Key.HIDDEN, page.torch)
        assertEquals(Key.ENABLED, page.newPhoto)
    }

    @Test
    fun untilThereIsAPictureTheButtonsAreOff() {
        val content = live(camera = CameraCondition.Opening)
        assertEquals(says(R.string.camera_opening), content.notice)
        assertEquals(Key.DISABLED, content.torch)
        assertEquals(Key.DISABLED, content.capture)
    }

    @Test
    fun whileThePhotoIsTakenTheCameraIsStillSeen() {
        val content = live(Stage.RECOGNISING)
        assertFalse(content.showsPage)
        assertEquals(says(R.string.taking_photo), content.notice)
        assertEquals(Key.DISABLED, content.torch)
        assertEquals(Key.DISABLED, content.capture)
    }

    @Test
    fun aPageWithoutTextCanBeTriedAgainAtOnce() {
        val expected = mapOf(
            Stage.NOTHING_FOUND to R.string.no_text,
            Stage.NO_PHOTO to R.string.no_photo,
            Stage.FAILED to R.string.page_failed,
            Stage.NO_MODEL to R.string.no_model,
        )
        for ((stage, text) in expected) {
            val content = live(stage)
            assertEquals(says(text), content.notice)
            assertEquals(Key.ENABLED, content.capture)
            assertFalse(content.showsPage)
        }
    }

    @Test
    fun aRefusedCameraIsExplainedAndLeadsToTheSettings() {
        val refused = live(camera = noPermission, permission = CameraPermission.REFUSED)
        assertEquals(says(R.string.camera_refused, offer = Offer.OPEN_SETTINGS), refused.notice)
        assertEquals(Key.DISABLED, refused.capture)
    }

    @Test
    fun anInterruptedQuestionIsNotARefusal() {
        val interrupted = live(camera = noPermission, permission = CameraPermission.NOT_ASKED)
        assertEquals(says(R.string.camera_needed, offer = Offer.ALLOW_CAMERA), interrupted.notice)
    }

    @Test
    fun duringTheQuestionNothingElseIsOffered() {
        val asked = live(camera = noPermission, permission = CameraPermission.BEING_ASKED)
        assertEquals(says(R.string.camera_needed), asked.notice)
    }

    @Test
    fun otherTroublesOfTheCameraAreNamed() {
        fun notice(trouble: CameraTrouble) = live(camera = CameraCondition.Broken(trouble)).notice
        assertEquals(says(R.string.no_camera), notice(CameraTrouble.NO_CAMERA))
        assertEquals(says(R.string.camera_in_use), notice(CameraTrouble.IN_USE))
        assertEquals(says(R.string.camera_failed, offer = Offer.TRY_AGAIN), notice(CameraTrouble.FAILED))
    }

    @Test
    fun beforeTheFirstWordsThereIsOnlyThePhoto() {
        val content = page(Stage.RECOGNISING, text = "")
        assertTrue(content.showsPage)
        assertEquals(says(R.string.reading_page), content.notice)
        assertEquals(Key.DISABLED, content.read)
        assertEquals(Key.ENABLED, content.newPhoto)
        assertEquals(Key.HIDDEN, content.torch)
        assertEquals(Key.HIDDEN, content.capture)
    }

    @Test
    fun whileTheVoiceSpeaksItCanBeStoppedAndNothingIsAnnounced() {
        val content = page(Stage.SPEAKING)
        assertTrue(content.readStops)
        assertEquals(Key.ENABLED, content.read)
        assertEquals("Two eggs.", content.text)
        assertNull(content.notice)
    }

    @Test
    fun afterwardsThePageCanBeReadAgain() {
        val content = page(Stage.READY)
        assertFalse(content.readStops)
        assertEquals(Key.ENABLED, content.read)
        assertNull(content.notice)
    }

    @Test
    fun aMissingVoiceIsToldNextToTheText() {
        val content = page(Stage.READY, voice = VoiceNote.MISSING)
        assertEquals(
            Notice(listOf(Line(R.string.no_voice, ReadingLanguage.ENGLISH)), Offer.GET_VOICE),
            content.notice,
        )
        assertEquals("Two eggs.", content.text)
    }

    @Test
    fun aMissingVoiceIsToldAlsoWhileTheRestIsRecognised() {
        assertEquals(Offer.GET_VOICE, page(Stage.RECOGNISING, voice = VoiceNote.MISSING).notice?.offer)
    }

    @Test
    fun thatThePageIsNotCompleteIsNeverHiddenByTheVoice() {
        val content = page(Stage.FAILED, voice = VoiceNote.MISSING)
        assertEquals(
            listOf(Line(R.string.rest_failed), Line(R.string.no_voice, ReadingLanguage.ENGLISH)),
            content.notice?.lines,
        )
        assertEquals(Offer.GET_VOICE, content.notice?.offer)
        assertTrue(content.showsPage)
    }

    @Test
    fun linesLeftOutAreToldWhenThePageIsRead() {
        val leftOut = Line(R.string.lines_left_out, count = 2)
        assertEquals(Notice(listOf(leftOut)), page(Stage.READY, linesLeftOut = 2).notice)
        assertEquals(
            listOf(Line(R.string.rest_failed), Line(R.string.no_voice, ReadingLanguage.ENGLISH), leftOut),
            page(Stage.FAILED, voice = VoiceNote.MISSING, linesLeftOut = 2).notice?.lines,
        )
    }

    /** The voice tells of them itself, and more may come while the page is recognised. */
    @Test
    fun linesLeftOutWaitForTheVoiceAndForTheEndOfThePage() {
        assertNull(page(Stage.SPEAKING, linesLeftOut = 2).notice)
        assertEquals(says(R.string.reading_page), page(Stage.RECOGNISING, linesLeftOut = 2).notice)
    }

    @Test
    fun aTroubleOfTheCameraDoesNotDisturbAPage() {
        assertNull(page(Stage.READY, camera = CameraCondition.Broken(CameraTrouble.FAILED)).notice)
    }

    @Test
    fun theScreenStaysAwakeWhileThereIsAPictureOrAPage() {
        assertTrue(live().staysAwake)
        assertTrue(live(Stage.RECOGNISING).staysAwake)
        assertTrue(live(Stage.NOTHING_FOUND).staysAwake)
        assertTrue(page(Stage.RECOGNISING).staysAwake)
        assertTrue(page(Stage.SPEAKING).staysAwake)
        assertTrue(page(Stage.READY).staysAwake)
        assertTrue(page(Stage.READY, voice = VoiceNote.MISSING).staysAwake)
        assertTrue(page(Stage.FAILED, voice = VoiceNote.FAILED).staysAwake)
        assertFalse(live(camera = noPermission).staysAwake)
    }

    @Test
    fun thereIsNothingToSendWhileAiming() {
        for (outlet in listOf(Closed, Open("☕"))) {
            val content = live(outlet = outlet)
            assertEquals(SendKey.HIDDEN, content.send)
            assertEquals(Key.HIDDEN, content.send.key)
            assertEquals(says(R.string.aim), content.notice)
        }
    }

    /** The text of the page before goes on being typed after New photo. */
    @Test
    fun whatIsBeingSentCanBeStoppedAlsoWhileAiming() {
        for (stage in listOf(Stage.AIMING, Stage.RECOGNISING, Stage.NOTHING_FOUND)) {
            assertEquals(SendKey.STOP, live(stage, outlet = Sending).send)
            assertEquals(SendKey.STOPPING, live(stage, outlet = Stopping).send)
        }
        assertEquals(SendKey.STOP, live(camera = noPermission, outlet = Sending).send)
    }

    @Test
    fun withNoComputerTheSendButtonIsOffAndSaysWhy() {
        for (text in listOf("", "Two eggs.")) {
            val send = page(Stage.READY, text, outlet = Closed).send
            assertEquals(Key.DISABLED, send.key)
            assertEquals(R.string.send_no_computer, send.label)
        }
    }

    @Test
    fun aTextCanBeSentAlsoWhileItIsReadAloud() {
        for (stage in listOf(Stage.READY, Stage.SPEAKING, Stage.FAILED)) {
            val send = page(stage).send
            assertEquals(Key.ENABLED, send.key)
            assertEquals(R.string.send, send.label)
        }
    }

    @Test
    fun withoutATextThereIsNothingToSend() {
        val send = page(Stage.READY, text = "").send
        assertEquals(Key.DISABLED, send.key)
        assertEquals(R.string.send, send.label)
    }

    /** Only the first lines would be typed, and nothing would say so. */
    @Test
    fun aPageIsNotSentBeforeItIsRecognisedToItsEnd() {
        for (text in listOf("", "Two eggs.")) {
            for (stage in listOf(Stage.RECOGNISING, Stage.SPEAKING)) {
                val send = page(stage, text, isRecognising = true).send
                assertEquals(Key.DISABLED, send.key)
                assertEquals(R.string.send_recognising, send.label)
            }
        }
        assertEquals(SendKey.NO_COMPUTER, page(Stage.RECOGNISING, outlet = Closed).send)
    }

    @Test
    fun whileTheTextIsSentTheButtonStops() {
        for (text in listOf("", "Two eggs.")) {
            val send = page(Stage.RECOGNISING, text, outlet = Sending).send
            assertEquals(SendKey.STOP, send)
            assertEquals(Key.ENABLED, send.key)
            assertEquals(R.string.send_stop, send.label)
        }
    }

    @Test
    fun whileTheLastWordsAreTypedTheButtonIsOffAndSaysWhy() {
        val send = page(Stage.READY, outlet = Stopping).send
        assertEquals(Key.DISABLED, send.key)
        assertEquals(R.string.send_stopping, send.label)
    }

    private val skipped = Line(R.string.send_skipped, characters = "☕♥")

    @Test
    fun theSkippedCharactersAreToldUnderTheText() {
        assertEquals(Notice(emptyList(), pinned = skipped), page(Stage.READY, outlet = Open("☕♥")).notice)
    }

    @Test
    fun theSkippedCharactersAreInSightWhateverElseIsTold() {
        val content = page(Stage.FAILED, voice = VoiceNote.MISSING, outlet = Open("☕♥"))
        assertEquals(
            Notice(
                listOf(Line(R.string.rest_failed), Line(R.string.no_voice, ReadingLanguage.ENGLISH)),
                Offer.GET_VOICE,
                pinned = skipped,
            ),
            content.notice,
        )
        val progress = page(Stage.RECOGNISING, outlet = Open("☕♥")).notice
        assertEquals(Notice(listOf(Line(R.string.reading_page)), pinned = skipped), progress)
    }

    @Test
    fun theSkippedCharactersWaitUntilTheVoiceIsSilent() {
        assertNull(page(Stage.SPEAKING, outlet = Open("☕♥")).notice)
    }

    private companion object {
        val noPermission = CameraCondition.Broken(CameraTrouble.NO_PERMISSION)
    }
}
