package io.github.dizag.magnifier.core.reading

import io.github.dizag.magnifier.core.text.PageCleaner
import io.github.dizag.magnifier.core.text.PageLine
import io.github.dizag.magnifier.core.text.ReadingLanguage.BULGARIAN
import io.github.dizag.magnifier.core.text.ReadingLanguage.ENGLISH
import io.github.dizag.magnifier.core.text.ReadingLanguage.FRENCH
import io.github.dizag.magnifier.core.text.WordFixer
import io.github.dizag.magnifier.core.voice.BreaksBetweenAmounts
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReadingFlowTest {
    private val reader = FakePageReader()
    private val speaker = FakeSpeaker()
    private val shown = mutableListOf<ReadingState>()
    private val cleaner = PageCleaner(WordFixer { false }, BreaksBetweenAmounts)
    private val flow = ReadingFlow(reader, cleaner, speaker) { shown += it }
    private var nextTop = 0f

    private val state get() = shown.last()
    private val speech get() = speaker.speeches.last()

    /** What each speech was given, in order. */
    private val said get() = speaker.speeches.map { it.said.toList() }

    /** The next lines down the page, all of one paragraph. */
    private fun part(vararg texts: String, last: Boolean = false) = PageResult.Part(
        texts.map { text ->
            PageLine(text, confidence = 0.95f, left = 0f, top = nextTop, right = 400f, bottom = nextTop + 20f)
                .also { nextTop += 25f }
        },
        last,
    )

    /** The next line down the page, which could not be read. */
    private fun unread(last: Boolean = false) =
        part("noise", last = last).run { copy(lines = lines.map { it.copy(confidence = 0.2f) }) }

    private fun capture(vararg results: PageResult) {
        flow.capture()
        results.forEach { reader.answer(it) }
    }

    /** A whole page of one part, its speech still going on. */
    private fun captureWhole(text: String) = capture(part(text, last = true))

    @Test
    fun speaksTheFirstSentenceBeforeThePageIsRead() {
        flow.capture()
        assertEquals(Stage.RECOGNISING, state.stage)
        reader.answer(part("Take one tablet. Do not"))
        assertEquals(listOf(listOf("Take one tablet.")), said)
        assertEquals(ENGLISH, speech.language)
        assertFalse(speech.ended)
        assertEquals(stillRecognising(Stage.SPEAKING, "Take one tablet. Do not"), state)
    }

    @Test
    fun everySentenceIsSaidOnceAndInOrder() {
        capture(part("One is here. Two"), part("is here. Three is"), part("here", last = true))
        assertEquals(listOf(listOf("One is here.", "Two is here.", "Three is here")), said)
        assertTrue(speech.ended)
        speech.over(SpeechEnd.FINISHED)
        assertEquals(ReadingState(Stage.READY, "One is here. Two is here. Three is here", ENGLISH, null, null), state)
    }

    @Test
    fun linesLeftOutAreCountedMarkedAndToldOnceAtTheEnd() {
        capture(part("Eggs 2"), unread(), unread(), part("250 g butter. Mix well.", last = true))
        assertEquals(listOf(listOf("Eggs 2\n250 g butter. Mix well.", ENGLISH_NOTICE)), said)
        assertTrue(speech.ended)
        assertEquals("Eggs 2 [...] 250 g butter. Mix well.", state.text)
        assertEquals(2, state.linesLeftOut)
    }

    @Test
    fun aPieceThatIsOnlyTheMarkIsNotSaid() {
        capture(part("Mix well."), unread(), unread(last = true))
        assertEquals(listOf(listOf("Mix well.", ENGLISH_NOTICE)), said)
    }

    @Test
    fun linesLeftOutAreToldInTheLanguageOfTheVoice() {
        capture(part("Mix well."), unread(last = true))
        flow.choose(FRENCH)
        flow.choose(BULGARIAN)
        val notices = said.map { it.last() }
        assertEquals(3, notices.toSet().size)
        assertTrue("lignes" in notices[1])
        assertTrue("редове" in notices[2])
    }

    @Test
    fun aPageInWhichNothingIsReadHasNoTextAndNoVoice() {
        capture(unread(), unread(last = true))
        assertEquals(emptyList(), said)
        assertEquals(ReadingState(Stage.NOTHING_FOUND, "", ENGLISH, null, null), state)
    }

    /** While the voice speaks the stage does not tell whether more is to come. */
    @Test
    fun aPageIsRecognisingUntilItsLastPartOrAFailure() {
        for (end in listOf(part("Mix well.", last = true), PageResult.Failed)) {
            capture(part("Take one. Then"))
            assertEquals(Stage.SPEAKING, state.stage)
            assertTrue(state.isRecognising)
            reader.answer(end)
            assertEquals(Stage.SPEAKING, state.stage)
            assertFalse(state.isRecognising)
        }
        flow.newPhoto()
        assertFalse(state.isRecognising)
        flow.capture()
        assertTrue(state.isRecognising)
    }

    @Test
    fun secondCaptureWhileRecognisingIsIgnored() {
        flow.capture()
        flow.capture()
        reader.answer(part("Take one. Then"))
        flow.capture()
        assertEquals(1, reader.reads)
        assertFalse(speech.stopped)
        assertEquals("Take one. Then", state.text)
    }

    @Test
    fun captureAfterAPageStartsANewOne() {
        captureWhole("Old page")
        flow.choose(FRENCH)
        flow.capture()
        assertTrue(speech.stopped)
        assertEquals(stillRecognising(Stage.RECOGNISING, ""), state)
        reader.answer(part("New page", last = true))
        assertEquals("New page", state.text)
        assertEquals(listOf("New page"), speech.said)
    }

    @Test
    fun resultAfterLeavingIsSilent() {
        flow.capture()
        flow.leave()
        assertEquals(1, reader.cancels)
        reader.answer(part("Take one. Then", last = true))
        assertEquals(emptyList(), said)
        assertEquals(ReadingState(Stage.AIMING, "", ENGLISH, null, null), state)
    }

    @Test
    fun leavingAStartedPageLetsItBeRecognisedInSilence() {
        capture(part("Take one. Then"))
        flow.leave()
        assertTrue(speech.stopped)
        assertEquals(0, reader.cancels)
        reader.answer(part("rest.", last = true))
        assertEquals(1, speaker.speeches.size)
        assertEquals(ReadingState(Stage.READY, "Take one. Then rest.", ENGLISH, null, null), state)
    }

    @Test
    fun resultOfAnOldPhotoIsIgnored() {
        flow.capture()
        flow.newPhoto()
        assertEquals(1, reader.cancels)
        flow.capture()
        reader.answer(part("Old page", last = true), request = 0)
        assertEquals(Stage.RECOGNISING, state.stage)
        assertEquals("", state.text)
        reader.answer(part("New page", last = true), request = 1)
        assertEquals("New page", state.text)
        assertEquals(listOf(listOf("New page")), said)
    }

    @Test
    fun endOfAnOldSpeechIsIgnored() {
        captureWhole("Take one")
        val old = speech
        flow.readAgain()
        old.over(SpeechEnd.NO_VOICE)
        assertEquals(Stage.SPEAKING, state.stage)
        assertNull(state.voice)
        flow.stop()
        assertTrue(speech.stopped)
        speech.over(SpeechEnd.NO_VOICE)
        assertEquals(ReadingState(Stage.READY, "Take one", ENGLISH, null, null), state)
    }

    @Test
    fun noVoiceKeepsTheTextAndShowsMissing() {
        capture(part("Take one. Then"))
        speech.over(SpeechEnd.NO_VOICE)
        assertEquals(stillRecognising(Stage.RECOGNISING, "Take one. Then", VoiceNote.MISSING), state)
        reader.answer(part("rest.", last = true))
        assertEquals(1, speaker.speeches.size)
        assertEquals(ReadingState(Stage.READY, "Take one. Then rest.", ENGLISH, null, VoiceNote.MISSING), state)
    }

    @Test
    fun otherReasonsForSilenceAreShownToo() {
        captureWhole("Take one")
        speech.over(SpeechEnd.NO_ENGINE)
        assertEquals(VoiceNote.NO_ENGINE, state.voice)
        flow.readAgain()
        assertNull(state.voice)
        speech.over(SpeechEnd.FAILED)
        assertEquals(VoiceNote.FAILED, state.voice)
        assertEquals(Stage.READY, state.stage)
    }

    @Test
    fun aSpeechStoppedByThePhoneStaysStopped() {
        capture(part("Take one. Then"))
        speech.over(SpeechEnd.STOPPED)
        reader.answer(part("rest.", last = true))
        assertEquals(1, speaker.speeches.size)
        assertEquals(ReadingState(Stage.READY, "Take one. Then rest.", ENGLISH, null, null), state)
    }

    @Test
    fun voicesChangedTriesAgainOnlyWhenMissing() {
        captureWhole("Take one")
        flow.voicesChanged()
        speech.over(SpeechEnd.NO_ENGINE)
        flow.voicesChanged()
        assertEquals(1, speaker.speeches.size)
        flow.readAgain()
        speech.over(SpeechEnd.NO_VOICE)
        flow.voicesChanged()
        assertEquals(3, speaker.speeches.size)
        assertEquals(listOf("Take one"), speech.said)
        assertEquals(ReadingState(Stage.SPEAKING, "Take one", ENGLISH, null, null), state)
    }

    @Test
    fun voicesChangedWhileRecognisingSpeaksFromTheStart() {
        capture(part("One is here. Two"))
        speech.over(SpeechEnd.NO_VOICE)
        flow.voicesChanged()
        assertEquals(Stage.SPEAKING, state.stage)
        assertNull(state.voice)
        reader.answer(part("is here.", last = true))
        assertEquals(listOf("One is here.", "Two is here."), speech.said)
        assertTrue(speech.ended)
    }

    @Test
    fun theHintSurvivesLeavingForTheVoice() {
        capture(part("Take one. Then"))
        speech.over(SpeechEnd.NO_VOICE)
        flow.leave()
        assertEquals(VoiceNote.MISSING, state.voice)
        reader.answer(part("rest.", last = true))
        flow.voicesChanged()
        assertEquals(listOf("Take one. Then rest."), speech.said)
        assertNull(state.voice)
    }

    @Test
    fun choosingALanguageStopsAndReadsInItFromTheStart() {
        captureWhole("Take one. Then two.")
        val first = speech
        flow.choose(FRENCH)
        assertTrue(first.stopped)
        assertEquals(FRENCH, speech.language)
        assertEquals(listOf("Take one. Then two."), speech.said)
        assertTrue(speech.ended)
        assertEquals(ReadingState(Stage.SPEAKING, "Take one. Then two.", FRENCH, FRENCH, null), state)
        flow.choose(null)
        assertEquals(ENGLISH, speech.language)
        assertEquals(ReadingState(Stage.SPEAKING, "Take one. Then two.", ENGLISH, null, null), state)
    }

    @Test
    fun choosingWhileRecognisingAlsoSaysWhatComesLater() {
        capture(part("One is here. Two"))
        flow.choose(FRENCH)
        reader.answer(part("is here. Three"))
        reader.answer(part("is here.", last = true))
        assertEquals(
            listOf(listOf("One is here."), listOf("One is here.", "Two is here.", "Three is here.")),
            said,
        )
        assertTrue(speech.ended)
    }

    @Test
    fun aChoiceBeforeThePhotoHoldsForIt() {
        flow.choose(BULGARIAN)
        assertEquals(ReadingState(Stage.AIMING, "", BULGARIAN, BULGARIAN, null), state)
        captureWhole("Take one")
        assertEquals(BULGARIAN, speech.language)
    }

    @Test
    fun aChoiceOutlivesAnAttemptWithoutText() {
        val attempts = listOf(PageResult.NoPhoto, PageResult.NoModel, PageResult.Failed, part(last = true))
        for (attempt in attempts) {
            flow.newPhoto()
            capture(attempt)
            flow.choose(FRENCH)
            captureWhole("Take one")
            assertEquals(FRENCH, state.chosen, "after $attempt")
            assertEquals(FRENCH, speech.language)
        }
    }

    @Test
    fun aChoiceOutlivesLeavingBeforeTheFirstText() {
        flow.choose(FRENCH)
        flow.capture()
        flow.leave()
        assertEquals(ReadingState(Stage.AIMING, "", FRENCH, FRENCH, null), state)
        captureWhole("Take one")
        assertEquals(FRENCH, speech.language)
    }

    @Test
    fun languageStaysAsDecidedByTheFirstPartWithLetters() {
        capture(part("500! 20"))
        assertEquals(emptyList(), said)
        reader.answer(part("таблетки. После"))
        assertEquals(BULGARIAN, state.language)
        reader.answer(part("take the tablets with water and not without it, as this is for you", last = true))
        assertEquals(BULGARIAN, state.language)
        assertEquals(BULGARIAN, speech.language)
        assertEquals("500! 20 таблетки.", speech.said.first())
        flow.readAgain()
        assertEquals(BULGARIAN, speech.language)
    }

    @Test
    fun aPageOfDigitsIsSaidAtItsEnd() {
        capture(part("500! 20"))
        assertEquals(Stage.RECOGNISING, state.stage)
        reader.answer(part("30", last = true))
        assertEquals(listOf(listOf("500! 20\n30")), said)
        assertEquals(ENGLISH, speech.language)
    }

    @Test
    fun digitsDoNotWaitWhenTheLanguageIsChosen() {
        capture(part("500! 20"))
        flow.choose(BULGARIAN)
        assertEquals(listOf(listOf("500!")), said)
        assertEquals(BULGARIAN, speech.language)
    }

    @Test
    fun newPhotoForgetsTheChoice() {
        captureWhole("Take one")
        flow.choose(FRENCH)
        flow.newPhoto()
        assertTrue(speech.stopped)
        assertEquals(0, reader.cancels)
        assertEquals(ReadingState(Stage.AIMING, "", ENGLISH, null, null), state)
        captureWhole("Take two")
        assertEquals(ENGLISH, speech.language)
    }

    @Test
    fun stopWhileRecognisingLeavesThePageSilentButShown() {
        capture(part("Take one. Then"))
        flow.stop()
        assertTrue(speech.stopped)
        assertEquals(Stage.RECOGNISING, state.stage)
        reader.answer(part("rest.", last = true))
        assertEquals(1, speaker.speeches.size)
        assertEquals(ReadingState(Stage.READY, "Take one. Then rest.", ENGLISH, null, null), state)
    }

    @Test
    fun readAgainAfterStopSpeaksWhileStillRecognising() {
        capture(part("One is here. Two"))
        flow.stop()
        flow.readAgain()
        reader.answer(part("is here.", last = true))
        assertEquals(listOf(listOf("One is here."), listOf("One is here.", "Two is here.")), said)
        assertTrue(speech.ended)
    }

    @Test
    fun choosingAfterStopSpeaksWhileStillRecognising() {
        capture(part("One is here. Two"))
        flow.stop()
        flow.choose(FRENCH)
        reader.answer(part("is here.", last = true))
        assertEquals(listOf(listOf("One is here."), listOf("One is here.", "Two is here.")), said)
        assertEquals(FRENCH, speech.language)
    }

    @Test
    fun aFailureAfterStopIsShownInSilence() {
        capture(part("Take one. Then"))
        flow.stop()
        reader.answer(PageResult.Failed)
        assertEquals(1, speaker.speeches.size)
        assertEquals(ReadingState(Stage.FAILED, "Take one. Then", ENGLISH, null, null), state)
    }

    @Test
    fun stopSilencesOnlyThePageItWasPressedFor() {
        flow.stop()
        captureWhole("Take one")
        flow.stop()
        flow.newPhoto()
        captureWhole("Take two")
        assertEquals(listOf(listOf("Take one"), listOf("Take two")), said)
    }

    @Test
    fun readAgainSaysTheWholeText() {
        capture(part("One is here. Two"), part("is here.", last = true))
        speech.over(SpeechEnd.FINISHED)
        flow.readAgain()
        assertEquals(listOf("One is here. Two is here."), speech.said)
        assertTrue(speech.ended)
        assertEquals(Stage.SPEAKING, state.stage)
    }

    @Test
    fun readAgainWithoutAPageIsSilent() {
        flow.readAgain()
        assertEquals(emptyList(), said)
        assertEquals(Stage.AIMING, state.stage)
    }

    @Test
    fun emptyPageIsNothingFound() {
        capture(part(last = true))
        assertEquals(ReadingState(Stage.NOTHING_FOUND, "", ENGLISH, null, null), state)
        assertEquals(emptyList(), said)
    }

    @Test
    fun eachFailureHasItsOwnStage() {
        val stages = listOf(PageResult.NoModel, PageResult.NoPhoto, PageResult.Failed).map {
            capture(it)
            state.stage
        }
        assertEquals(listOf(Stage.NO_MODEL, Stage.NO_PHOTO, Stage.FAILED), stages)
        assertEquals(emptyList(), said)
    }

    @Test
    fun failureInTheMiddleKeepsTheTextAlreadyShown() {
        capture(part("Take one. Then"), PageResult.Failed)
        assertEquals("Take one. Then", state.text)
        assertEquals(listOf(listOf("Take one.", "Then")), said)
        assertEquals(Stage.SPEAKING, state.stage)
        speech.over(SpeechEnd.FINISHED)
        assertEquals(ReadingState(Stage.FAILED, "Take one. Then", ENGLISH, null, null), state)
    }

    private companion object {
        const val ENGLISH_NOTICE = "Some lines could not be read. Compare the text with the photo."
    }

    private fun stillRecognising(stage: Stage, text: String, note: VoiceNote? = null) =
        ReadingState(stage, text, ENGLISH, chosen = null, note, isRecognising = true)
}
