package io.github.dizag.trackpad

import android.view.View
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.dizag.trackpad.ui.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PanelSwitchTest {
    private val panels = listOf(R.id.trackpad, R.id.arrows, R.id.numbers)

    private fun MainActivity.visible() = panels.filter { findViewById<View>(it).visibility == View.VISIBLE }

    @Test
    fun exactlyOneOfTheThreePanelsIsShown() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                fun tap(button: Int, shown: Int) {
                    activity.findViewById<View>(button).performClick()
                    assertEquals(listOf(shown), activity.visible())
                }
                assertEquals(listOf(R.id.trackpad), activity.visible())
                tap(R.id.arrows_button, R.id.arrows)
                tap(R.id.numbers_button, R.id.numbers)
                tap(R.id.numbers_button, R.id.trackpad)
                tap(R.id.numbers_button, R.id.numbers)
                tap(R.id.arrows_button, R.id.arrows)
                tap(R.id.arrows_button, R.id.trackpad)
            }
        }
    }
}
