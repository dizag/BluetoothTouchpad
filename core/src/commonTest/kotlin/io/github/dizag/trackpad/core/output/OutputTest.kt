package io.github.dizag.trackpad.core.output

import io.github.dizag.trackpad.core.FakeScheduler
import io.github.dizag.trackpad.core.hid.FakeLink
import io.github.dizag.trackpad.core.hid.HidReport
import io.github.dizag.trackpad.core.hid.HidReport.Keyboard
import io.github.dizag.trackpad.core.hid.HidReport.Mouse
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys.A
import io.github.dizag.trackpad.core.hid.Keys.B
import io.github.dizag.trackpad.core.hid.Keys.C
import io.github.dizag.trackpad.core.hid.Keys.D
import io.github.dizag.trackpad.core.hid.Keys.E
import io.github.dizag.trackpad.core.hid.Keys.F
import io.github.dizag.trackpad.core.hid.Keys.G
import io.github.dizag.trackpad.core.hid.Keys.LEFT_ARROW
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.hid.MouseButton.LEFT
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OutputTest {
    private val link = FakeLink()
    private val sched = FakeScheduler()
    private val out = Output(link, sched)

    /** kotlin.test cannot infer the common type of a list of one report class and [FakeLink.sent]. */
    private fun assertEquals(expected: List<HidReport>, actual: List<HidReport>) =
        kotlin.test.assertEquals(expected, actual)

    private fun taps(vararg usages: Int): List<KeyStep> = usages.map { KeyStep.Tap(KeyStroke(it)) }

    @Test
    fun pendingMotionMerges() {
        out.move(3, 1)
        out.move(2, -4)
        sched.advanceBy(0)
        assertEquals(listOf(Mouse(0, 5, -3, 0, 0)), link.sent)
    }

    @Test
    fun motionNeverCrossesButton() {
        out.move(1, 0)
        out.button(LEFT, true)
        out.move(1, 0)
        sched.advanceBy(24)
        assertEquals(listOf(Mouse(0, 1, 0, 0, 0), Mouse(1, 0, 0, 0, 0), Mouse(1, 1, 0, 0, 0)), link.sent)
    }

    /** Faster than Bluetooth takes them, reports would wait in the phone and the cursor would lag. */
    @Test
    fun aFastFingerSendsOneReportPerIntervalAndLosesNothing() {
        repeat(250) {
            out.move(1, 0)
            out.wheel(0, 1)
            sched.advanceBy(4)
        }
        sched.advanceBy(12)
        val reports = link.sent.map { it as Mouse }
        assertTrue(reports.size <= 1000 / 12 + 2, "${reports.size} reports in a second")
        assertEquals(250, reports.sumOf { it.dx })
        assertEquals(250, reports.sumOf { it.pan })
    }

    @Test
    fun movementAfterARestIsSentAtOnce() {
        out.move(1, 0)
        sched.advanceBy(12)
        out.move(2, 0)
        sched.advanceBy(0)
        assertEquals(listOf(Mouse(0, 1, 0, 0, 0), Mouse(0, 2, 0, 0, 0)), link.sent)
    }

    @Test
    fun aClickDoesNotWaitForTheMovementsInterval() {
        out.move(1, 0)
        sched.advanceBy(4)
        out.move(2, 0)
        out.button(LEFT, true)
        sched.advanceBy(0)
        assertEquals(listOf(Mouse(0, 1, 0, 0, 0), Mouse(0, 2, 0, 0, 0), Mouse(1, 0, 0, 0, 0)), link.sent)
    }

    @Test
    fun movementWaitingForItsIntervalIsDroppedWithTheRest() {
        out.move(1, 0)
        sched.advanceBy(4)
        out.move(2, 0)
        sched.advanceBy(0)
        out.linkLost()
        sched.advanceBy(100)
        assertEquals(listOf(Mouse(0, 1, 0, 0, 0)), link.sent)
    }

    @Test
    fun largeMotionIsSplitNotLost() {
        out.wheel(200, 0)
        sched.advanceBy(0)
        assertEquals(listOf(Mouse(0, 0, 0, 127, 0)), link.sent)
        sched.advanceBy(12)
        assertEquals(200, link.sent.sumOf { (it as Mouse).wheel })
    }

    @Test
    fun scrollingBeyondWhatTheLinkTakesDoesNotPileUp() {
        out.wheel(3_000, -3_000)
        sched.advanceBy(1_000)
        assertEquals(List(2) { Mouse(0, 0, 0, 127, -127) }, link.sent)
    }

    @Test
    fun everyAxisIsSplitNotLost() {
        out.move(70_000, -70_000)
        out.wheel(-200, 250)
        sched.advanceBy(24)
        val reports = link.sent.map { it as Mouse }
        assertEquals(70_000, reports.sumOf { it.dx })
        assertEquals(-70_000, reports.sumOf { it.dy })
        assertEquals(-200, reports.sumOf { it.wheel })
        assertEquals(250, reports.sumOf { it.pan })
        assertTrue(reports.all { it.dx in -32767..32767 && it.dy in -32767..32767 })
        assertTrue(reports.all { it.wheel in -127..127 && it.pan in -127..127 })
    }

    @Test
    fun failedMotionIsNotRetried() {
        link.up = false
        out.move(1, 0)
        sched.advanceBy(12)
        link.up = true
        out.move(0, 1)
        sched.advanceBy(0)
        assertEquals(listOf(Mouse(0, 0, 1, 0, 0)), link.sent)
    }

    @Test
    fun batchesDoNotInterleave() {
        out.submit(taps(A, B))
        out.submit(taps(C))
        sched.advanceBy(1000)
        assertEquals(listOf(A, 0, B, 0, C, 0), link.sent.map { (it as Keyboard).usages.firstOrNull() ?: 0 })
    }

    @Test
    fun aKeyGoesDownAndUpAtOnceAndTheNextOneWaitsForBoth() {
        out.submit(taps(A))
        out.submit(taps(B))
        sched.advanceBy(23)
        assertEquals(listOf(Keyboard(0, A), Keyboard(0, 0)), link.sent)
        sched.advanceBy(1)
        assertEquals(listOf(Keyboard(0, A), Keyboard(0, 0), Keyboard(0, B), Keyboard(0, 0)), link.sent)
    }

    @Test
    fun pauseAddsItsTime() {
        var done: Boolean? = null
        out.submit(taps(A) + KeyStep.Pause(100) + KeyStep.Pause(50) + taps(B)) { done = it }
        sched.advanceBy(12)
        assertEquals(2, link.sent.size)
        sched.advanceBy(161) // t = 173; the press is due at 12 + 12 + 100 + 50
        assertEquals(2, link.sent.size)
        sched.advanceBy(1)
        assertEquals(listOf(Keyboard(0, B), Keyboard(0, 0)), link.sent.drop(2))
        assertEquals(true, done)
    }

    @Test
    fun batchEndsAfterItsTrailingPause() {
        var done: Boolean? = null
        out.submit(listOf(KeyStep.Pause(100))) { done = it }
        sched.advanceBy(99)
        assertEquals(null, done)
        sched.advanceBy(1)
        assertEquals(true, done)
    }

    @Test
    fun emptyBatchCompletes() {
        var done: Boolean? = null
        out.submit(emptyList()) { done = it }
        sched.advanceBy(0)
        assertEquals(true, done)
        assertTrue(link.attempted.isEmpty())
    }

    @Test
    fun callbackMayResubmit() {
        val results = mutableListOf<Boolean>()
        out.submit(taps(A)) { first ->
            results.add(first)
            out.submit(taps(B)) { results.add(it) }
        }
        sched.advanceBy(1000)
        assertEquals(listOf(true, true), results)
        assertEquals(listOf(Keyboard(0, A), Keyboard(0, 0), Keyboard(0, B), Keyboard(0, 0)), link.sent)
    }

    @Test
    fun callbackMayReleaseAll() {
        val results = mutableListOf<String>()
        out.submit(taps(A)) {
            results.add("first $it")
            out.releaseAll()
        }
        out.submit(taps(B)) { results.add("second $it") }
        sched.advanceBy(1000)
        assertEquals(listOf("first true", "second false"), results)
        assertEquals(listOf(Keyboard(0, A), Keyboard(0, 0)), link.sent)
    }

    @Test
    fun droppedCallbackMayResubmit() {
        var done: Boolean? = null
        out.submit(taps(A, A)) { out.submit(taps(B)) { done = it } }
        sched.advanceBy(0)
        out.releaseAll()
        sched.advanceBy(1000)
        assertEquals(true, done)
        assertEquals(Keyboard(0, B), link.sent[link.sent.lastIndex - 1])
    }

    @Test
    fun cursorMovesWhileTypingButClickWaits() {
        out.submit(taps(A, B))
        out.move(1, 0)
        out.button(LEFT, true)
        sched.advanceBy(1000)
        val click = link.sent.indexOfFirst { it is Mouse && it.buttons == 1 }
        assertTrue(link.sent.indexOfFirst { it is Mouse } < click)
        assertTrue(link.sent.indexOfLast { it is Keyboard } < click)
    }

    @Test
    fun aClickWhileTypingLandsWhereItWasMadeAndMovementAfterItWaitsWithIt() {
        out.submit(taps(A, B))
        out.move(7, 1)
        out.button(LEFT, true)
        out.move(5, 2)
        sched.advanceBy(12)
        out.button(LEFT, false)
        out.move(3, 0)
        sched.advanceBy(1000)
        assertEquals(
            listOf(
                Mouse(0, 7, 1, 0, 0),
                Keyboard(0, A), Keyboard(0, 0), Keyboard(0, B), Keyboard(0, 0),
                Mouse(1, 0, 0, 0, 0), Mouse(1, 5, 2, 0, 0),
                Mouse(0, 0, 0, 0, 0), Mouse(0, 3, 0, 0, 0),
            ),
            link.sent,
        )
    }

    @Test
    fun aButtonPressedBeforeTypingAndReleasedDuringItGoesUpAfterTheText() {
        out.button(LEFT, true)
        sched.advanceBy(0)
        out.submit(taps(A))
        out.move(4, 0)
        out.button(LEFT, false)
        out.move(2, 0)
        sched.advanceBy(1000)
        assertEquals(
            listOf(
                Mouse(1, 0, 0, 0, 0), Mouse(1, 4, 0, 0, 0),
                Keyboard(0, A), Keyboard(0, 0),
                Mouse(0, 0, 0, 0, 0), Mouse(0, 2, 0, 0, 0),
            ),
            link.sent,
        )
    }

    @Test
    fun aModifierSaysWhetherItWasTaken() {
        assertTrue(out.mod(Mods.SHIFT, true))
        assertFalse(out.mod(Mods.SHIFT, true))
        assertTrue(out.mod(Mods.SHIFT, false))
        out.submit(taps(A))
        assertFalse(out.mod(Mods.SHIFT, true))
    }

    @Test
    fun pressesAreTakenExceptWhileATextIsTyped() {
        assertTrue(out.takesPresses())
        out.submit(taps(A))
        assertFalse(out.takesPresses())
        sched.advanceBy(100)
        assertTrue(out.takesPresses())
    }

    @Test
    fun aModifierThatIsDownWithAKeyIsNotReportedTwice() {
        out.key(A, down = true, withMods = Mods.GUI)
        assertTrue(out.mod(Mods.GUI, true))
        out.key(A, down = false)
        assertTrue(out.mod(Mods.GUI, false))
        sched.advanceBy(100)
        assertEquals(listOf(Keyboard(Mods.GUI, A), Keyboard(Mods.GUI, 0), Keyboard(0, 0)), link.sent)
    }

    @Test
    fun batchSubmittedAfterClickRunsAfterIt() {
        out.submit(taps(A))
        out.button(LEFT, true)
        out.submit(taps(B))
        out.move(1, 0)
        sched.advanceBy(1000)
        assertEquals(
            listOf(
                Keyboard(0, A), Keyboard(0, 0),
                Mouse(1, 0, 0, 0, 0), Mouse(1, 1, 0, 0, 0),
                Keyboard(0, B), Keyboard(0, 0),
            ),
            link.sent,
        )
    }

    @Test
    fun releaseAllFreesButtonsAndKeysAndDropsTheRest() {
        var done: Boolean? = null
        out.button(LEFT, true)
        sched.advanceBy(0)
        out.submit(taps(A, B)) { done = it }
        sched.advanceBy(12)
        out.releaseAll()
        sched.advanceBy(1000)
        assertEquals(false, done)
        assertEquals(Mouse(0, 0, 0, 0, 0), link.sent.last { it is Mouse })
        assertEquals(Keyboard(0, 0), link.sent.last { it is Keyboard })
        assertTrue(link.sent.none { it == Keyboard(0, B) })
    }

    @Test
    fun releaseAllAfterATypedKeySendsNoSecondRelease() {
        out.submit(taps(A))
        sched.advanceBy(0)
        out.releaseAll()
        assertEquals(listOf(Keyboard(0, A), Keyboard(0, 0)), link.sent)
    }

    @Test
    fun releaseAllSendsNothingWhenNothingIsDown() {
        out.button(LEFT, true)
        out.mod(Mods.SHIFT, true)
        out.releaseAll()
        sched.advanceBy(1000)
        assertTrue(link.attempted.isEmpty())
    }

    @Test
    fun heldKeyStaysDownUntilReleased() {
        out.mod(Mods.SHIFT, true)
        out.key(LEFT_ARROW, true)
        sched.advanceBy(2000)
        assertEquals(Keyboard(Mods.SHIFT, LEFT_ARROW), link.sent.last())
        out.key(LEFT_ARROW, false)
        sched.advanceBy(10)
        assertEquals(Keyboard(Mods.SHIFT, 0), link.sent.last())
    }

    @Test
    fun quickHeldTapIsNotLost() {
        out.key(A, true)
        out.key(A, false)
        sched.advanceBy(1000)
        assertEquals(listOf(Keyboard(0, A), Keyboard(0, 0)), link.sent)
    }

    @Test
    fun heldShiftGoesDownBeforeTheClick() {
        out.mod(Mods.SHIFT, true)
        out.button(LEFT, true)
        sched.advanceBy(0)
        assertEquals(listOf(Keyboard(Mods.SHIFT, 0), Mouse(1, 0, 0, 0, 0)), link.sent)
    }

    @Test
    fun repeatedAndSeventhPressesDoNothing() {
        listOf(A, B, C, D, E, F, F, G).forEach { out.key(it, true) }
        sched.advanceBy(1000)
        assertEquals(6, link.sent.size)
        assertEquals(Keyboard(0, listOf(A, B, C, D, E, F)), link.sent.last())
    }

    @Test
    fun batchNeverInheritsHeldShift() {
        out.mod(Mods.SHIFT, true)
        sched.advanceBy(10)
        link.sent.clear()
        out.submit(taps(A))
        sched.advanceBy(1000)
        assertEquals(listOf(Keyboard(0, 0), Keyboard(0, A), Keyboard(0, 0)), link.sent)
    }

    @Test
    fun pressDuringBatchIsIgnored() {
        out.submit(taps(A))
        out.submit(taps(B))
        out.mod(Mods.SHIFT, true)
        sched.advanceBy(12)
        out.key(C, true)
        sched.advanceBy(1000)
        assertEquals(listOf(Keyboard(0, A), Keyboard(0, 0), Keyboard(0, B), Keyboard(0, 0)), link.sent)
    }

    @Test
    fun failedSendAbortsBatch() {
        var done: Boolean? = null
        link.up = false
        out.submit(taps(A)) { done = it }
        sched.advanceBy(1000)
        assertEquals(false, done)
    }

    @Test
    fun failedPressLeavesNothingToRelease() {
        link.up = false
        out.submit(taps(A, B))
        sched.advanceBy(1000)
        assertEquals(listOf(Keyboard(0, A)), link.attempted)
    }

    @Test
    fun keyLeftDownByFailedSendsIsReleasedLater() {
        link.fail { it == Keyboard(0, 0) }
        out.submit(taps(A))
        sched.advanceBy(0)
        link.sent.clear()
        out.releaseAll()
        assertEquals(listOf(Keyboard(0, 0)), link.sent)
    }

    @Test
    fun nothingSurvivesALostLink() {
        out.submit(taps(A, B))
        sched.advanceBy(0)
        out.linkLost()
        link.sent.clear()
        sched.advanceBy(1000)
        assertTrue(link.sent.isEmpty())
    }

    @Test
    fun usableAfterALostLink() {
        var lost: Boolean? = null
        out.button(LEFT, true)
        out.mod(Mods.SHIFT, true)
        sched.advanceBy(0)
        out.submit(taps(A)) { lost = it }
        out.linkLost()
        link.sent.clear()
        assertEquals(false, lost)
        out.releaseAll()
        out.move(1, 0)
        out.key(B, true)
        sched.advanceBy(1000)
        assertEquals(listOf(Mouse(0, 1, 0, 0, 0), Keyboard(0, B)), link.sent)
    }

    private val none = Keyboard(0, 0)
    private val noButtons = Mouse(0, 0, 0, 0, 0)

    @Test
    fun failedHeldReleaseIsSentAgain() {
        out.key(LEFT_ARROW, true)
        sched.advanceBy(100)
        link.fail { it == none }
        out.key(LEFT_ARROW, false)
        sched.advanceBy(11)
        assertEquals(listOf(Keyboard(0, LEFT_ARROW)), link.sent)
        sched.advanceBy(1000)
        assertEquals(listOf(Keyboard(0, LEFT_ARROW), none), link.sent)
        assertEquals(3, link.attempted.size)
    }

    @Test
    fun retrySendsWhatIsStillWanted() {
        out.mod(Mods.SHIFT, true)
        out.key(LEFT_ARROW, true)
        sched.advanceBy(100)
        link.fail { it == Keyboard(Mods.SHIFT, 0) }
        out.key(LEFT_ARROW, false)
        sched.advanceBy(1000)
        assertEquals(Keyboard(Mods.SHIFT, 0), link.sent.last())
    }

    @Test
    fun releaseIsRetriedTenTimesWithoutBlocking() {
        out.key(A, true)
        sched.advanceBy(100)
        link.fail(Int.MAX_VALUE) { it == none }
        out.key(A, false)
        sched.advanceBy(0)
        out.move(1, 0)
        sched.advanceBy(0)
        assertEquals(Mouse(0, 1, 0, 0, 0), link.sent.last())
        sched.advanceBy(119)
        assertEquals(10, link.attempted.count { it == none }) // the first one and nine retries
        sched.advanceBy(1000)
        assertEquals(11, link.attempted.count { it == none })
    }

    @Test
    fun failedButtonReleaseIsSentAgain() {
        out.button(LEFT, true)
        sched.advanceBy(0)
        link.fail { it == noButtons }
        out.button(LEFT, false)
        sched.advanceBy(1000)
        assertEquals(listOf(Mouse(1, 0, 0, 0, 0), noButtons), link.sent)
    }

    @Test
    fun failedReleaseInReleaseAllIsSentAgain() {
        out.button(LEFT, true)
        out.key(A, true)
        sched.advanceBy(100)
        link.fail(2) { it == none || it == noButtons }
        link.attempted.clear()
        out.releaseAll()
        assertEquals(listOf(noButtons, none), link.attempted)
        sched.advanceBy(1000)
        assertEquals(noButtons, link.sent.last { it is Mouse })
        assertEquals(none, link.sent.last { it is Keyboard })
        assertEquals(4, link.attempted.size)
    }

    @Test
    fun keyPressedAgainIsNotReleasedByTheRetry() {
        out.key(A, true)
        sched.advanceBy(100)
        link.fail { it == none }
        out.key(A, false)
        sched.advanceBy(0)
        out.key(A, true)
        sched.advanceBy(1000)
        assertEquals(listOf(Keyboard(0, A), none, Keyboard(0, A)), link.attempted)
    }

    @Test
    fun abortedBatchReportsAtOnceAndReleasesLater() {
        var done: Boolean? = null
        link.fail { it == none }
        out.submit(taps(A, B)) { done = it }
        sched.advanceBy(0)
        assertEquals(false, done)
        assertEquals(listOf(Keyboard(0, A)), link.sent)
        sched.advanceBy(1000)
        assertEquals(listOf(Keyboard(0, A), none), link.sent)
    }

    @Test
    fun nextBatchWaitsForTheRelease() {
        var done: Boolean? = null
        link.fail(3) { it == none }
        out.submit(taps(A))
        out.submit(taps(B)) { done = it }
        sched.advanceBy(1000)
        assertEquals(listOf(Keyboard(0, A), none, Keyboard(0, B), none), link.sent)
        assertEquals(true, done)
    }

    @Test
    fun batchWaitsWhenItsInitialReleaseFails() {
        var done: Boolean? = null
        out.mod(Mods.SHIFT, true)
        sched.advanceBy(100)
        link.fail { it == none }
        out.submit(taps(A)) { done = it }
        sched.advanceBy(1000)
        assertEquals(listOf(Keyboard(Mods.SHIFT, 0), none, Keyboard(0, A), none), link.sent)
        assertEquals(true, done)
    }

    @Test
    fun batchIsNotTypedOverAStuckModifier() {
        var done: Boolean? = null
        out.mod(Mods.SHIFT, true)
        sched.advanceBy(100)
        link.fail(Int.MAX_VALUE) { it == none }
        out.submit(taps(A)) { done = it }
        sched.advanceBy(1000)
        assertEquals(false, done)
        assertTrue(link.attempted.none { it == Keyboard(0, A) })
        assertEquals(11, link.attempted.count { it == none })
    }

    @Test
    fun lostLinkStopsTheRetries() {
        out.key(A, true)
        out.button(LEFT, true)
        sched.advanceBy(100)
        link.up = false
        out.releaseAll()
        out.linkLost()
        link.attempted.clear()
        sched.advanceBy(1000)
        assertTrue(link.attempted.isEmpty())
    }

    @Test
    fun cursorMovesDuringAPause() {
        out.submit(listOf(KeyStep.Pause(1000)) + taps(A))
        sched.advanceBy(0)
        out.move(1, 0)
        sched.advanceBy(0)
        assertEquals(listOf(Mouse(0, 1, 0, 0, 0)), link.sent)
        sched.advanceBy(999)
        assertEquals(1, link.sent.size)
        sched.advanceBy(1)
        assertEquals(listOf(Keyboard(0, A), none), link.sent.drop(1))
    }

    @Test
    fun callbackMayDeclareTheLinkLost() {
        val results = mutableListOf<String>()
        out.submit(taps(A)) {
            results.add("first $it")
            out.linkLost()
        }
        out.submit(taps(B)) { results.add("second $it") }
        sched.advanceBy(1000)
        assertEquals(listOf("first true", "second false"), results)
        assertEquals(listOf(Keyboard(0, A), none), link.sent)
    }

    @Test
    fun droppedCallbackMayReleaseAll() {
        val results = mutableListOf<String>()
        out.submit(taps(A)) {
            results.add("first $it")
            out.releaseAll()
        }
        out.submit(taps(B)) { results.add("second $it") }
        out.releaseAll()
        sched.advanceBy(1000)
        assertEquals(listOf("first false", "second false"), results)
        assertTrue(link.attempted.isEmpty())
    }

    @Test
    fun letGoLeavesARunningBatchToItsEnd() {
        val done = mutableListOf<Boolean>()
        out.submit(taps(A, B)) { done.add(it) }
        sched.advanceBy(0)
        out.button(LEFT, true)
        out.move(1, 0)
        out.letGo()
        sched.advanceBy(1000)
        assertEquals(listOf(true), done)
        // Not one report more than the batch itself: no idle keyboard in the middle of it.
        assertEquals(listOf(Keyboard(0, A), Keyboard(0, 0), Keyboard(0, B), Keyboard(0, 0)), link.sent)
    }

    @Test
    fun letGoKeepsTheWaitingBatchesInOrderAndDropsWhatIsBetween() {
        val done = mutableListOf<String>()
        out.button(LEFT, true)
        out.submit(taps(A)) { done.add("first $it") }
        out.button(LEFT, false)
        out.mod(Mods.SHIFT, true)
        out.submit(taps(B)) { done.add("second $it") }
        out.letGo()
        sched.advanceBy(1000)
        assertEquals(listOf("first true", "second true"), done)
        assertEquals(listOf(Keyboard(0, A), Keyboard(0, 0), Keyboard(0, B), Keyboard(0, 0)), link.sent)
    }

    @Test
    fun letGoDoesNotCancelTheRetryABatchIsWaitingFor() {
        var done: Boolean? = null
        out.key(C, true)
        sched.advanceBy(100)
        link.fail { it == none }
        out.key(C, false)
        sched.advanceBy(0)
        out.submit(taps(A)) { done = it }
        sched.advanceBy(0)
        out.letGo()
        sched.advanceBy(1000)
        assertEquals(true, done)
        assertEquals(listOf(Keyboard(0, C), none, Keyboard(0, A), none), link.sent)
    }

    @Test
    fun letGoWithNoBatchReleasesAtOnce() {
        out.button(LEFT, true)
        out.mod(Mods.SHIFT, true)
        sched.advanceBy(100)
        out.move(1, 0)
        out.button(LEFT, false)
        out.button(LEFT, true)
        link.sent.clear()
        out.letGo()
        assertEquals(listOf(noButtons, none), link.sent)
        sched.advanceBy(1000)
        assertEquals(listOf(noButtons, none), link.sent)
    }

    @Test
    fun refusedReportsOfLettingGoAreSentAgain() {
        out.button(LEFT, true)
        out.mod(Mods.SHIFT, true)
        sched.advanceBy(100)
        link.sent.clear()
        link.up = false
        out.letGo()
        link.up = true
        sched.advanceBy(1000)
        assertEquals(setOf<HidReport>(noButtons, none), link.sent.toSet())
        assertEquals(2, link.sent.size)
    }

    @Test
    fun aKeysOwnModifiersGoUpWithItAndLeaveTheHeldOnes() {
        out.mod(Mods.CTRL, true)
        out.key(A, true, Mods.SHIFT)
        out.key(A, false)
        sched.advanceBy(100)
        assertEquals(
            listOf(Keyboard(Mods.CTRL, 0), Keyboard(Mods.CTRL or Mods.SHIFT, A), Keyboard(Mods.CTRL, 0)),
            link.sent,
        )
    }

    @Test
    fun aPressSaysWhetherItWasTaken() {
        assertTrue(out.key(A, true))
        assertFalse(out.key(A, true))
        assertTrue(out.key(A, false))
        out.submit(listOf(KeyStep.Tap(KeyStroke(B))))
        assertFalse(out.key(C, true))
    }

    /** The second movement is still waiting for its interval when the key comes. */
    @Test
    fun aKeyGoesAfterTheMovementBeforeIt() {
        out.move(1, 0)
        sched.advanceBy(0)
        out.move(2, 0)
        out.key(A, true, 0)
        sched.advanceBy(12)
        assertEquals(listOf(Mouse(0, 1, 0, 0, 0), Mouse(0, 2, 0, 0, 0), Keyboard(0, A)), link.sent)
    }

    @Test
    fun aBatchGoesAfterTheMovementBeforeIt() {
        out.move(1, 0)
        sched.advanceBy(0)
        out.move(2, 0)
        out.submit(taps(A))
        sched.advanceBy(24)
        assertEquals(listOf(Mouse(0, 1, 0, 0, 0), Mouse(0, 2, 0, 0, 0), Keyboard(0, A), none), link.sent)
    }

    @Test
    fun aBatchTellsHowManyStepsWereSent() {
        val sent = mutableListOf<Int>()
        out.submit(taps(A) + KeyStep.Pause(100) + taps(B), onSent = { sent.add(it) })
        sched.advanceBy(50)
        kotlin.test.assertEquals(listOf(1, 2), sent.toList())
        out.releaseAll()
        sched.advanceBy(500)
        kotlin.test.assertEquals(listOf(1, 2), sent.toList())
    }

    @Test
    fun aKeyWhoseReleaseIsRefusedStillCountsAsSent() {
        val sent = mutableListOf<Int>()
        link.fail { it == none }
        out.submit(taps(A, B), onSent = { sent.add(it) })
        sched.advanceBy(1000)
        kotlin.test.assertEquals(listOf(1), sent.toList())
    }

    /** The key before the batch makes it wait; the movement meanwhile is added up. */
    @Test
    fun movementWhileABatchWaitsKeepsItsInterval() {
        out.submit(taps(A, A))
        sched.advanceBy(0)
        out.submit(taps(B))
        out.move(1, 0)
        sched.advanceBy(0)
        repeat(4) {
            out.move(1, 0)
            sched.advanceBy(1)
        }
        assertTrue(link.sent.none { it is Mouse })
        sched.advanceBy(20)
        assertEquals(listOf(Mouse(0, 5, 0, 0, 0)), link.sent.filterIsInstance<Mouse>())
    }
}
