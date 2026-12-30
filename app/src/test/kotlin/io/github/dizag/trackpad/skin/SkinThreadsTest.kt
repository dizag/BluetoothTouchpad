package io.github.dizag.trackpad.skin

import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val LIMIT_MS = 2_000L

class SkinThreadsTest {
    private val waker = Waker()
    private val reports = CopyOnWriteArrayList<String>()
    private val fault = SkinFault(reports::add) {}
    private var cleared = 0
    private val names = CopyOnWriteArrayList<String>()
    private val threads = SkinThreads(
        waker,
        fault,
        SkinConfig().pace,
        LIMIT_MS,
        onThread = { names += Thread.currentThread().name },
        beforeStart = { cleared++ },
    )
    private val started = mutableListOf<Drawing>()

    private fun start(prepare: () -> Unit = {}, frame: (Float) -> Boolean) =
        threads.start(prepare, frame)!!.also { started += it }

    private fun CountDownLatch.reached() = await(LIMIT_MS, TimeUnit.MILLISECONDS)

    private fun Drawing.end() {
        val start = System.nanoTime()
        awaitEndBriefly()
        assertTrue(System.nanoTime() - start < LIMIT_MS * 1_000_000, "the thread did not end")
    }

    @AfterTest
    fun stopAll() = started.forEach { it.stop() }

    @Test
    fun itPreparesAndDrawsOnOneThreadOfItsOwn() {
        val drawn = CountDownLatch(1)

        val drawing = start({ names += Thread.currentThread().name }) {
            names += Thread.currentThread().name
            drawn.countDown()
            false
        }

        assertTrue(drawn.reached())
        drawing.stop()
        drawing.end()
        assertEquals(listOf("skin", "skin", "skin"), names)
        assertEquals(1, cleared)
    }

    @Test
    fun aWakeReachesTheThreadThatDraws() {
        val drawn = CountDownLatch(1)
        val again = CountDownLatch(2)
        start {
            drawn.countDown()
            again.countDown()
            false
        }
        assertTrue(drawn.reached())

        waker.wake()

        assertTrue(again.reached())
    }

    @Test
    fun aNewThreadStopsTheLastAndWaitsForItsFrame() {
        val log = CopyOnWriteArrayList<String>()
        val inFrame = CountDownLatch(1)
        val goOn = CountDownLatch(1)
        val newDrawn = CountDownLatch(1)
        val old = start {
            inFrame.countDown()
            goOn.reached()
            log += "old"
            true
        }
        assertTrue(inFrame.reached())

        val new = start({ log += "prepare" }) {
            log += "new"
            newDrawn.countDown()
            false
        }
        assertFalse(newDrawn.await(50, TimeUnit.MILLISECONDS))
        goOn.countDown()

        assertTrue(newDrawn.reached())
        old.end()
        new.stop()
        new.end()
        assertEquals(listOf("old", "prepare", "new"), log)
    }

    @Test
    fun aThreadStoppedWhileItWaitsDoesNothing() {
        val inFrame = CountDownLatch(1)
        val goOn = CountDownLatch(1)
        start {
            inFrame.countDown()
            goOn.reached()
            true
        }
        assertTrue(inFrame.reached())
        val log = CopyOnWriteArrayList<String>()
        val new = start({ log += "prepare" }) { log.add("new") }

        new.stop()
        goOn.countDown()

        new.end()
        assertEquals(emptyList(), log)
    }

    @Test
    fun anErrorTurnsTheSkinOff() {
        start { error("broken") }.end()

        assertEquals(listOf("IllegalStateException"), reports)
        assertNull(threads.start({}) { true })
    }

    @Test
    fun anErrorInPreparingTurnsTheSkinOff() {
        start({ error("broken") }) { true }.end()

        assertTrue(fault.failed)
    }

    @Test
    fun aFrameThatHangsIsNotWaitedForLong() {
        val brief = SkinThreads(waker, fault, SkinConfig().pace, longestWaitMs = 20, onThread = {}, beforeStart = {})
        val inFrame = CountDownLatch(1)
        val goOn = CountDownLatch(1)
        val drawing = brief.start({}) {
            inFrame.countDown()
            goOn.reached()
        }!!
        assertTrue(inFrame.reached())
        drawing.stop()

        drawing.awaitEndBriefly()

        assertEquals(1, goOn.count)
        goOn.countDown()
    }

    @Test
    fun anErrorAfterTheStopIsNoFailure() {
        val inFrame = CountDownLatch(1)
        val goOn = CountDownLatch(1)
        val drawing = start {
            inFrame.countDown()
            goOn.reached()
            error("the surface is gone")
        }
        assertTrue(inFrame.reached())

        drawing.stop()
        goOn.countDown()

        drawing.end()
        assertFalse(fault.failed)
    }
}
