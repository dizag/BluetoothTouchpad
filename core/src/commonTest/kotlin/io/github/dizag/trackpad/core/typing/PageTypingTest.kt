package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.output.FakeKeyOut
import io.github.dizag.trackpad.core.output.KeyStep
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.HostOs
import io.github.dizag.trackpad.core.profile.Language
import io.github.dizag.trackpad.core.profile.Language.BULGARIAN
import io.github.dizag.trackpad.core.profile.Language.OTHER
import io.github.dizag.trackpad.core.profile.LanguageSwitch
import io.github.dizag.trackpad.core.typing.PageTypingState.NoComputer
import io.github.dizag.trackpad.core.typing.PageTypingState.Ready
import io.github.dizag.trackpad.core.typing.PageTypingState.Stopping
import io.github.dizag.trackpad.core.typing.PageTypingState.Typing
import kotlin.test.Test
import kotlin.test.assertEquals

class PageTypingTest {
    private val profile = ComputerProfile(HostId("01"), "PC", HostOs.MAC, switch = LanguageSwitch.Manual)
    private val newLine = KeyStroke(Keys.ENTER, Mods.SHIFT)
    private val out = FakeKeyOut().apply { atOnce = false }
    private val typist = Typist(out, { profile }, { _, _ -> }, { false }, { newLine })

    private var connected = true
    private var typedTexts = 0
    private val states = mutableListOf<PageTypingState>()

    private fun pageTyping(typing: TextTyping = typist) =
        PageTyping(typing, KeysOfProfile { profile }, { connected }, { typedTexts++ }, { states += it })

    private val page = pageTyping()

    /** Of three pieces: "200 г " is typed in Bulgarian, "Nutella " in the other language, "и мед" in Bulgarian. */
    private val recipe = "200 г Nutella и мед"

    private fun keys(text: String, language: Language): List<KeyStep> =
        profile.encoderFor(language).encode(text, capsLock = false).strokes.map { KeyStep.Tap(it) }

    private fun link(isConnected: Boolean) {
        connected = isConnected
        page.onState(if (isConnected) LinkState.Connected(profile.id, profile.name) else LinkState.Waiting)
    }

    private fun finishAll() {
        while (out.waiting > 0) out.finish()
    }

    @Test
    fun theFirstStateSaysWhetherAComputerIsConnected() {
        assertEquals(listOf<PageTypingState>(Ready()), states)
        connected = false
        states.clear()
        pageTyping()
        assertEquals(listOf<PageTypingState>(NoComputer), states)
    }

    @Test
    fun aPieceIsGivenOnlyWhenTheOneBeforeItIsTyped() {
        page.send(recipe)
        assertEquals(listOf(keys("200 г ", BULGARIAN)), out.batches.toList())
        out.finish()
        assertEquals(listOf(keys("Nutella ", OTHER)), out.batches.drop(1))
        out.finish()
        assertEquals(listOf(keys("и мед", BULGARIAN)), out.batches.drop(2))
        assertEquals(listOf(Ready(), Typing), states)
        assertEquals(0, typedTexts)
        out.finish()
        assertEquals(3, out.batches.size)
        assertEquals(listOf(Ready(), Typing, Ready()), states)
        assertEquals(1, typedTexts)
    }

    @Test
    fun theMarksOfThePageAreMadePlain() {
        page.send("½ ч.л. сол")
        assertEquals(listOf(keys("1/2 ч.л. сол", BULGARIAN)), out.batches.toList())
    }

    @Test
    fun sendWhileTypingDoesNothing() {
        page.send(recipe)
        page.send(recipe)
        finishAll()
        assertEquals(3, out.batches.size)
        assertEquals(listOf(Ready(), Typing, Ready()), states)
        assertEquals(1, typedTexts)
    }

    @Test
    fun withNoComputerNothingIsTyped() {
        connected = false
        page.send(recipe)
        assertEquals(0, out.batches.size)
        assertEquals(listOf<PageTypingState>(Ready()), states)
    }

    @Test
    fun anEmptyTextTypesNothing() {
        page.send("")
        assertEquals(0, out.batches.size)
        assertEquals(listOf<PageTypingState>(Ready()), states)
        assertEquals(0, typedTexts)
    }

    @Test
    fun aStopLetsTheCurrentPieceEndAndGivesNoOther() {
        page.send(recipe)
        page.stop()
        assertEquals(listOf(Ready(), Typing, Stopping), states)
        out.finish()
        assertEquals(1, out.batches.size)
        assertEquals(listOf(Ready(), Typing, Stopping, Ready()), states)
        assertEquals(1, typedTexts)
    }

    @Test
    fun aStopWithNothingTypedDoesNothing() {
        page.stop()
        assertEquals(listOf<PageTypingState>(Ready()), states)
        assertEquals(0, typedTexts)
        page.send("мед")
        assertEquals(1, out.batches.size)
    }

    @Test
    fun aSendBeforeTheStoppedPieceEndsIsIgnored() {
        page.send(recipe)
        page.stop()
        page.send("сол")
        assertEquals(Stopping, states.last())
        finishAll()
        assertEquals(1, out.batches.size)
        page.send("сол")
        assertEquals(listOf(keys("сол", BULGARIAN)), out.batches.drop(1))
    }

