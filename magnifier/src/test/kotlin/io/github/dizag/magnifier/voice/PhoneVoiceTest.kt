package io.github.dizag.magnifier.voice

import io.github.dizag.magnifier.core.reading.Speech
import io.github.dizag.magnifier.core.reading.SpeechEnd
import io.github.dizag.magnifier.core.reading.SpeechEnd.FAILED
import io.github.dizag.magnifier.core.reading.SpeechEnd.FINISHED
import io.github.dizag.magnifier.core.reading.SpeechEnd.NO_ENGINE
import io.github.dizag.magnifier.core.reading.SpeechEnd.NO_VOICE
import io.github.dizag.magnifier.core.reading.SpeechEnd.STOPPED
import io.github.dizag.magnifier.core.text.ReadingLanguage
import io.github.dizag.magnifier.core.text.ReadingLanguage.BULGARIAN
import io.github.dizag.magnifier.core.text.ReadingLanguage.ENGLISH
import io.github.dizag.magnifier.core.text.ReadingLanguage.FRENCH
import io.github.dizag.shared.ManualQueue
import kotlin.test.Test
import kotlin.test.assertEquals

class PhoneVoiceTest {
    private val main = ManualQueue()
    private val start = FakeStart()
    private val engine = FakeEngine()
    private val voice = PhoneVoice(start::open, main)
    private val ends = mutableListOf<SpeechEnd>()

    private fun begin(language: ReadingLanguage = ENGLISH): Speech = voice.begin(language) { ends += it }

    private fun started(with: TtsEngine? = engine) {
        start.answer(with)
        main.runAll()
    }

    private fun said(piece: FakeEngine.Piece, ok: Boolean = true) {
        start.done(piece, ok)
        main.runAll()
    }

    /** What is over by now, once the queue has run. */
    private fun endsNow(): List<SpeechEnd> {
        main.runAll()
        return ends
    }

    @Test
    fun theEngineIsOpenedOnFirstUseAndOnce() {
        assertEquals(0, start.count)
        begin().stop()
        begin()
        assertEquals(1, start.count)
        started()
        begin()
        assertEquals(1, start.count)
    }

    @Test
    fun textSaidBeforeTheEngineIsReadyIsSaidWhenItIs() {
        val speech = begin()
        speech.say("One.")
        speech.say("Two.")
        speech.end()
        start.answer(engine)
        assertEquals(emptyList(), engine.texts) // the engine is touched only on main
        main.runAll()
        said(engine.pieces[0])
        assertEquals(listOf("One.", "Two."), engine.texts)
        assertEquals(emptyList(), ends)
        said(engine.pieces[1])
        assertEquals(listOf(FINISHED), ends)
    }

    @Test
    fun eachLineIsSaidApart() {
        val speech = begin()
        speech.say("Serves 4\n250 g butter")
        started()
        speech.say("Eggs 2\n\n½ tsp salt")
        assertEquals(listOf("Serves 4", "250 g butter", "Eggs 2", "½ tsp salt"), engine.texts)
    }

    @Test
    fun theVoiceIsOfTheLanguage() {
        begin(FRENCH).say("Un.")
        started()
        assertEquals("french", engine.pieces.single().voice.name)
    }

    @Test
    fun withoutAVoiceTheEngineIsNotAskedToSpeak() {
        val speech = begin(BULGARIAN)
        speech.say("Едно.")
        started()
        speech.say("Две.")
        speech.end()
        assertEquals(listOf(NO_VOICE), endsNow())
        assertEquals(emptyList(), engine.texts)
    }

    @Test
    fun aMissingVoiceIsNotReportedFromInsideBegin() {
        begin()
        started()
        begin(BULGARIAN)
        assertEquals(emptyList(), ends)
        assertEquals(listOf(STOPPED, NO_VOICE), endsNow())
    }

    @Test
    fun anEngineThatDoesNotStartGivesNoEngine() {
        val speech = begin()
        speech.say("One.")
        started(with = null)
        speech.end()
        assertEquals(listOf(NO_ENGINE), endsNow())
    }

    @Test
    fun anEngineThatDidNotStartIsTriedAgain() {
        begin()
        started(with = null)
        begin().say("One.")
        assertEquals(2, start.count)
        started()
        assertEquals(listOf("One."), engine.texts)
    }

    @Test
    fun longTextIsGivenInPieces() {
        val small = FakeEngine(longest = 10)
        val speech = begin()
        speech.say("One. Two. Three four five.")
        speech.end()
        started(small)
        assertEquals(listOf("One. Two.", "Three four", "five."), small.texts)
        small.pieces.dropLast(1).forEach { said(it) }
        assertEquals(emptyList(), ends)
        said(small.pieces.last())
        assertEquals(listOf(FINISHED), ends)
    }

    @Test
    fun finishedComesOnceAfterTheEndAndTheLastPiece() {
        val speech = begin()
        started()
        speech.say("One.")
        said(engine.pieces[0])
        assertEquals(emptyList(), ends) // more could come
        speech.say("Two.")
        speech.end()
        assertEquals(emptyList(), endsNow())
        said(engine.pieces[1])
        said(engine.pieces[1])
        speech.stop()
        assertEquals(listOf(FINISHED), endsNow())
        assertEquals(0, engine.stops)
    }

    @Test
    fun anEndAfterEverythingIsSaidFinishesLater() {
        val speech = begin()
        started()
        speech.say("One.")
        said(engine.pieces[0])
        speech.end()
        assertEquals(emptyList(), ends)
        assertEquals(listOf(FINISHED), endsNow())
    }

