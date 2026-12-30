package io.github.dizag.magnifier.voice

import io.github.dizag.magnifier.LoadedOnce
import io.github.dizag.magnifier.ManualQueue
import io.github.dizag.magnifier.core.reading.Speech
import io.github.dizag.magnifier.core.reading.SpeechEnd
import io.github.dizag.magnifier.core.reading.SpeechEnd.FAILED
import io.github.dizag.magnifier.core.reading.SpeechEnd.FINISHED
import io.github.dizag.magnifier.core.reading.SpeechEnd.STOPPED
import io.github.dizag.magnifier.core.text.ReadingLanguage.BULGARIAN
import io.github.dizag.magnifier.core.voice.SentenceVoice
import io.github.dizag.magnifier.voice.PlayEnd.INTERRUPTED
import io.github.dizag.magnifier.voice.PlayEnd.PLAYED
import kotlin.test.Test
import kotlin.test.assertEquals

class BulgarianVoiceTest {
    private val worker = ManualQueue()
    private val main = ManualQueue()
    private val sentences = FakeSentences()
    private val player = FakePlayer()
    private var load: () -> SentenceVoice = { sentences }
    private val voice = BulgarianVoice(LoadedOnce({ load() }, worker, main, "Voice") {}, player, main)
    private val ends = mutableListOf<SpeechEnd>()

    private fun begin(): Speech = voice.begin(BULGARIAN) { ends += it }

    private fun said(vararg texts: String): Speech = begin().apply { texts.forEach(::say) }

    /** Both threads run until neither has anything to do. */
    private fun runAll() = repeat(10) {
        worker.runAll()
        main.runAll()
    }

    private fun played(end: PlayEnd = PLAYED) {
        player.answer(end)
        runAll()
    }

    @Test
    fun theFirstPieceIsHeardBeforeTheSecondIsMade() {
        said("Сол. Вода. Олио.")
        repeat(2) { // first the pieces, then the sound of one
            worker.runAll()
            assertEquals(emptyList(), player.played) // the player is touched only on main
            main.runAll()
        }
        assertEquals(listOf("Сол."), sentences.made)
        assertEquals(listOf("Сол."), player.played)
    }

    @Test
    fun onlyOnePieceIsMadeAhead() {
        said("Сол. Вода. Олио. Лук.")
        runAll()
        assertEquals(listOf("Сол.", "Вода."), sentences.made)
        played()
        assertEquals(listOf("Сол.", "Вода."), player.played)
        assertEquals(listOf("Сол.", "Вода.", "Олио."), sentences.made)
    }

    @Test
    fun whatIsSaidLaterIsHeardInOrder() {
        val speech = said("Сол. Вода.")
        speech.say("Олио.")
        runAll()
        played()
        played()
        played()
        speech.say("Лук.")
        runAll()
        assertEquals(listOf("Сол.", "Вода.", "Олио.", "Лук."), player.played)
    }

    @Test
    fun aLineIsPreparedOnlyWhenItsTurnComes() {
        said("Съставки\nСол. Вода.\n\nПриготвяне")
        runAll()
        assertEquals(listOf("Съставки", "Сол. Вода."), sentences.asked)
        repeat(3) { played() }
        assertEquals(listOf("Съставки", "Сол. Вода.", "Приготвяне"), sentences.asked)
        assertEquals(listOf("Съставки", "Сол.", "Вода.", "Приготвяне"), player.played)
    }

    @Test
    fun theSpeechIsFinishedOnceAfterEndAndTheLastSound() {
        val speech = said("Сол. Вода.")
        runAll()
        played()
        played()
        assertEquals(emptyList(), ends)
        speech.end()
        assertEquals(emptyList(), ends) // not from inside end
        runAll()
        speech.end()
        speech.stop()
        runAll()
        assertEquals(listOf(FINISHED), ends)
    }

    @Test
    fun endBeforeTheLastSoundWaitsForIt() {
        said("Сол. Вода.").end()
        runAll()
        played()
        assertEquals(emptyList(), ends)
        played()
        assertEquals(listOf(FINISHED), ends)
        assertEquals(1, player.stops) // the phone may use its sound again
    }

    @Test
    fun aSpeechWithNothingToHearFinishes() {
        said("", "…").end()
        runAll()
        assertEquals(listOf(FINISHED), ends)
        assertEquals(emptyList(), player.played)
    }

    @Test
    fun stopSilencesAndGivesOneStopped() {
        val speech = said("Сол. Вода. Олио.")
        runAll()
        speech.stop()
        speech.stop()
        assertEquals(1, player.stops)
        assertEquals(emptyList(), ends) // not from inside stop
        speech.say("Лук.")
        speech.end()
        played()
        assertEquals(listOf("Сол."), player.played)
        assertEquals(listOf("Сол.", "Вода."), sentences.made)
        assertEquals(listOf(STOPPED), ends)
    }

    @Test
    fun aPieceThatIsBeingMadeWhenTheSpeechIsStoppedIsNotHeard() {
        val speech = said("Сол.")
        worker.runAll()
        main.runAll()
        worker.runAll()
        speech.stop()
        runAll()
        assertEquals(listOf("Сол."), sentences.made)
        assertEquals(emptyList(), player.played)
        assertEquals(listOf(STOPPED), ends)
    }

    @Test
    fun aNewSpeechStopsTheOneBeforeIt() {
        said("Сол. Вода.")
        runAll()
        said("Олио.").end()
        assertEquals(1, player.stops)
        runAll()
        assertEquals(listOf(STOPPED), ends)
        assertEquals(listOf("Сол.", "Олио."), player.played)
        played()
        assertEquals(listOf(STOPPED, FINISHED), ends)
    }

    @Test
    fun aVoiceThatDoesNotLoadFailsTheSpeechAndEachAfterIt() {
        load = { error("no file") }
        said("Сол.", "Вода.").end()
        runAll()
        assertEquals(listOf(FAILED), ends)
        said("Олио.")
        runAll()
        assertEquals(listOf(FAILED, FAILED), ends)
        assertEquals(emptyList(), player.played)
    }

    @Test
    fun aPieceThatCannotBeMadeIsLeftOutAndToldAtTheEnd() {
        sentences.bad = "Вода."
        said("Сол. Вода. Олио.").end()
        runAll()
        played()
        assertEquals(emptyList(), ends)
        played()
        assertEquals(listOf("Сол.", "Олио."), player.played)
        assertEquals(listOf(FAILED), ends)
    }

    @Test
    fun aLineThatCannotBePreparedIsLeftOutAndToldAtTheEnd() {
        sentences.bad = "Вода. Лук."
        said("Сол.\nВода. Лук.\nОлио.").end()
        runAll()
        played()
        played()
        assertEquals(listOf("Сол.", "Олио."), player.played)
        assertEquals(listOf(FAILED), ends)
    }

    @Test
    fun whatNeedsTheSoundOfThePhoneStopsTheSpeech() {
        said("Сол. Вода. Олио.")
        runAll()
        played(INTERRUPTED)
        assertEquals(listOf("Сол."), player.played)
        assertEquals(listOf(STOPPED), ends)
    }

    @Test
    fun aPlayerThatCannotPlayFailsTheSpeech() {
        said("Сол. Вода. Олио.")
        runAll()
        played(PlayEnd.FAILED)
        assertEquals(listOf("Сол."), player.played)
        assertEquals(listOf(FAILED), ends)
    }
}
