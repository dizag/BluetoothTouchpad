package io.github.dizag.trackpad

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.dizag.trackpad.ui.panel.KeyGridView
import io.github.dizag.trackpad.ui.panel.KeyListener
import io.github.dizag.trackpad.ui.panel.KeyRow
import io.github.dizag.trackpad.ui.panel.KeySpec
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KeyGridViewTest {
    private val grid = KeyGridView(InstrumentationRegistry.getInstrumentation().targetContext, null)

    /** What a screen reader is told of each key: whether it can be checked, and whether it is. */
    private fun told() = List(grid.childCount) {
        val info = grid.getChildAt(it).createAccessibilityNodeInfo()
        info.isCheckable to info.isChecked
    }

    @Test
    fun onlyAToggleIsCheckedAndOnlyWhileLit() {
        val listener = object : KeyListener {
            override fun keyDown(id: Int) = Unit

            override fun keyUp(id: Int) = Unit
        }
        grid.show(listOf(KeyRow(listOf(KeySpec(1, "toggle", toggle = true), KeySpec(2, "plain")))), listener)
        assertEquals(listOf(true to false, false to false), told())
        grid.setLit(1, true)
        assertEquals(listOf(true to true, false to false), told())
        grid.setLit(1, false)
        assertEquals(listOf(true to false, false to false), told())
    }
}