    @Test
    fun stopGivesOneStoppedAndNothingAfterIt() {
        val speech = begin()
        started()
        speech.say("One.")
        speech.end()
        speech.stop()
        speech.stop()
        assertEquals(1, engine.stops)
        assertEquals(emptyList(), ends) // not from inside stop
        said(engine.pieces[0], ok = false)
        speech.say("Two.")
        assertEquals(listOf(STOPPED), endsNow())
        assertEquals(listOf("One."), engine.texts)
    }

    @Test
    fun stopBeforeTheEngineIsReadyKeepsItSilent() {
        val speech = begin()
        speech.say("One.")
        speech.stop()
        started()
        assertEquals(listOf(STOPPED), ends)
        assertEquals(emptyList(), engine.texts)
    }

    @Test
    fun lateNewsOfAStoppedSpeechDoesNotEndTheNext() {
        val old = begin()
        started()
        old.say("One.")
        old.stop()
        val next = begin()
        next.say("Two.")
        next.end()
        said(engine.pieces[0], ok = false)
        said(engine.pieces[0])
        assertEquals(listOf(STOPPED), ends)
        said(engine.pieces[1])
        assertEquals(listOf(STOPPED, FINISHED), ends)
    }

    @Test
    fun aNewSpeechStopsTheOneBeforeIt() {
        begin().say("One.")
        started()
        begin().say("Two.")
        assertEquals(1, engine.stops)
        assertEquals(listOf(STOPPED), endsNow())
    }

    @Test
    fun theVoicesAreAskedForAtEachBegin() {
        begin().say("One.")
        started()
        engine.offers = listOf(offered("new"))
        begin().say("Two.")
        assertEquals(2, engine.timesAsked)
        assertEquals(listOf("english", "new"), engine.pieces.map { it.voice.name })
    }

    @Test
    fun aRefusedPieceFailsTheSpeechOnce() {
        val speech = begin()
        started()
        engine.refuses = true
        speech.say("One.")
        assertEquals(emptyList(), ends) // not from inside say
        speech.say("Two.")
        speech.end()
        assertEquals(listOf(FAILED), endsNow())
    }

    @Test
    fun anErrorFailsTheSpeechOnceAndSilencesTheRest() {
        val speech = begin()
        started()
        speech.say("One.")
        speech.say("Two.")
        speech.end()
        said(engine.pieces[0], ok = false)
        said(engine.pieces[1])
        assertEquals(listOf(FAILED), ends)
        assertEquals(1, engine.closes)
    }

    @Test
    fun anEngineThatLetASpeechDownIsReplaced() {
        begin(BULGARIAN)
        started()
        assertEquals(1, engine.closes)
        val second = FakeEngine()
        begin().say("One.")
        assertEquals(2, start.count)
        started(second)
        assertEquals(listOf("One."), second.texts)
    }

    /** A whole speech on an engine that died since the one before it; another engine is on its way. */
    private fun beginOnADeadEngine(): Speech {
        begin().stop()
        started()
        ends.clear()
        engine.offers = null
        return begin().also {
            it.say("One.")
            it.end()
            main.runAll()
        }
    }

    @Test
    fun anEngineThatDoesNotAnswerIsReopenedForTheSameSpeech() {
        beginOnADeadEngine()
        assertEquals(emptyList(), ends)
        assertEquals(1, engine.closes)
        assertEquals(2, start.count)
        val second = FakeEngine()
        started(second)
        assertEquals(listOf("One."), second.texts)
        said(second.pieces[0])
        assertEquals(listOf(FINISHED), ends)
    }

    @Test
    fun aReopenedEngineThatDoesNotAnswerEitherFailsTheSpeech() {
        beginOnADeadEngine()
        val second = FakeEngine().apply { offers = null }
        started(second)
        assertEquals(listOf(FAILED), ends)
        assertEquals(1, second.closes)
        assertEquals(2, start.count)
    }

    @Test
    fun anEngineThatCannotBeReopenedFailsTheSpeech() {
        beginOnADeadEngine()
        started(with = null)
        assertEquals(listOf(FAILED), ends)
        assertEquals(2, start.count)
    }

    @Test
    fun eachSpeechMayReopenTheEngineOnce() {
        beginOnADeadEngine()
        val second = FakeEngine()
        started(second)
        second.offers = null
        begin().say("Two.")
        assertEquals(3, start.count)
        val third = FakeEngine()
        started(third)
        assertEquals(listOf("Two."), third.texts)
    }

    @Test
    fun stopWhileTheEngineIsReopenedKeepsItSilent() {
        val speech = beginOnADeadEngine()
        speech.stop()
        val second = FakeEngine()
        started(second)
        assertEquals(listOf(STOPPED), ends)
        assertEquals(emptyList(), second.texts)
        begin().say("Two.")
        assertEquals(listOf("Two."), second.texts)
        assertEquals(2, start.count)
    }

    @Test
    fun closeWhileTheEngineIsReopenedClosesItToo() {
        beginOnADeadEngine()
        voice.close()
        val second = FakeEngine()
        started(second)
        assertEquals(1, second.closes)
        assertEquals(emptyList(), second.texts)
        assertEquals(listOf(STOPPED), ends)
    }

    @Test
    fun closeEndsTheSpeechAndTheEngine() {
        begin().say("One.")
        started()
        voice.close()
        voice.close()
        assertEquals(1, engine.closes)
        assertEquals(listOf(STOPPED), endsNow())
    }

    @Test
    fun anEngineReadyAfterCloseIsClosed() {
        begin().say("One.")
        voice.close()
        started()
        assertEquals(1, engine.closes)
        assertEquals(emptyList(), engine.texts)
        assertEquals(listOf(STOPPED), ends)
    }

    @Test
    fun aSpeechAfterCloseHasNoEngine() {
        voice.close()
        begin().say("One.")
        assertEquals(0, start.count)
        assertEquals(listOf(NO_ENGINE), endsNow())
    }
}
