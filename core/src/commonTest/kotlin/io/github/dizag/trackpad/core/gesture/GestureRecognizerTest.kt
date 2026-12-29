package io.github.dizag.trackpad.core.gesture

import io.github.dizag.trackpad.core.FakeScheduler
import io.github.dizag.trackpad.core.gesture.Intent.Click
import io.github.dizag.trackpad.core.gesture.Intent.Move
import io.github.dizag.trackpad.core.hid.MouseButton.LEFT
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GestureRecognizerTest {
    private val intents = mutableListOf<Intent>()
    private val recognizer = GestureRecognizer({ GestureConfig() }, FakeScheduler(), { false }, intents::add)

    private fun play(record: String) = frames(record).forEach(recognizer::onFrame)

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
}
