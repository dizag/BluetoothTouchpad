package io.github.dizag.magnifier.ui

import io.github.dizag.magnifier.core.text.OutletState
import io.github.dizag.magnifier.core.text.OutletState.Closed
import io.github.dizag.magnifier.core.text.OutletState.Open
import io.github.dizag.magnifier.core.text.OutletState.Sending
import io.github.dizag.magnifier.core.text.OutletState.Stopping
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

    /** The outlet took the text and is done with it. */
    private fun sent(text: String, skipped: String) {
        sending.send(text)
        sending.changed(Sending)
        sending.changed(Open(skipped))
    }

    @Test
    fun whatWasSkippedIsToldOnThePageItWasIn() {
        sending.changed(Open())
        sent("Coffee ☕", skipped = "☕")
        assertEquals(Open("☕"), sending.state)
    }

    /** The screen hears only the last of two quick changes. */
    @Test
    fun whatWasSkippedInAShortTextIsToldToo() {
        sending.changed(Open())
        sending.send("☕")
        sending.changed(Open("☕"))
        assertEquals(Open("☕"), sending.state)
    }

    @Test
    fun aNewPageHearsNothingOfTheOneBefore() {
        sending.changed(Open("☕"))
        assertEquals(Open(), sending.state)
        sent("Coffee ☕", skipped = "☕")
        sending.newPage()
        assertEquals(Open(), sending.state)
    }

    @Test
    fun aPageWhoseTextWasRefusedHearsNothingOfTheOneBefore() {
        sending.changed(Open("☕"))
        sending.send(" ")
        sending.changed(Open("☕"))
        assertEquals(Open(), sending.state)
    }

    @Test
    fun aTextTakenAfterThePageWasLeftIsNotOfTheNewOne() {
        sending.changed(Open())
        sending.send("Coffee ☕")
        sending.newPage()
        sending.changed(Sending)
        sending.changed(Open("☕"))
        assertEquals(Open(), sending.state)
    }

    /** The text of the page before may still be on its way, and can be stopped. */
    @Test
    fun whetherTheOutletIsFreeIsToldToEveryPage() {
        for (state in listOf(Sending, Stopping, Closed)) {
            sending.changed(state)
            assertEquals(state, sending.state)
        }
    }

    /** By the time the phone tells again of the closing, another magnifier may be sending. */
    @Test
    fun closingStopsOnce() {
        sending.close()
        sending.close()
        assertEquals(listOf("stop"), asked)
    }
}
