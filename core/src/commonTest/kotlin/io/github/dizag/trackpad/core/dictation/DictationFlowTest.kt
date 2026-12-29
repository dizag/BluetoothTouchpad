package io.github.dizag.trackpad.core.dictation

import io.github.dizag.trackpad.core.Buzz
import io.github.dizag.trackpad.core.FakeScheduler
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.layout.Layouts
import io.github.dizag.trackpad.core.output.KeyStep
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.HostOs
import io.github.dizag.trackpad.core.text.TextComposer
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
        Typist(out, { profile }, {}, { false }, { KeyStroke(Keys.ENTER, Mods.SHIFT) })
    private val flow = DictationFlow(
        recorder, recognizer, composer, typist, haptics, status, scheduler, { connected },
    )

    private fun hold() {
        flow.press()
        scheduler.advanceBy(200)
    }

    /** One whole recording; the recogniser still owes its answer. */
    private fun say() {
        hold()
        recorder.ready()
        flow.release()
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
        flow.press()
        scheduler.advanceBy(150)
        flow.release()
        scheduler.advanceBy(1000)
        assertEquals(0, recorder.starts)
        assertEquals(emptyList(), buzzes())
        assertEquals(emptyList(), status.shown.toList())
    }

    @Test
    fun buzzesWhenMicIsReady() {
        hold()
        assertEquals(1, recorder.starts)
        assertEquals(emptyList(), buzzes())
        recorder.ready()
        assertEquals(listOf(Buzz.LISTENING), buzzes())
        assertEquals("слушам", status.field)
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
    fun emptyResult() {
        dictate("")
        assertEquals(Buzz.NOTHING_HEARD, buzzes().last())
        assertEquals("не чух нищо", status.field)
        assertEquals(emptyList(), typed())
    }

    @Test
    fun aModelThatIsNotThereHasItsOwnMessage() {
        say()
        recognizer.noModel()
        assertEquals(Buzz.NOTHING_HEARD, buzzes().last())
        assertEquals("моделът за реч не е зареден", status.field)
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
        flow.release()
        assertEquals(listOf(Buzz.NO_LINK), buzzes())
        assertEquals("няма връзка", status.field)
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
        assertEquals("няма връзка", status.field)
        flow.release()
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
        flow.release()
        assertEquals(1, recorder.stops)
        assertEquals(1, recognizer.heard.size)
    }

    @Test
    fun micErrorIsShown() {
        hold()
        recorder.fail()
        assertEquals("микрофонът не е достъпен", status.field)
        assertEquals(listOf(Buzz.NOTHING_HEARD), buzzes())
        flow.release()
        scheduler.advanceBy(60_000)
        assertEquals(0, recorder.stops)
        assertEquals(0, recognizer.heard.size)
        assertEquals(emptyList(), typed())
    }

    @Test
    fun skippedCharactersAreShown() {
        dictate("а€")
        assertEquals("пропуснати: €", status.field)
    }

    @Test
    fun undoAfterClickIsRefused() {
        dictate("да")
        typist.caretMoved()
        composer.caretMoved()
        flow.undo()
        assertEquals(listOf(keys("Да")), typed())
        assertEquals("мястото на курсора е сменено", status.field)
    }

    @Test
    fun shortPressWithNoLinkIsSilent() {
        connected = false
        flow.press()
        scheduler.advanceBy(150)
        flow.release()
        scheduler.advanceBy(1000)
        assertEquals(emptyList(), buzzes())
        assertEquals(emptyList(), status.shown.toList())
    }

    @Test
    fun aSecondPressWhileHeldIsIgnored() {
        flow.press()
        scheduler.advanceBy(150)
        flow.press()
        scheduler.advanceBy(50)
        assertEquals(1, recorder.starts)
        flow.press()
        scheduler.advanceBy(1000)
        assertEquals(1, recorder.starts)
    }

    @Test
    fun releaseWithoutARecordingDoesNothing() {
        flow.release()
        assertEquals(0, recorder.stops)
        assertEquals(emptyList(), status.shown.toList())
    }

    @Test
    fun aReleaseBeforeReadyIsAnOrdinaryOne() {
        recorder.samples = floatArrayOf()
        hold()
        flow.release()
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
        flow.release()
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
        assertFalse("не чух нищо" in status.shown)
        out.finish()
        assertEquals("не чух нищо", status.field)
        assertEquals(Buzz.NOTHING_HEARD, buzzes().last())
    }

    @Test
    fun skippedCharactersAreShownOnlyWhenTypingIsOver() {
        out.atOnce = false
        dictate("а€")
        assertEquals("А€", status.field)
        out.finish()
        assertEquals("пропуснати: €", status.field)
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
        assertEquals("още се въвежда", status.field)
        status.show("")
        flow.retype()
        assertEquals("още се въвежда", status.field)
        assertEquals(before, out.batches.size)
    }

    @Test
    fun noCorrectionWhileRecordingRecognisingOrTyping() {
        dictate("да")
        hold()
        assertBusy()
        flow.release()
        assertBusy()
        out.atOnce = false
        recognizer.answer("не")
        assertBusy()
        out.finish()
        flow.undo()
        assertEquals("изтрито", status.field)
    }

    @Test
    fun undoDeletesAndTakesBackThePosition() {
        dictate("да")
        dictate("не")
        flow.undo()
        assertEquals(backspaces(3), out.batches.last())
        assertEquals("изтрито", status.field)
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
        assertEquals("мястото на курсора е сменено", status.field)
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
        assertEquals("изтрито", status.field)
        assertBusy()
        out.finish()
        flow.undo()
        assertEquals("мястото на курсора е сменено", status.field)
    }

    @Test
    fun anInterruptedCorrectionIsOver() {
        dictate("да")
        out.atOnce = false
        flow.retype()
        out.finish(completed = false)
        flow.undo()
        assertEquals("мястото на курсора е сменено", status.field)
    }
}
