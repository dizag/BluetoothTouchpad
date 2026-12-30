package io.github.dizag.trackpad

import android.view.Gravity
import android.view.View
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.dizag.trackpad.ui.panel.KeyGridView
import io.github.dizag.trackpad.ui.panel.KeyListener
import io.github.dizag.trackpad.ui.panel.KeyRow
import io.github.dizag.trackpad.ui.panel.KeySpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KeyGridViewTest {
    private val grid = KeyGridView(InstrumentationRegistry.getInstrumentation().targetContext, null)

    /** What a screen reader is told of each key: whether it can be checked, and whether it is. */
    @Suppress("DEPRECATION") // What replaces isChecked is missing in the oldest system supported.
    private fun told() = List(grid.childCount) {
        val info = grid.getChildAt(it).createAccessibilityNodeInfo()
        info.isCheckable to info.isChecked
    }

    private fun exactly(px: Int) = View.MeasureSpec.makeMeasureSpec(px, View.MeasureSpec.EXACTLY)

    private fun showAToggleAndAPlainKey() {
        val listener = object : KeyListener {
            override fun keyDown(id: Int) = Unit

            override fun keyUp(id: Int) = Unit
        }
        grid.show(listOf(KeyRow(listOf(KeySpec(1, "toggle", toggle = true), KeySpec(2, "plain")))), listener)
    }

    @Test
    fun aToggleIsWrittenAsAnyOtherKey() {
        showAToggleAndAPlainKey()
        // The alignment of a style is known only after measuring.
        grid.measure(exactly(400), exactly(200))
        val (toggle, plain) = List(grid.childCount) { grid.getChildAt(it) as TextView }
        assertEquals(View.TEXT_ALIGNMENT_GRAVITY, toggle.textAlignment)
        assertEquals(Gravity.CENTER, toggle.gravity)
        assertEquals(plain.textAlignment, toggle.textAlignment)
        assertEquals(plain.gravity, toggle.gravity)
        assertEquals(plain.typeface, toggle.typeface)
    }

    @Test
    fun onlyAToggleIsCheckedAndOnlyWhileLit() {
        showAToggleAndAPlainKey()
        assertEquals(listOf(true to false, false to false), told())
        grid.setLit(1, true)
        assertEquals(listOf(true to true, false to false), told())
        grid.setLit(1, false)
        assertEquals(listOf(true to false, false to false), told())
    }

    @Test
    fun aNewLabelBringsItsDescription() {
        showAToggleAndAPlainKey()
        grid.setLabel(1, "⌘", "Command")
        assertEquals("Command", grid.getChildAt(0).contentDescription)
        grid.setLabel(1, "Win", null)
        assertNull(grid.getChildAt(0).contentDescription)
    }
}
