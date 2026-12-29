package io.github.dizag.trackpad.core.hid

import kotlin.test.Test
import kotlin.test.assertEquals

class LinkListenersTest {
    private val heard = mutableListOf<String>()

    private fun listener(name: String) = object : LinkListener {
        override fun onState(s: LinkState) {
            heard.add("$name $s")
        }

        override fun onFineScroll(enabled: Boolean) {
            heard.add("$name fine $enabled")
        }

        override fun onCapsLock(on: Boolean) {
            heard.add("$name caps $on")
        }
    }

    @Test
    fun everyListenerHearsEverythingInOrder() {
        val all = LinkListeners { listOf(listener("a"), listener("b")) }
        all.onState(LinkState.Waiting)
        all.onFineScroll(true)
        all.onCapsLock(false)
        assertEquals(
            listOf("a Waiting", "b Waiting", "a fine true", "b fine true", "a caps false", "b caps false"),
            heard,
        )
    }

    @Test
    fun theListenersAreAskedForOnlyWhenSomethingIsSaid() {
        var asked = false
        LinkListeners {
            asked = true
            emptyList()
        }
        assertEquals(false, asked)
    }
}
