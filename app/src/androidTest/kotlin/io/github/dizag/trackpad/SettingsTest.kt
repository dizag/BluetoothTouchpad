package io.github.dizag.trackpad

import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import io.github.dizag.trackpad.bluetooth.BluetoothAccess
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.settings.Settings
import io.github.dizag.trackpad.storage.PreferencesSettingsStore
import io.github.dizag.trackpad.ui.MainActivity
import io.github.dizag.trackpad.ui.settings.COMPUTER_SCREEN
import io.github.dizag.trackpad.ui.settings.SettingsActivity
import io.github.dizag.trackpad.ui.settings.settingsEntries
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsTest {
    @get:Rule
    val permissions: GrantPermissionRule = GrantPermissionRule.grant(*BluetoothAccess.PERMISSIONS)

    private val app = ApplicationProvider.getApplicationContext<App>()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val preferences = app.getSharedPreferences("settings", Context.MODE_PRIVATE)

    // The phone's owner gets their settings back as they were.
    private lateinit var owners: Settings
    private lateinit var stored: Map<String, *>

    @Before
    fun rememberTheSettings() {
        stored = preferences.all.toMap()
        owners = app.settingsStore.current
    }

    @After
    fun putTheSettingsBack() {
        // The store of the running app holds what it last saved.
        app.settingsStore.save(owners)
        val editor = preferences.edit().clear()
        stored.forEach { (key, value) ->
            when (value) {
                is Boolean -> editor.putBoolean(key, value)
                is Float -> editor.putFloat(key, value)
                is Int -> editor.putInt(key, value)
                is Long -> editor.putLong(key, value)
                is String -> editor.putString(key, value)
            }
        }
        editor.commit()
    }

    @Test
    fun settingsSurviveRestart() {
        val changed = Settings(
            cursorSpeed = 2f,
            swipeNavigates = true,
            spokenPunctuation = false,
            newLineIsEnter = true,
            keyVibration = false,
            holdDrag = false,
            tapDrag = false,
            visibleButtons = true,
            scrollSpeed = 0.5f,
            scrollInertia = false,
            scrollInvert = true,
        )
        app.settingsStore.save(changed)
        // A new store is what the next process has.
        val next = PreferencesSettingsStore {
            app.getSharedPreferences("settings", Context.MODE_PRIVATE)
        }
        assertEquals(changed, next.current)
    }

    @Test
    fun openingSettingsKeepsTheLink() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            awaitLink()
            val seen = mutableListOf<LinkState?>()
            val observer: (LinkState?) -> Unit = { seen += it }
            instrumentation.runOnMainSync { app.status.observe(observer) }
            lateinit var main: MainActivity
            scenario.onActivity { main = it }
            (listOf(null) + settingsEntries.map { it.key }).forEach { openAndClose(main, it) }
            // A computer that is not stored: the screen is opened and nothing is written.
            openAndClose(main, COMPUTER_SCREEN, "00:00:00:00:00:00")
            instrumentation.runOnMainSync { app.status.stopObserving(observer) }
            assertTrue("link states: $seen", seen.all(::up))
        }
    }

    @Test
    fun hiddenButtonsTakeNoSpace() {
        app.settingsStore.save(app.settingsStore.current.copy(visibleButtons = false))
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            instrumentation.waitForIdleSync()
            scenario.onActivity { activity ->
                assertEquals(activity.height(R.id.trackpad), activity.height(R.id.pad))
            }
        }
        app.settingsStore.save(app.settingsStore.current.copy(visibleButtons = true))
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            instrumentation.waitForIdleSync()
            scenario.onActivity { activity ->
                val dp48 = activity.resources.getDimensionPixelSize(R.dimen.touch_target)
                val buttons = activity.findViewById<ViewGroup>(R.id.buttons)
                assertEquals(2, buttons.childCount)
                assertTrue((0 until buttons.childCount).all { buttons.getChildAt(it).height >= dp48 })
                assertEquals(
                    activity.height(R.id.trackpad),
                    activity.height(R.id.pad) + activity.height(R.id.buttons),
                )
            }
        }
    }

    private fun MainActivity.height(id: Int) = findViewById<View>(id).height

    /** Opens the list, or the screen of [key], over [main] and goes back. */
    private fun openAndClose(main: MainActivity, key: String?, computer: String? = null) {
        val monitor = Instrumentation.ActivityMonitor(SettingsActivity::class.java.name, null, false)
        instrumentation.addMonitor(monitor)
        val intent = Intent(main, SettingsActivity::class.java)
        if (key != null) intent.putExtra(SettingsActivity.EXTRA_SCREEN, key)
        if (computer != null) intent.putExtra(SettingsActivity.EXTRA_COMPUTER, computer)
        instrumentation.runOnMainSync { main.startActivity(intent) }
        val screen = monitor.waitForActivityWithTimeout(5_000)
        instrumentation.removeMonitor(monitor)
        assertNotNull("settings screen $key", screen)
        instrumentation.waitForIdleSync()
        instrumentation.runOnMainSync { screen.finish() }
        instrumentation.waitForIdleSync()
    }

    private fun awaitLink() {
        val deadline = SystemClock.uptimeMillis() + 5_000
        while (!up(app.status.state) && SystemClock.uptimeMillis() < deadline) {
            SystemClock.sleep(50)
        }
        assertTrue("link state after 5 s: ${app.status.state}", up(app.status.state))
    }

    private fun up(state: LinkState?) =
        state == LinkState.Waiting || state is LinkState.Connecting || state is LinkState.Connected
}
