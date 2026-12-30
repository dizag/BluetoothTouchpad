package io.github.dizag.trackpad

import io.github.dizag.magnifier.core.text.OutletState
import io.github.dizag.shared.ManualQueue
import io.github.dizag.trackpad.core.profile.Language
import io.github.dizag.trackpad.core.typing.PageTyping
import io.github.dizag.trackpad.core.typing.PageTypingState
import io.github.dizag.trackpad.core.typing.TextTyping
import io.github.dizag.trackpad.core.typing.TypeResult
import io.github.dizag.trackpad.ui.ScreenValue
import kotlin.test.Test
import kotlin.test.assertEquals

class PageOutletTest {
    private val queue = ManualQueue()
    private val shown = ScreenValue<OutletState>(Runnable::run, OutletState.Closed)
    private val given = mutableListOf<String>()
    private var endPiece: ((TypeResult) -> Unit)? = null
    private val keys = object : TextTyping {
        override fun type(text: String, language: Language, onDone: (TypeResult) -> Unit) {
            given += text
            endPiece = onDone
        }
    }
    private var made = 0
    private val typing by lazy {
        made++
        PageTyping(keys, { _, _ -> true }, connected = { true }, onTyped = {}, onState = { shown.set(it.forOutlet()) })
    }
    private val outlet = PageOutlet(queue, shown) { typing }

    private val heard = mutableListOf<OutletState>()

    @Test
    fun theTextIsTypedOnTheQueueAndTheScreenHearsHowItGoes() {
        outlet.state.observe { heard += it }
        outlet.send("200 г Nutella")
        assertEquals(0, made) // the typing belongs to the queue's thread
        queue.runAll()
        assertEquals(listOf("200 г "), given)
        assertEquals(listOf(OutletState.Closed, OutletState.Open(), OutletState.Sending), heard)
    }

    @Test
    fun stopIsAskedOnTheQueueToo() {
        outlet.send("200 г Nutella")
        queue.runAll()
        outlet.stop()
        queue.runAll()
        assertEquals(OutletState.Stopping, shown.value)
        endPiece?.invoke(TypeResult(completed = true, skipped = "☕"))
        assertEquals(listOf("200 г "), given)
        assertEquals(OutletState.Open("☕"), shown.value)
    }

    @Test
    fun everyStateOfTheTypingHasOneForTheScreen() {
        assertEquals(OutletState.Closed, PageTypingState.NoComputer.forOutlet())
        assertEquals(OutletState.Open("☕"), PageTypingState.Ready("☕").forOutlet())
        assertEquals(OutletState.Sending, PageTypingState.Typing.forOutlet())
        assertEquals(OutletState.Stopping, PageTypingState.Stopping.forOutlet())
    }
}