    @Test
    fun aPieceThatDidNotArriveEndsTheSending() {
        page.send("мед ☕ Nutella и сол")
        out.finish()
        out.finish(completed = false)
        assertEquals(2, out.batches.size)
        assertEquals(listOf(Ready(), Typing, Ready("☕")), states)
        // The pieces before it are on the computer.
        assertEquals(1, typedTexts)
    }

    @Test
    fun aStoppedPieceThatDidNotArriveStillCountsAsTyped() {
        page.send(recipe)
        page.stop()
        out.finish(completed = false)
        assertEquals(listOf(Ready(), Typing, Stopping, Ready()), states)
        assertEquals(1, typedTexts)
    }

    @Test
    fun aSecondStopChangesNothing() {
        page.send(recipe)
        page.stop()
        page.stop()
        assertEquals(listOf(Ready(), Typing, Stopping), states)
        out.finish()
        page.stop()
        assertEquals(listOf(Ready(), Typing, Stopping, Ready()), states)
        assertEquals(1, typedTexts)
    }

    @Test
    fun aLinkLostWhileStoppingLeavesNoComputer() {
        page.send(recipe)
        page.stop()
        link(false)
        out.finish(completed = false)
        assertEquals(listOf(Ready(), Typing, Stopping, NoComputer), states)
        assertEquals(1, out.batches.size)
        assertEquals(0, typedTexts)
    }

    @Test
    fun aTextThatEndsWithTheLinkGoneIsALostOne() {
        page.send("мед")
        connected = false
        out.finish()
        assertEquals(listOf(Ready(), Typing, NoComputer), states)
        assertEquals(0, typedTexts)
    }

    @Test
    fun aPieceThatDidNotArriveWithTheLinkGoneLeavesNoComputer() {
        page.send(recipe)
        connected = false
        out.finish(completed = false)
        link(false)
        assertEquals(listOf(Ready(), Typing, NoComputer), states)
        assertEquals(0, typedTexts)
    }

    @Test
    fun aLostLinkEndsTheSendingAndANewOneTypesNothingByItself() {
        page.send(recipe)
        link(false)
        assertEquals(listOf(Ready(), Typing, NoComputer), states)
        out.finish(completed = false)
        link(true)
        assertEquals(1, out.batches.size)
        assertEquals(listOf(Ready(), Typing, NoComputer, Ready()), states)
        assertEquals(0, typedTexts)
        page.send("сол")
        assertEquals(listOf(keys("сол", BULGARIAN)), out.batches.drop(1))
    }

    @Test
    fun theAnswerOfALostTextChangesNothing() {
        page.send("☕ $recipe")
        link(false)
        link(true)
        page.send("сол")
        val before = states.toList()
        out.finish()
        assertEquals(before, states)
        assertEquals(0, typedTexts)
        assertEquals(listOf(keys("сол", BULGARIAN)), out.batches.drop(1))
        finishAll()
        assertEquals(2, out.batches.size)
        assertEquals(before + Ready(), states)
        assertEquals(1, typedTexts)
    }

    @Test
    fun aLostPieceAnsweredAfterTheLinkIsBackChangesNothing() {
        page.send("☕ $recipe")
        link(false)
        link(true)
        out.finish(completed = false)
        assertEquals(1, out.batches.size)
        assertEquals(listOf(Ready(), Typing, NoComputer, Ready()), states)
        assertEquals(0, typedTexts)
    }

    @Test
    fun newsOfTheSameLinkChangesNothing() {
        page.send("☕ $recipe")
        link(true)
        finishAll()
        link(true)
        assertEquals(3, out.batches.size)
        assertEquals(listOf(Ready(), Typing, Ready("☕")), states)
        link(false)
        link(false)
        assertEquals(listOf(Ready(), Typing, Ready("☕"), NoComputer), states)
    }

    @Test
    fun eachSkippedCharacterIsNamedOnceInOrder() {
        page.send("☕ мед ★☕ Nutella ★♥ и сол ☕")
        finishAll()
        assertEquals(Ready("☕★♥"), states.last())
        page.send("мед")
        finishAll()
        assertEquals(Ready(), states.last())
    }

    /** The two share their first half. */
    @Test
    fun aSkippedCharacterOfTwoHalvesStaysWhole() {
        page.send("🍯 мед 🍯🍰")
        finishAll()
        assertEquals(Ready("🍯🍰"), states.last())
    }

    @Test
    fun piecesTypedAtOnceSkipNoState() {
        out.atOnce = true
        page.send(recipe)
        assertEquals(3, out.batches.size)
        assertEquals(listOf(Ready(), Typing, Ready()), states)
        assertEquals(1, typedTexts)
    }

    @Test
    fun aLongTextAnsweredAtOnceDoesNotGrowTheStack() {
        var pieces = 0
        val atOnce = TextTyping { _, _, onDone ->
            pieces++
            onDone(TypeResult(completed = true, skipped = ""))
        }
        pageTyping(atOnce).send("гg".repeat(50_000))
        assertEquals(100_000, pieces)
        assertEquals(1, typedTexts)
    }
}
