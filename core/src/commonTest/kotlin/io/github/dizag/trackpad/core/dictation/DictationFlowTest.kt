package io.github.dizag.trackpad.core.dictation

import io.github.dizag.trackpad.core.Buzz
import io.github.dizag.trackpad.core.FakeScheduler
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.layout.Layouts
import io.github.dizag.trackpad.core.output.FakeKeyOut
import io.github.dizag.trackpad.core.output.KeyStep
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.HostOs
import io.github.dizag.trackpad.core.text.TextComposer
import io.github.dizag.trackpad.core.typing.SpokenLanguage.BULGARIAN
import io.github.dizag.trackpad.core.typing.SpokenLanguage.ENGLISH
import io.github.dizag.trackpad.core.typing.Typist
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class DictationFlowTest {
    private val scheduler = FakeScheduler()
    private val recorder = FakeRecorder()
    private val recognizer = FakeRecognizer()
    private val status = FakeStatus()
    private val haptics = FakeHaptics()
    private val out = FakeKeyOut()
    private var connected = true

    private val profile = ComputerProfile(HostId("01"), "PC", HostOs.MAC)
    private val composer = TextComposer { true }
    private val typist =
        Typist(out, { profile }, { _, _ -> }, { false }, { KeyStroke(Keys.ENTER, Mods.SHIFT) })
    /** How many times the microphone had been started at each call. */
    private val startsWhenTold = mutableListOf<Int>()
    private val flow = DictationFlow(
        recorder, recognizer, composer, typist, haptics, status, scheduler, { connected },
        { startsWhenTold.add(recorder.starts) },
    )

    private fun hold() {
        flow.press(BULGARIAN)
        scheduler.advanceBy(200)
    }

    /** One whole recording; the recogniser still owes its answer. */
    private fun say() {
        hold()
        recorder.ready()
        flow.release(BULGARIAN)
    }

    private fun dictate(text: String) {
        say()
        recognizer.answer(text)
    }

    private fun keys(text: String): List<KeyStep> =
        Layouts.get(profile.layout).encode(text, false).strokes.map { KeyStep.Tap(it) }

    private fun backspaces(n: Int): List<KeyStep> =
        List(n) { KeyStep.Tap(KeyStroke(Keys.BACKSPACE)) }

    private fun typed() = out.batches.toList()

    private fun buzzes() = haptics.played.toList()

    /** Loses the link and finds it again. */
    private fun loseLink() {
        connected = false
        flow.linkLost()
        connected = true
    }

    @Test
    fun shortPressDoesNothing() {
        flow.press(BULGARIAN)
        scheduler.advanceBy(150)
        flow.release(BULGARIAN)
        scheduler.advanceBy(1000)
        assertEquals(0, recorder.starts)
        assertEquals(emptyList(), buzzes())
        assertEquals(emptyList(), status.shown.toList())
    }

    @Test
    fun aRecordingIsToldOfOnceAndBeforeTheMicrophoneStarts() {
        flow.press(BULGARIAN)
        scheduler.advanceBy(150)
        assertEquals(emptyList(), startsWhenTold)
        scheduler.advanceBy(50)
        assertEquals(listOf(0), startsWhenTold)
        recorder.ready()
        flow.release(BULGARIAN)
        recognizer.answer("да")
        assertEquals(listOf(0), startsWhenTold)
    }

    @Test
    fun aPressThatRecordsNothingIsNotToldOf() {
        flow.press(BULGARIAN)
        flow.release(BULGARIAN)
        connected = false
        hold()
        assertEquals(emptyList(), startsWhenTold)
    }

    @Test
    fun buzzesWhenMicIsReady() {
        hold()
        assertEquals(1, recorder.starts)
        assertEquals(emptyList(), buzzes())
        recorder.ready()
        assertEquals(listOf(Buzz.LISTENING), buzzes())
        assertEquals(DictationNote.Listening, status.field)
    }

    @Test
    fun typesOnRelease() {
        recorder.samples = floatArrayOf(0.1f, -0.1f)
        say()
        assertEquals(1, recorder.stops)
        assertContentEquals(floatArrayOf(0.1f, -0.1f), recognizer.heard.single())
        recognizer.answer("добър ден")
        assertEquals(listOf(keys("Добър ден")), typed())
        assertEquals("Добър ден", status.field)
    }

    @Test
    fun anInterruptedHoldTypesNothing() {
        hold()
        recorder.ready()
        flow.cancel(BULGARIAN)
        flow.release(BULGARIAN)
        assertEquals(1, recorder.stops)
        assertEquals(0, recognizer.heard.size)
        assertEquals(Buzz.NOTHING_HEARD, buzzes().last())
        assertEquals(DictationNote.Interrupted, status.field)
        dictate("да")
        assertEquals(listOf(keys("Да")), typed())
    }

    @Test
    fun aHoldInterruptedBeforeTheMicrophoneStartsNeverStartsIt() {
        flow.press(BULGARIAN)
        scheduler.advanceBy(150)
        flow.cancel(BULGARIAN)
        scheduler.advanceBy(1000)
        assertEquals(0, recorder.starts)
        assertEquals(emptyList(), status.shown.toList())
    }

    @Test
    fun cancellingAnotherButtonChangesNothing() {
        hold()
        flow.cancel(ENGLISH)
        flow.release(BULGARIAN)
        assertEquals(1, recognizer.heard.size)
    }

    @Test
    fun emptyResult() {
        dictate("")
        assertEquals(Buzz.NOTHING_HEARD, buzzes().last())
        assertEquals(DictationNote.NothingHeard, status.field)
        assertEquals(emptyList(), typed())
    }

    @Test
    fun aModelThatIsNotThereHasItsOwnMessage() {
        say()
        recognizer.noModel()
        assertEquals(Buzz.NOTHING_HEARD, buzzes().last())
        assertEquals(DictationNote.NoModel, status.field)
        assertEquals(emptyList(), typed())
    }

    @Test
    fun aMissingModelDoesNotHoldTheNextTexts() {
        say()
        say()
        recognizer.noModel(0)
        recognizer.answer("да", 1)
        assertEquals(listOf(keys("Да")), typed())
    }

    @Test
    fun noLinkMeansNoRecording() {
        connected = false
        hold()
        flow.release(BULGARIAN)
        assertEquals(listOf(Buzz.NO_LINK), buzzes())
        assertEquals(DictationNote.NoLink, status.field)
        assertEquals(0, recorder.starts)
        assertEquals(0, recorder.stops)
    }

    @Test
    fun secondPressWhileRecognising() {
        say()
        say()
        // The second release is over before the first result.
        recognizer.answer("едно", request = 0)
        recognizer.answer("две", request = 1)
        assertEquals(listOf(keys("Едно"), keys(" две")), typed())
    }

    @Test
    fun linkLostBeforeResult() {
        say()
        loseLink()
        recognizer.answer("добър ден")
        assertEquals("добър ден", status.field)
        assertEquals(Buzz.NO_LINK, buzzes().last())
        assertEquals(emptyList(), typed())
    }

    @Test
    fun linkLostWhileRecording() {
        hold()
        recorder.ready()
        connected = false
        flow.linkLost()
        assertEquals(1, recorder.stops)
        assertEquals(listOf(Buzz.LISTENING, Buzz.NO_LINK), buzzes())
        assertEquals(DictationNote.NoLink, status.field)
        flow.release(BULGARIAN)
        scheduler.advanceBy(60_000)
        assertEquals(1, recorder.stops)
        assertEquals(0, recognizer.heard.size)
    }

    @Test
    fun longRecordingStopsItself() {
        hold()
        recorder.ready()
        scheduler.advanceBy(59_999)
        assertEquals(0, recorder.stops)
        scheduler.advanceBy(1)
        assertEquals(1, recorder.stops)
        recognizer.answer("да")
        assertEquals(listOf(keys("Да")), typed())
        flow.release(BULGARIAN)
        assertEquals(1, recorder.stops)
        assertEquals(1, recognizer.heard.size)
    }

    @Test
    fun micErrorIsShown() {
        hold()
        recorder.fail()
        assertEquals(DictationNote.MicUnavailable, status.field)
        assertEquals(listOf(Buzz.NOTHING_HEARD), buzzes())
        flow.release(BULGARIAN)
        scheduler.advanceBy(60_000)
        assertEquals(0, recorder.stops)
        assertEquals(0, recognizer.heard.size)
        assertEquals(emptyList(), typed())
    }

    @Test
    fun skippedCharactersAreShown() {
        dictate("а€")
        assertEquals(DictationNote.Skipped("€"), status.field)
    }

    @Test
    fun undoAfterClickIsRefused() {
        dictate("да")
        typist.caretMoved()
        composer.caretMoved()
        flow.undo()
        assertEquals(listOf(keys("Да")), typed())
        assertEquals(DictationNote.CaretElsewhere, status.field)
    }

    @Test
    fun shortPressWithNoLinkIsSilent() {
        connected = false
        flow.press(BULGARIAN)
        scheduler.advanceBy(150)
        flow.release(BULGARIAN)
        scheduler.advanceBy(1000)
        assertEquals(emptyList(), buzzes())
        assertEquals(emptyList(), status.shown.toList())
    }

    @Test
    fun aSecondPressWhileHeldIsIgnored() {
        flow.press(BULGARIAN)
        scheduler.advanceBy(150)
        flow.press(BULGARIAN)
        scheduler.advanceBy(50)
        assertEquals(1, recorder.starts)
        flow.press(BULGARIAN)
        scheduler.advanceBy(1000)
        assertEquals(1, recorder.starts)
    }

    @Test
    fun releaseWithoutARecordingDoesNothing() {
        flow.release(BULGARIAN)
        assertEquals(0, recorder.stops)
        assertEquals(emptyList(), status.shown.toList())
    }

    @Test
    fun aReleaseBeforeReadyIsAnOrdinaryOne() {
        recorder.samples = floatArrayOf()
        hold()
        flow.release(BULGARIAN)
        assertEquals(1, recorder.stops)
        assertEquals(0, recognizer.heard.single().size)
        recorder.ready()
        assertEquals(emptyList(), buzzes())
    }

    @Test
    fun anErrorAfterTheRecordingIsIgnored() {
        say()
        hold()
        recorder.fail(start = 1)
        assertEquals(listOf(Buzz.LISTENING), buzzes())
        recorder.ready(start = 1)
        assertEquals(listOf(Buzz.LISTENING), buzzes())
        flow.release(BULGARIAN)
        assertEquals(2, recorder.stops)
    }

    @Test
    fun theNextTextWaitsForTheTypingOfThePrevious() {
        out.atOnce = false
        dictate("едно")
        dictate("две")
        assertEquals(listOf(keys("Едно")), typed())
        out.finish()
        assertEquals(listOf(keys("Едно"), keys(" две")), typed())
        assertEquals(" две", status.field)
    }

    @Test
    fun aBlankResultIsToldInItsTurn() {
        out.atOnce = false
        dictate("едно")
        dictate(" ")
        assertFalse(DictationNote.NothingHeard in status.shown)
        out.finish()
        assertEquals(DictationNote.NothingHeard, status.field)
        assertEquals(Buzz.NOTHING_HEARD, buzzes().last())
    }

    @Test
    fun skippedCharactersAreShownOnlyWhenTypingIsOver() {
        out.atOnce = false
        dictate("а€")
        assertEquals("А€", status.field)
        out.finish()
        assertEquals(DictationNote.Skipped("€"), status.field)
    }

    @Test
    fun interruptedTypingTakesBackTheComposer() {
        out.atOnce = false
        dictate("да€")
        out.finish(completed = false)
        assertEquals("Да€", status.field)
        assertEquals(listOf(Buzz.LISTENING), buzzes())
        dictate("не")
        assertEquals(keys("Не"), out.batches.last())
    }

    @Test
    fun interruptedByALostLinkBuzzes() {
        out.atOnce = false
        dictate("да")
        connected = false
        flow.linkLost()
        out.finish(completed = false)
        assertEquals("Да", status.field)
        assertEquals(listOf(Buzz.LISTENING, Buzz.NO_LINK), buzzes())
    }

    @Test
    fun textsWaitingAtTheLossAreShownRaw() {
        out.atOnce = false
        dictate("едно")
        dictate("две")
        say()
        connected = false
        flow.linkLost()
        out.finish(completed = false)
        assertEquals("две", status.field)
        recognizer.answer("три")
        assertEquals("три", status.field)
        assertEquals(listOf(keys("Едно")), typed())
        assertEquals(List(3) { Buzz.NO_LINK }, buzzes().filter { it == Buzz.NO_LINK })
    }

    @Test
    fun whatIsRecordedAfterTheNewConnectionIsTyped() {
        say()
        loseLink()
        say()
        recognizer.answer("старо", request = 0)
        recognizer.answer("ново", request = 1)
        assertEquals(listOf(keys("Ново")), typed())
    }

    @Test
    fun aLostLinkWithNothingGoingOnSaysNothing() {
        flow.linkLost()
        assertEquals(emptyList(), buzzes())
        assertEquals(emptyList(), status.shown.toList())
    }

    @Test
    fun aSecondAnswerIsNotTyped() {
        out.atOnce = false
        say()
        say()
        recognizer.answer("едно", request = 0)
        recognizer.answer("едно", request = 0)
        recognizer.answer("две", request = 1)
        recognizer.answer("две", request = 1)
        out.finish()
        out.finish()
        assertEquals(listOf(keys("Едно"), keys(" две")), typed())
    }

    @Test
    fun answersAtOnceAreTypedOnceEach() {
        recognizer.atOnce = "да"
        say()
        say()
        assertEquals(listOf(keys("Да"), keys(" да")), typed())
    }

    private fun assertBusy() {
        val before = out.batches.size
        flow.undo()
        assertEquals(DictationNote.StillTyping, status.field)
        status.shown.clear()
        flow.retype()
        assertEquals(DictationNote.StillTyping, status.field)
        assertEquals(before, out.batches.size)
    }

    @Test
    fun noCorrectionWhileRecordingRecognisingOrTyping() {
        dictate("да")
        hold()
        assertBusy()
        flow.release(BULGARIAN)
        assertBusy()
        out.atOnce = false
        recognizer.answer("не")
        assertBusy()
        out.finish()
        flow.undo()
        assertEquals(DictationNote.Deleted, status.field)
    }

    @Test
    fun undoDeletesAndTakesBackThePosition() {
        dictate("да")
        dictate("не")
        flow.undo()
        assertEquals(backspaces(3), out.batches.last())
        assertEquals(DictationNote.Deleted, status.field)
        dictate("те")
        assertEquals(keys(" те"), out.batches.last())
    }

    @Test
    fun retypeKeepsTheFieldAndTheComposer() {
        dictate("да")
        flow.retype()
        assertEquals(backspaces(2) + keys("Да"), out.batches.last())
        assertEquals("Да", status.field)
        dictate("не")
        assertEquals(keys(" не"), out.batches.last())
    }

    @Test
    fun aRefusedRetypeSaysSo() {
        flow.retype()
        assertEquals(DictationNote.CaretElsewhere, status.field)
        assertEquals(emptyList(), typed())
    }

    @Test
    fun noCorrectionWhileACorrectionIsTyping() {
        dictate("да")
        out.atOnce = false
        flow.retype()
        assertBusy()
        out.finish()
        flow.undo()
        assertEquals(DictationNote.Deleted, status.field)
        assertBusy()
        out.finish()
        flow.undo()
        assertEquals(DictationNote.CaretElsewhere, status.field)
    }

    @Test
    fun anInterruptedCorrectionIsOver() {
        dictate("да")
        out.atOnce = false
        flow.retype()
        out.finish(completed = false)
        flow.undo()
        assertEquals(DictationNote.CaretElsewhere, status.field)
    }

    @Test
    fun aSecondTalkButtonDoesNothingWhileTheFirstIsHeld() {
        hold()
        recorder.ready()
        flow.press(ENGLISH)
        scheduler.advanceBy(300)
        flow.release(ENGLISH)
        assertEquals(1, recorder.starts)
        assertEquals(0, recorder.stops)
        flow.release(BULGARIAN)
        assertEquals(listOf(BULGARIAN), recognizer.languages)
    }

    @Test
    fun englishIsRecognisedAndTypedAsEnglish() {
        flow.press(ENGLISH)
        scheduler.advanceBy(200)
        flow.release(ENGLISH)
        assertEquals(listOf(ENGLISH), recognizer.languages)
        recognizer.answer("Hi")
        assertEquals("Hi", status.field)
        val hi = listOf(KeyStroke(Keys.H, Mods.SHIFT), KeyStroke(Keys.I)).map { KeyStep.Tap(it) }
        assertEquals(listOf<List<KeyStep>>(hi), typed())
    }

    private val enter = listOf<KeyStep>(KeyStep.Tap(KeyStroke(Keys.ENTER)))

    @Test
    fun enterStartsANewSentence() {
        dictate("да")
        flow.enter()
        assertEquals(DictationNote.Entered, status.field)
        dictate("не")
        assertEquals(listOf(keys("Да"), enter, keys("Не")), typed())
    }

    @Test
    fun enterWaitsForWhatWasSaidBeforeIt() {
        say()
        flow.enter()
        say()
        assertEquals(emptyList(), typed())
        recognizer.answer("да", request = 0)
        recognizer.answer("не", request = 1)
        assertEquals(listOf(keys("Да"), enter, keys("Не")), typed())
    }

    @Test
    fun afterEnterTheLastDictationIsNotDeleted() {
        dictate("да")
        flow.enter()
        flow.undo()
        assertEquals(DictationNote.CaretElsewhere, status.field)
    }

    @Test
    fun enterWithoutALinkSaysSo() {
        connected = false
        flow.enter()
        assertEquals(DictationNote.NoLink, status.field)
        assertEquals(emptyList(), typed())
    }

    @Test
    fun enterFromBeforeALostLinkIsForgotten() {
        say()
        flow.enter()
        loseLink()
        recognizer.answer("да")
        assertEquals("да", status.field)
        assertEquals(emptyList(), typed())
    }
}
