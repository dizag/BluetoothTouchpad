package io.github.dizag.magnifier.ui

import io.github.dizag.magnifier.core.text.OutletState
import io.github.dizag.magnifier.core.text.OutletState.Closed
import io.github.dizag.magnifier.core.text.OutletState.Open
import io.github.dizag.magnifier.core.text.OutletState.Sending
import io.github.dizag.magnifier.core.text.TextOutlet
import io.github.dizag.shared.Observed
import kotlin.test.Test
import kotlin.test.assertEquals

class PageSendingTest {
    private val asked = mutableListOf<String>()
    private val outlet = object : TextOutlet {
        override val state: Observed<OutletState> get() = error("The screen follows it")

        override fun send(text: String) {
            asked += "send $text"
        }

        override fun stop() {
            asked += "stop"
        }
    }
    private val sending = PageSending(outlet)

    @Test
    fun theWishesReachTheOutlet() {
        sending.send("Two eggs.")
        sending.stop()
        assertEquals(listOf("send Two eggs.", "stop"), asked)
    }

    @Test
    fun whatWasSkippedIsToldOnThePageItWasIn() {
        sending.send("Coffee ☕")
        assertEquals(Open("☕"), sending.forThisPage(Open("☕")))
    }

    @Test
    fun aNewPageHearsNothingOfTheOneBefore() {
        assertEquals(Open(), sending.forThisPage(Open("☕")))
        sending.send("Coffee ☕")
        sending.newPage()
        assertEquals(Open(), sending.forThisPage(Open("☕")))
    }

    /** The text of the page before may still be on its way, and can be stopped. */
    @Test
    fun whetherTheOutletIsFreeIsToldToEveryPage() {
        assertEquals(Sending, sending.forThisPage(Sending))
        assertEquals(Closed, sending.forThisPage(Closed))
    }
}
