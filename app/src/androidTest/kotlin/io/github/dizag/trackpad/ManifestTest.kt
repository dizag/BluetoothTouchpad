package io.github.dizag.trackpad

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.FeatureInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.dizag.magnifier.ui.MagnifierActivity
import io.github.dizag.trackpad.ui.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** What the manifests of the modules and the libraries give together. */
@RunWith(AndroidJUnit4::class)
class ManifestTest {
    private val app = ApplicationProvider.getApplicationContext<App>()
    private val packages = app.packageManager

    @Test
    fun noInternetPermission() {
        assertEquals(PackageManager.PERMISSION_DENIED, app.checkSelfPermission(Manifest.permission.INTERNET))
        assertEquals(PackageManager.PERMISSION_DENIED, app.checkSelfPermission(Manifest.permission.ACCESS_NETWORK_STATE))
    }

    @Test
    fun noPermissionsButThoseOfTheTrackpadAndTheCamera() {
        val expected = mutableSetOf(
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.BLUETOOTH_ADVERTISE,
            Manifest.permission.VIBRATE,
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.CAMERA,
        )
        // A newer phone does not count those that end with Android 11.
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.R) {
            expected += setOf(Manifest.permission.BLUETOOTH, Manifest.permission.BLUETOOTH_ADMIN)
        }
        val requested = packages.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions.orEmpty()

        assertEquals(expected, requested.toSet())
    }

    @Test
    fun onlyTheTrackpadIsInTheListOfApplications() {
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(app.packageName)
        val screens = packages.queryIntentActivities(launcher, 0).map { it.activityInfo.name }

        assertEquals(listOf(MainActivity::class.java.name), screens)
    }

    @Test
    fun noOtherApplicationOpensTheMagnifier() {
        val screen = ComponentName(app, MagnifierActivity::class.java)

        assertFalse(packages.getActivityInfo(screen, 0).exported)
    }

    @Test
    fun nothingIsBackedUp() {
        assertEquals(0, app.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
    }

    @Test
    fun aPhoneWithoutACameraCanHaveTheApp() {
        val features = packages.getPackageInfo(app.packageName, PackageManager.GET_CONFIGURATIONS)
            .reqFeatures.orEmpty()

        assertTrue(features.none { it.flags and FeatureInfo.FLAG_REQUIRED != 0 && "camera" in it.name.orEmpty() })
    }
}
