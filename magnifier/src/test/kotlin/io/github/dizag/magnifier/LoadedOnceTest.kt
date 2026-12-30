package io.github.dizag.magnifier

import io.github.dizag.magnifier.Answer.Failed
import io.github.dizag.magnifier.Answer.NotLoaded
import io.github.dizag.magnifier.Answer.Ready
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class LoadedOnceTest {
    private val worker = ManualQueue()
    private val main = ManualQueue()
    private val answers = mutableListOf<Answer<String>>()
    private val reports = mutableListOf<String>()
    private var loads = 0

    private fun loaded(load: () -> String = { "engine" }) =
        LoadedOnce({ loads++; load() }, worker, main, "Engine", reports::add)

    private fun LoadedOnce<String>.question(use: (String) -> String) = ask(use) { answers.add(it) }

    private fun runAll() {
        worker.runAll()
        main.runAll()
    }

    @Test
    fun loadsOnlyOnce() {
        val loaded = loaded()
        worker.runAll()
        assertEquals(0, loads) // nothing was needed yet

        loaded.prepare()
        assertEquals(0, loads) // not on the caller's thread
        worker.runAll()
        assertEquals(1, loads)

        loaded.prepare()
        loaded.question { "$it 1" }
        loaded.question { "$it 2" }
        runAll()

        assertEquals(1, loads)
        assertEquals(listOf<Answer<String>>(Ready("engine 1"), Ready("engine 2")), answers)
    }

    @Test
    fun failedLoadAnswersNotLoaded() {
        val loaded = loaded { throw UnsatisfiedLinkError("no library") }
        var used = false

        loaded.question { used = true; it }
        runAll()
        loaded.question { used = true; it }
        runAll()

        assertEquals(listOf<Answer<String>>(NotLoaded, NotLoaded), answers)
        assertEquals(1, loads) // a failed load is not tried again
        assertFalse(used)
    }

    @Test
    fun failedUseAnswersFailedAndNextWorks() {
        val loaded = loaded()

        loaded.question { error("secret") }
        loaded.question { throw UnsatisfiedLinkError("secret") }
        loaded.question { it }
        runAll()

        assertEquals(listOf(Failed, Failed, Ready("engine")), answers)
        assertEquals(1, loads)
    }

    @Test
    fun answersInOrderOnMain() {
        val loaded = loaded()

        loaded.question { "first" }
        loaded.question { error("second") }
        loaded.question { "third" }
        assertEquals(emptyList(), answers)
        worker.runAll()
        assertEquals(emptyList(), answers) // only the main queue answers
        main.runAll()

        assertEquals(listOf(Ready("first"), Failed, Ready("third")), answers)
    }

    @Test
    fun reportNamesOnlyTheKindOfError() {
        loaded().question { error("the text of a photo") }
        loaded { throw IllegalArgumentException("a path") }.question { it }
        runAll()

        assertEquals(
            listOf("Engine failed: IllegalStateException", "Engine not loaded: IllegalArgumentException"),
            reports,
        )
    }
}
