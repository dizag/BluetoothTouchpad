package io.github.dizag.trackpad.speech

import io.github.dizag.trackpad.ManualQueue
import io.github.dizag.trackpad.core.dictation.Recognition
import io.github.dizag.trackpad.core.dictation.Recognition.NoModel
import io.github.dizag.trackpad.core.dictation.Recognition.Text
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class QueuedRecognizerTest {
    private val worker = ManualQueue()
    private val core = ManualQueue()
    private val texts = mutableListOf<Recognition>()
    private val reports = mutableListOf<String>()
    private var loads = 0
    private var engine = SpeechEngine { "дължина ${it.size}" }

    private fun recognizer(load: () -> SpeechEngine = { engine }) =
        QueuedRecognizer({ loads++; load() }, worker, core, reports::add)

    private fun loud(size: Int) = FloatArray(size) { if (it % 2 == 0) 0.5f else -0.5f }

    private fun QueuedRecognizer.hear(samples: FloatArray) = recognize(samples) { texts.add(it) }

    private fun runAll() {
        worker.runAll()
        core.runAll()
    }

    @Test
    fun loadsOnceOnTheWorkerAndAnswersInOrderOnTheCore() {
        val recognizer = recognizer()
        worker.runAll()
        assertEquals(0, loads) // nothing was said yet

        recognizer.hear(loud(1600))
        recognizer.hear(loud(3200))
        worker.runAll()
        assertEquals(emptyList(), texts)
        core.runAll()

        assertEquals(1, loads)
        assertEquals(listOf<Recognition>(Text("дължина 1600"), Text("дължина 3200")), texts)
    }

    @Test
    fun aPreparedEngineIsLoadedBeforeTheFirstRecordingAndOnlyOnce() {
        val recognizer = recognizer()
        recognizer.prepare()
        assertEquals(0, loads)
        worker.runAll()
        assertEquals(1, loads)

        recognizer.hear(loud(1600))
        runAll()
        assertEquals(1, loads)
        assertEquals(listOf<Recognition>(Text("дължина 1600")), texts)
    }

    @Test
    fun aQuietRecordingIsNotRecognised() {
        var asked = false
        engine = SpeechEngine { asked = true; "нещо" }

        recognizer().hear(FloatArray(32_000))
        runAll()

        assertEquals(listOf<Recognition>(Text("")), texts)
        assertFalse(asked)
    }

    @Test
    fun answersEveryRequestWhenLoadingFails() {
        val recognizer = recognizer { throw UnsatisfiedLinkError("no library") }

        recognizer.hear(loud(1600))
        recognizer.hear(loud(1600))
        // What was said makes no difference without a model.
        recognizer.hear(FloatArray(1600))
        runAll()

        assertEquals(listOf<Recognition>(NoModel, NoModel, NoModel), texts)
        assertEquals(1, loads)
        assertEquals(listOf("Speech model not loaded: UnsatisfiedLinkError"), reports)
    }

    @Test
    fun aFailedRecognitionGivesEmptyAndTheNextOneWorks() {
        engine = SpeechEngine { if (it.size == 1600) error("secret") else "добре" }
        val recognizer = recognizer()

        recognizer.hear(loud(1600))
        recognizer.hear(loud(3200))
        runAll()

        assertEquals(listOf<Recognition>(Text(""), Text("добре")), texts)
        assertEquals(listOf("Speech recognition failed: IllegalStateException"), reports)
    }
}
