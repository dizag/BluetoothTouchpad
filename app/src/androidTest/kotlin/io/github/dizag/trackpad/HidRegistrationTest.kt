package io.github.dizag.trackpad

import android.os.SystemClock
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import io.github.dizag.trackpad.bluetooth.BluetoothAccess
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.ui.MainActivity
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HidRegistrationTest {
    @get:Rule
    val permissions: GrantPermissionRule = GrantPermissionRule.grant(*BluetoothAccess.PERMISSIONS)

    @Test
    fun registersWithinFiveSeconds() {
        val app = ApplicationProvider.getApplicationContext<App>()
        ActivityScenario.launch(MainActivity::class.java).use {
            val deadline = SystemClock.uptimeMillis() + 5_000
            while (!registered(app.status.state) && SystemClock.uptimeMillis() < deadline) {
                SystemClock.sleep(50)
            }
            assertTrue("link state after 5 s: ${app.status.state}", registered(app.status.state))
        }
    }

    private fun registered(state: LinkState?) =
        state == LinkState.Waiting || state is LinkState.Connecting || state is LinkState.Connected
}
