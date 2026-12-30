package io.github.dizag.trackpad

import android.Manifest
import android.app.Instrumentation
import android.content.res.Configuration
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import io.github.dizag.magnifier.ui.MagnifierActivity
import io.github.dizag.trackpad.bluetooth.BluetoothAccess
import io.github.dizag.trackpad.ui.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LoudLensTest {
    @get:Rule
    val permissions: GrantPermissionRule =
        GrantPermissionRule.grant(*BluetoothAccess.PERMISSIONS, Manifest.permission.CAMERA)

    private val app = ApplicationProvider.getApplicationContext<App>()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun twoQuickTapsOpenItOnceAndTheLinkStaysUp() {
        val monitor = Instrumentation.ActivityMonitor(MagnifierActivity::class.java.name, null, false)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            app.assertLinkStaysUp {
                instrumentation.addMonitor(monitor)
                scenario.onActivity { main ->
                    repeat(2) { main.findViewById<View>(R.id.loudlens_button).performClick() }
                }
                val screen = monitor.waitForActivityWithTimeout(5_000)
                assertNotNull("LoudLens was not opened", screen)
                instrumentation.waitForIdleSync()
                instrumentation.removeMonitor(monitor)
                assertEquals(1, monitor.hits)
                instrumentation.runOnMainSync { screen.finish() }
                instrumentation.waitForIdleSync()
            }
        }
    }

    /** On a small phone with the largest letters, before the status bar is hidden. */
    @Test
    fun theButtonsOfTheStripAreLargeEnoughAndTheNameIsWhole() = instrumentation.runOnMainSync {
        for ((width, height) in listOf(SHORT to LONG - STATUS_BAR, LONG to SHORT - STATUS_BAR)) {
            val root = mainLayout(width, height)
            val least = root.resources.getDimensionPixelSize(R.dimen.touch_target)
            for (id in BUTTONS) {
                val button = root.findViewById<View>(id)
                val name = root.resources.getResourceEntryName(id)
                assertTrue("$name: ${button.width} x ${button.height}", button.width >= least && button.height >= least)
            }
            val name = root.findViewById<TextView>(R.id.loudlens_button)
            assertEquals(1, name.lineCount)
            assertTrue(name.layout.getLineWidth(0) <= name.width - name.paddingLeft - name.paddingRight)
        }
    }

    private fun mainLayout(widthDp: Int, heightDp: Int): View {
        val settings = Configuration().apply {
            fontScale = 2f
            orientation =
                if (widthDp < heightDp) Configuration.ORIENTATION_PORTRAIT else Configuration.ORIENTATION_LANDSCAPE
        }
        val context = ContextThemeWrapper(app.createConfigurationContext(settings), android.R.style.Theme_DeviceDefault_NoActionBar)
        val density = context.resources.displayMetrics.density
        val width = (widthDp * density).toInt()
        val height = (heightDp * density).toInt()
        return LayoutInflater.from(context).inflate(R.layout.activity_main, null).apply {
            measure(exactly(width), exactly(height))
            layout(0, 0, width, height)
        }
    }

    private fun exactly(size: Int) = View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)

    private companion object {
        /** In dp. */
        const val SHORT = 360
        const val LONG = 640
        const val STATUS_BAR = 24
        val BUTTONS = listOf(
            R.id.talk_bulgarian, R.id.talk_english, R.id.talk_french,
            R.id.arrows_button, R.id.numbers_button, R.id.letters_button,
            R.id.loudlens_button, R.id.settings_button,
        )
    }
}
