package io.github.dizag.trackpad.core.gesture

import io.github.dizag.trackpad.core.FakeScheduler
import io.github.dizag.trackpad.core.gesture.Intent.Click
import io.github.dizag.trackpad.core.gesture.Intent.HoldArmed
import io.github.dizag.trackpad.core.gesture.Intent.Move
import io.github.dizag.trackpad.core.gesture.Intent.Press
import io.github.dizag.trackpad.core.gesture.Intent.Release
import io.github.dizag.trackpad.core.gesture.Intent.Swipe
import io.github.dizag.trackpad.core.gesture.Intent.Zoom
import io.github.dizag.trackpad.core.hid.MouseButton.LEFT
import io.github.dizag.trackpad.core.hid.MouseButton.MIDDLE
import io.github.dizag.trackpad.core.hid.MouseButton.RIGHT
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GestureRecognizerTest {
    private val intents = mutableListOf<Intent>()
    private val sched = FakeScheduler()
    private var config = GestureConfig()
    private val recognizer = GestureRecognizer({ config }, sched, { false }, intents::add)

    /** Feeds the frames at their times, so that whatever falls due between them happens first. */
    private fun play(record: String) = frames(record).forEach {
        sched.advanceBy(it.timeMs - sched.nowMs())
        recognizer.onFrame(it)
    }

    private fun pass(ms: Long) = sched.advanceBy(ms)

    /** What was meant, with a run of moves told once. */
    private fun told(): List<String> = intents
        .map { if (it is Move) "Move" else it.toString() }
        .fold(emptyList()) { list, next -> if (next == "Move" && list.lastOrNull() == next) list else list + next }

    private fun expect(vararg meant: Any) = assertEquals(meant.map { it.toString() }, told())

    private fun movedX() = intents.filterIsInstance<Move>().sumOf { it.dx.toDouble() }.toFloat()

    @Test
    fun tapClicksOnLift() {
        play("0:1@10,10 50:1@11,10 60:")
        assertEquals(listOf<Intent>(Click(LEFT)), intents)
    }

    @Test
    fun twoQuickTapsAreTwoClicksWithoutMotion() {
        play("0:1@10,10 50: 120:1@12,10 170:")
        assertEquals(listOf<Intent>(Click(LEFT), Click(LEFT)), intents)
    }

    @Test
    fun crossingSlopLosesNoDistance() {
        play("0:1@0,0 8:1@2,0 16:1@5,0 24:1@9,0 32:")
        assertEquals(9f, movedX())
        assertTrue(intents.none { it is Click })
    }

    @Test
    fun movesCarryTheTimeTheyTook() {
        play("0:1@0,0 8:1@2,0 16:1@5,0 24:1@9,0 32:")
        assertEquals(listOf<Intent>(Move(5f, 0f, 13), Move(4f, 0f, 8)), intents)
    }

    @Test
    fun aMoveThatReturnsIsNotATap() {
        play("0:1@10,10 8:1@20,10 16:1@10,10 24:")
        assertTrue(intents.none { it is Click })
        assertEquals(0f, movedX())
    }

    @Test
    fun aLongTouchIsNotATap() {
        play("0:1@10,10 201:")
        assertTrue(intents.isEmpty())
    }

    @Test
    fun aTapMayTakeExactlyTheLimit() {
        play("0:1@10,10 200:")
        assertEquals(listOf<Intent>(Click(LEFT)), intents)
    }

    @Test
    fun fourFingersDoNothing() {
        play("0:1@0,0 5:1@0,0;2@50,0;3@100,0;4@150,0 90:1@0,0 100:")
        assertTrue(intents.isEmpty())
    }

    @Test
    fun fingersThatLandTogetherDoNothing() {
        play("0:1@0,0;2@50,0 8:1@20,0;2@70,0 16:")
        assertTrue(intents.isEmpty())
    }

    @Test
    fun theLastFingerLeftDoesNotMoveTheCursor() {
        play("0:1@0,0 20:1@0,0;2@50,0 30:2@50,0 40:2@90,0 50:")
        assertTrue(intents.isEmpty())
    }

    @Test
    fun aSecondFingerOnARestingOneStopsBothMoveAndClickEvenAfterTheGrace() {
        play("0:1@0,0 120:1@0,0;2@50,0 130:1@30,0;2@50,0 140:1@30,0 150:")
        assertTrue(intents.isEmpty())
    }

    @Test
    fun aSecondFingerWithinTheGraceStopsAMoveAlreadyStarted() {
        play("0:1@0,0 8:1@10,0 80:1@10,0;2@50,0 88:1@30,0;2@50,0 96:1@40,0 104:")
        assertEquals(10f, movedX())
    }

    @Test
    fun aFingerAfterTheGraceDoesNotChangeAStartedMove() {
        play("0:1@0,0 8:1@10,0 81:1@10,0;2@50,0 88:1@30,0;2@90,0 96:1@40,0 104:")
        assertEquals(40f, movedX())
    }

    @Test
    fun theOtherFingerDoesNotTakeOverAMove() {
        play("0:1@0,0 8:1@10,0 100:1@10,0;2@50,0 108:2@50,0 116:2@90,0 124:")
        assertEquals(10f, movedX())
        assertTrue(intents.none { it is Click })
    }

    @Test
    fun cancelMeansNoClick() {
        play("0:1@10,10 50:1@10,10")
        recognizer.cancel()
        play("60:")
        assertTrue(intents.isEmpty())
    }

    @Test
    fun aCancelledTouchStaysSilentUntilAllFingersAreUp() {
        play("0:1@10,10")
        recognizer.cancel()
        play("8:1@40,10 16:")
        assertTrue(intents.isEmpty())
        play("20:1@10,10 30:")
        assertEquals(listOf<Intent>(Click(LEFT)), intents)
    }

    @Test
    fun cancelBetweenTouchesChangesNothing() {
        recognizer.cancel()
        play("0:1@10,10 30:")
        assertEquals(listOf<Intent>(Click(LEFT)), intents)
    }

    private fun firstMove() = intents.filterIsInstance<Move>().first()

    private fun speed(move: Move) = move.dx / move.dtMs

    @Test
    fun aFlickAfterARestIsTimedFromTheLastSampleInsideTheSlop() {
        play("0:1@0,0 992:1@1,0 1000:1@13,0")
        assertEquals(Move(13f, 0f, 9), firstMove()) // 12 dp in the last 8 ms, the whole 13 dp kept
    }

    @Test
    fun aRestWithoutSamplesDoesNotSlowTheFlick() {
        play("0:1@0,0 1000:1@12,0")
        assertEquals(Move(12f, 0f, 16), firstMove())
    }

    @Test
    fun aSlowStartDoesNotJump() {
        play("0:1@0,0 100:1@1,0 200:1@2,0 300:1@2.9,0 308:1@3.1,0")
        assertEquals(3.1f, firstMove().dx)
        assertTrue(speed(firstMove()) <= 0.1f, "${firstMove()}")
    }

    @Test
    fun aFlickAfterAPauseInTheMiddleOfAMoveIsNotSlowed() {
        play("0:1@0,0 8:1@8,0 1000:1@20,0")
        assertEquals(Move(12f, 0f, 16), intents.filterIsInstance<Move>().last())
    }

    @Test
    fun twoFingerTapIsRightClick() {
        play("0:1@0,0 10:1@0,0;2@50,0 90:1@0,0 100:")
        expect(Click(RIGHT))
    }

    @Test
    fun threeFingerTapIsMiddleClick() {
        play("0:1@0,0 8:1@0,0;2@50,0 16:1@0,0;2@50,0;3@100,0 90:1@0,0;3@100,0 95:1@0,0 100:")
        expect(Click(MIDDLE))
    }

    @Test
    fun aTapOfSeveralFingersMayNotTakeLongerThanItsLimit() {
        play("0:1@0,0 10:1@0,0;2@50,0 251:")
        expect()
    }

    @Test
    fun holdAndReleaseIsRightClick() {
        play("0:1@10,10")
        pass(299)
        expect()
        play("350:")
        expect(HoldArmed, Click(RIGHT))
    }

    @Test
    fun holdAndMoveDrags() {
        play("0:1@10,10 350:1@20,10 358:1@30,10 360:")
        pass(399)
        expect(HoldArmed, Press(LEFT), "Move")
        pass(101)
        expect(HoldArmed, Press(LEFT), "Move", Release(LEFT))
        assertEquals(20f, movedX())
    }

    @Test
    fun briefLiftKeepsDragging() {
        play("0:1@10,10 350:1@30,10 360:")
        // As on the phone: an empty frame comes before the first finger of a touch.
        play("560: 560:1@200,10 570:1@220,10 580:")
        pass(500)
        expect(HoldArmed, Press(LEFT), "Move", Release(LEFT))
        assertEquals(40f, movedX())
    }

    @Test
    fun aTapAfterADragLiftsDoesNotClick() {
        play("0:1@10,10 350:1@30,10 360: 500:1@200,10 540:")
        pass(500)
        expect(HoldArmed, Press(LEFT), "Move", Release(LEFT))
    }

    @Test
    fun otherFingersDoNotChangeADrag() {
        play("0:1@10,10 350:1@30,10 360:1@30,10;2@90,0 370:1@40,10;2@200,0 380:2@200,0 390:2@250,0 400:")
        pass(500)
        expect(HoldArmed, Press(LEFT), "Move", Release(LEFT))
        assertEquals(30f, movedX())
    }

    @Test
    fun pauseAfterMovingDoesNotArm() {
        play("0:1@10,10 8:1@30,10 508:1@30,10 516:1@40,10 520:")
        pass(500)
        expect("Move")
    }

    @Test
    fun holdDragOffStillRightClicks() {
        config = GestureConfig(holdDrag = false)
        play("0:1@10,10 350:1@30,10 360:1@40,10 370:")
        pass(500)
        expect(HoldArmed, "Move")
        intents.clear()
        play("1000:1@10,10 1350:")
        expect(HoldArmed, Click(RIGHT))
    }

    @Test
    fun fastDragDelaysOnlyWhenOn() {
        config = GestureConfig(fastDrag = true)
        play("0:1@10,10 50: 150:1@10,10 160:1@30,10 170:1@40,10 180:")
        pass(500)
        expect(Press(LEFT), "Move", Release(LEFT))
    }

    @Test
    fun fastDragSingleTapStillClicks() {
        config = GestureConfig(fastDrag = true)
        play("0:1@10,10 50:")
        pass(199)
        expect()
        pass(1)
        expect(Click(LEFT))
    }

    @Test
    fun withFastDragTwoTapsAreTwoClicks() {
        config = GestureConfig(fastDrag = true)
        play("0:1@10,10 50: 150:1@10,10 200:")
        expect(Click(LEFT), Click(LEFT))
        pass(500)
        expect(Click(LEFT), Click(LEFT))
    }

    @Test
    fun withFastDragATapThenAHoldClicksBeforeItArms() {
        config = GestureConfig(fastDrag = true)
        play("0:1@10,10 50: 150:1@10,10 500:")
        expect(Click(LEFT), HoldArmed, Click(RIGHT))
    }

    @Test
    fun withFastDragATapThenTwoFingersKeepsTheClick() {
        config = GestureConfig(fastDrag = true)
        play("0:1@10,10 50: 150:1@10,10 160:1@10,10;2@60,10 200:")
        expect(Click(LEFT), Click(RIGHT))
    }

    @Test
    fun cancelDropsAClickStillWaiting() {
        config = GestureConfig(fastDrag = true)
        play("0:1@10,10 50:")
        recognizer.cancel()
        pass(500)
        expect()
    }

    @Test
    fun cancelStopsTheHold() {
        play("0:1@10,10")
        recognizer.cancel()
        pass(500)
        play("600:")
        expect()
    }

    @Test
    fun threeFingersSwipeOnce() {
        play("0:1@200,0;2@250,0;3@300,0 8:1@160,0;2@210,0;3@260,0 16:1@80,0;2@130,0;3@180,0 24:1@80,0;2@130,0 32:")
        expect(Swipe(Direction.LEFT))
    }

    @Test
    fun aSwipeGoesWhereTheFingersGoMost() {
        play("0:1@0,100;2@50,100;3@100,100 8:1@10,50;2@60,50;3@110,50 16:")
        expect(Swipe(Direction.UP))
    }

    @Test
    fun pinchZoomsInSteps() {
        play("0:1@100,0;2@150,0 8:1@90,0;2@160,0 16:1@75,0;2@175,0 24:1@55,0;2@195,0 32:")
        expect(Zoom(1), Zoom(1))
    }

    @Test
    fun pinchingTheFingersTogetherZoomsOut() {
        play("0:1@0,0;2@150,0 8:1@45,0;2@150,0 16:")
        expect(Zoom(-1))
    }

    @Test
    fun twoFingersMovingTogetherDoNothing() {
        play("0:1@0,0;2@50,0 8:1@0,60;2@50,60 16:")
        expect()
    }

    @Test
    fun lockedGestureStays() {
        play("0:1@0,0 8:1@20,0 100:1@20,0;2@50,0 110:1@20,0;2@200,0 120:")
        expect("Move")
    }

    @Test
    fun cancelDuringDragReleases() {
        play("0:1@10,10 350:1@30,10")
        recognizer.cancel()
        expect(HoldArmed, Press(LEFT), "Move", Release(LEFT))
        play("360:1@60,10 370:")
        pass(500)
        expect(HoldArmed, Press(LEFT), "Move", Release(LEFT))
    }

    @Test
    fun cancelBetweenTheTouchesOfADragReleases() {
        play("0:1@10,10 350:1@30,10 360:")
        recognizer.cancel()
        expect(HoldArmed, Press(LEFT), "Move", Release(LEFT))
        pass(500)
        play("900:1@10,10 930:")
        expect(HoldArmed, Press(LEFT), "Move", Release(LEFT), Click(LEFT))
    }

    // Android gives a new finger the lowest free id: usually that of the one just lifted.

    @Test
    fun aFingerPutBackContinuesADragWithoutAJump() {
        play("0:1@10,10 350:1@30,10 360:1@30,10;2@90,0 370:2@90,0")
        pass(200)
        play("580:1@300,200;2@90,0 590:1@310,200;2@90,0 600:2@90,0")
        expect(HoldArmed, Press(LEFT), "Move")
        assertEquals(30f, movedX())
        pass(400)
        expect(HoldArmed, Press(LEFT), "Move", Release(LEFT))
    }

    @Test
    fun aLiftedDraggingFingerReleasesAfterTheGraceWhileAnotherRests() {
        play("0:1@10,10 350:1@30,10 360:1@30,10;2@90,0 370:2@90,0")
        pass(399)
        expect(HoldArmed, Press(LEFT), "Move")
        pass(1)
        expect(HoldArmed, Press(LEFT), "Move", Release(LEFT))
        // The resting finger and whatever joins it do nothing until all are up.
        play("800:2@150,0 810:1@10,10;2@150,0 820:1@60,10;2@200,0 830:")
        pass(500)
        expect(HoldArmed, Press(LEFT), "Move", Release(LEFT))
        assertEquals(20f, movedX())
    }

    @Test
    fun liftingTheRestingFingerDoesNotRestartTheGrace() {
        play("0:1@10,10 350:1@30,10 360:1@30,10;2@90,0 370:2@90,0 600:")
        pass(170)
        expect(HoldArmed, Press(LEFT), "Move", Release(LEFT))
    }

    @Test
    fun anArmedHoldEndsWhenItsFingerLiftsWhateverElseIsOnThePad() {
        play("0:1@10,10 350:1@10,10;2@90,0 360:2@90,0")
        expect(HoldArmed, Click(RIGHT))
        play("370:1@300,200;2@90,0 380:1@320,200;2@90,0 390:")
        pass(500)
        expect(HoldArmed, Click(RIGHT))
    }
}
