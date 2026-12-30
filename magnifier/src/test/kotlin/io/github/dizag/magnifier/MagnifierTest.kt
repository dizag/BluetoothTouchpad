package io.github.dizag.magnifier

import io.github.dizag.magnifier.camera.CameraTrouble
import io.github.dizag.magnifier.camera.PhotoSource
import io.github.dizag.magnifier.core.reading.FrameLook
import io.github.dizag.magnifier.core.reading.PageResult
import io.github.dizag.magnifier.core.reading.SpeechEnd
import io.github.dizag.magnifier.core.reading.Stage
import io.github.dizag.magnifier.core.text.PageCleaner
import io.github.dizag.magnifier.core.text.PageLine
import io.github.dizag.magnifier.core.text.ReadingLanguage
import io.github.dizag.magnifier.core.text.WordFixer
import io.github.dizag.magnifier.core.text.WordList
import io.github.dizag.magnifier.core.voice.BreaksBetweenAmounts
import io.github.dizag.shared.ManualQueue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MagnifierTest {
    private class Screen : MagnifierScreen<String> {
        val moments = mutableListOf<Moment<String>>()
        var questions = 0
        val now: Moment<String> get() = moments.last()

        override fun show(moment: Moment<String>) {
            moments += moment
        }

        override fun askForCamera() {
            questions++
        }
    }

    /** Gives its photos when the test says so. */
    private class Camera : PhotoSource<String> {
        private val takes = ArrayDeque<(List<String>) -> Unit>()
        val torch = mutableListOf<Boolean>()

        override fun take(onPhotos: (List<String>) -> Unit) {
            takes += onPhotos
        }

        fun give(vararg photos: String) = takes.removeFirst()(photos.asList())
    }

    private val main = ManualQueue()
    private val speaker = FakeSpeaker()
    private lateinit var reader: FakeReader
    private var releases = 0
    private val magnifier = Magnifier(
        reader = { camera, onPhoto -> FakeReader(camera, onPhoto).also { reader = it } },
        cleaner = PageCleaner(WordFixer(WordList { false }), BreaksBetweenAmounts),
        speaker = speaker,
        main = main,
        release = { releases++ },
    )
    private var time = 0L

    /** What the activity does when it comes to the front. */
    private fun open(screen: Screen = Screen(), camera: Camera = Camera()): Pair<Screen, Camera> {
        magnifier.seenOn(screen)
        magnifier.come()
        magnifier.connect(camera) { camera.torch += it }
        magnifier.onReady(hasTorch = true)
        return screen to camera
    }

    /** What it does when it goes. */
    private fun close(isTurned: Boolean) {
        magnifier.disconnect()
        if (!isTurned) magnifier.leave()
        magnifier.unseen()
    }

    private fun frames(movement: Float = 0f, light: Float = 1000f, count: Int = 10) = repeat(count) {
        magnifier.onLook(FrameLook(time, sharpness = 1f, movement = movement, light = light))
        time += 100
    }

    private fun part(text: String) = PageResult.Part(
        listOf(PageLine(text, confidence = 0.95f, left = 0f, top = 0f, right = 400f, bottom = 20f)),
        last = true,
    )

    private fun Camera.photographed(result: PageResult) {
        magnifier.reading.capture()
        give("photo")
        reader.answer(result)
    }

    @Test
    fun aSteadyPageIsPhotographedAndReadAloudByItself() {
        val (screen, camera) = open()
        frames()
        assertEquals(Stage.RECOGNISING, screen.now.reading.stage)
        assertNull(screen.now.photo)
        camera.give("photo")
        assertEquals("photo", screen.now.photo)
        reader.answer(part("Beat the eggs."))
        assertEquals(Stage.SPEAKING, screen.now.reading.stage)
        assertEquals(listOf("Beat the eggs."), speaker.said)
    }

    @Test
    fun nothingIsPhotographedWhileAPageIsShown() {
        val (screen, camera) = open()
        camera.photographed(part("Beat the eggs."))
        speaker.over(SpeechEnd.FINISHED)
        frames(count = 30)
        assertEquals(1, reader.reads)
        assertEquals(Stage.READY, screen.now.reading.stage)
    }

    @Test
    fun aNewPhotoForgetsThePageAndAimsAgain() {
        val (screen, camera) = open()
        camera.photographed(part("Beat the eggs."))
        magnifier.reading.newPhoto()
        assertNull(screen.now.photo)
        assertEquals("", screen.now.reading.text)
        assertFalse(speaker.isSpeaking)
        frames()
        assertEquals(2, reader.reads)
    }

    @Test
    fun withoutTextTheCameraIsSeenAgainAndWaitsForAMove() {
        val (screen, camera) = open()
        camera.photographed(PageResult.Part(emptyList(), last = true))
        assertEquals(Stage.NOTHING_FOUND, screen.now.reading.stage)
        assertNull(screen.now.photo)
        frames(count = 30)
        assertEquals(1, reader.reads)
        frames(movement = 1f, count = 1)
        frames()
        assertEquals(2, reader.reads)
    }

    @Test
    fun theTorchByHandIsLitAtOnceAndShown() {
        val (screen, camera) = open()
        magnifier.torchByHand(true)
        assertEquals(listOf(true), camera.torch)
        magnifier.onTorch(true)
        assertTrue(screen.now.isTorchOn)
    }

    @Test
    fun turningThePhoneKeepsThePageAndDoesNotReadItAgain() {
        val (_, camera) = open()
        camera.photographed(part("Beat the eggs."))
        close(isTurned = true)
        val (screen, _) = open()
        frames(count = 30)
        assertEquals("photo", screen.now.photo)
        assertEquals("Beat the eggs.", screen.now.reading.text)
        assertEquals(Stage.SPEAKING, screen.now.reading.stage)
        assertEquals(1, reader.reads)
        assertEquals(1, speaker.said.size)
    }

    @Test
    fun whatIsRecognisedWhileThePhoneIsTurnedIsNotLost() {
        val (_, camera) = open()
        magnifier.reading.capture()
        camera.give("photo")
        close(isTurned = true)
        reader.answer(part("Beat the eggs."))
        val (screen, _) = open()
        assertEquals("Beat the eggs.", screen.now.reading.text)
    }

    @Test
    fun aTurnedPhoneGoesOnAimingWithTheNewCamera() {
        open()
        magnifier.torchByHand(true)
        close(isTurned = true)
        val (_, camera) = open()
        frames()
        assertTrue(camera.torch.isNotEmpty() && camera.torch.all { it })
        assertEquals(1, reader.reads)
    }

    @Test
    fun leavingSilencesTheVoiceAndKeepsThePage() {
        val (_, camera) = open()
        camera.photographed(part("Beat the eggs."))
        close(isTurned = false)
        assertFalse(speaker.isSpeaking)
        val (screen, _) = open()
        frames(count = 30)
        assertEquals("Beat the eggs.", screen.now.reading.text)
        assertEquals(Stage.READY, screen.now.reading.stage)
        assertEquals(1, reader.reads)
    }

    @Test
    fun comingBackAimsAnew() {
        open()
        frames(count = 5)
        close(isTurned = false)
        open()
        frames(count = 5)
        assertEquals(0, reader.reads)
        frames(count = 5)
        assertEquals(1, reader.reads)
    }

    @Test
    fun aScreenThatIsGoneIsToldNothing() {
        val (screen, camera) = open()
        magnifier.reading.capture()
        camera.give("photo")
        close(isTurned = true)
        val before = screen.moments.size
        reader.answer(part("Beat the eggs."))
        assertEquals(before, screen.moments.size)
    }

    @Test
    fun withoutACameraThereIsNoPhoto() {
        val (screen, _) = open()
        magnifier.disconnect()
        assertEquals(CameraCondition.Opening, screen.now.camera)
        magnifier.reading.capture()
        main.runAll()
        assertEquals(Stage.NO_PHOTO, screen.now.reading.stage)
    }

    @Test
    fun aLostCameraHasNoTorchOn() {
        val (screen, _) = open()
        magnifier.onTorch(true)
        magnifier.disconnect()
        assertFalse(screen.now.isTorchOn)
    }

    @Test
    fun theCameraIsAskedForOnceAlsoWhenThePhoneIsTurnedDuringTheQuestion() {
        val (first, _) = open()
        magnifier.onTrouble(CameraTrouble.NO_PERMISSION)
        assertEquals(1, first.questions)
        assertEquals(CameraPermission.BEING_ASKED, first.now.permission)
        close(isTurned = true)
        val second = Screen()
        magnifier.seenOn(second)
        magnifier.onTrouble(CameraTrouble.NO_PERMISSION)
        assertEquals(0, second.questions)
    }

    @Test
    fun afterAYesTheCameraIsOpening() {
        val (screen, _) = open()
        magnifier.onTrouble(CameraTrouble.NO_PERMISSION)
        magnifier.cameraAnswered(true)
        assertEquals(CameraCondition.Opening, screen.now.camera)
        assertEquals(CameraPermission.NOT_ASKED, screen.now.permission)
    }

    @Test
    fun aYesThatComesLateLeavesAnOpenCameraAsItIs() {
        val (screen, _) = open()
        magnifier.onTrouble(CameraTrouble.NO_PERMISSION)
        magnifier.onReady(hasTorch = true)
        magnifier.cameraAnswered(true)
        assertEquals(CameraCondition.Ready(hasTorch = true), screen.now.camera)
    }

    @Test
    fun aRefusalIsNotAskedAboutAgain() {
        val (screen, _) = open()
        magnifier.onTrouble(CameraTrouble.NO_PERMISSION)
        magnifier.cameraAnswered(false)
        assertEquals(CameraPermission.REFUSED, screen.now.permission)
        magnifier.onTrouble(CameraTrouble.NO_PERMISSION)
        assertEquals(1, screen.questions)
    }

    @Test
    fun anInterruptedQuestionIsNoRefusalAndIsAskedOnReturnOrByHand() {
        val (screen, _) = open()
        magnifier.onTrouble(CameraTrouble.NO_PERMISSION)
        magnifier.cameraAnswered(null)
        assertEquals(CameraPermission.NOT_ASKED, screen.now.permission)
        assertEquals(1, screen.questions)
        magnifier.askForCamera()
        assertEquals(2, screen.questions)
        magnifier.cameraAnswered(null)
        magnifier.onTrouble(CameraTrouble.NO_PERMISSION)
        assertEquals(3, screen.questions)
    }

    @Test
    fun aPhoneThatAnswersInsideTheQuestionIsUnderstood() {
        val screen = object : MagnifierScreen<String> {
            lateinit var now: Moment<String>
            override fun show(moment: Moment<String>) {
                now = moment
            }

            override fun askForCamera() = magnifier.cameraAnswered(null)
        }
        magnifier.seenOn(screen)
        magnifier.onTrouble(CameraTrouble.NO_PERMISSION)
        assertEquals(CameraPermission.NOT_ASKED, screen.now.permission)
    }

    @Test
    fun aCameraThatOpensForgetsTheRefusal() {
        val (screen, _) = open()
        magnifier.onTrouble(CameraTrouble.NO_PERMISSION)
        magnifier.cameraAnswered(false)
        magnifier.onReady(hasTorch = false)
        assertEquals(CameraPermission.NOT_ASKED, screen.now.permission)
        assertEquals(CameraCondition.Ready(hasTorch = false), screen.now.camera)
    }

    @Test
    fun aChosenLanguageIsShown() {
        val (screen, camera) = open()
        camera.photographed(part("Beat the eggs."))
        magnifier.reading.choose(ReadingLanguage.FRENCH)
        assertEquals(ReadingLanguage.FRENCH, screen.now.reading.chosen)
    }

    @Test
    fun closedItIsSilentAndLetsItsVoiceGo() {
        val (_, camera) = open()
        camera.photographed(part("Beat the eggs."))
        magnifier.close()
        assertFalse(speaker.isSpeaking)
        assertEquals(1, releases)
    }
}
