package io.github.dizag.magnifier

import android.Manifest
import android.content.Context
import android.content.pm.FeatureInfo
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ManifestTest {
    private val app = ApplicationProvider.getApplicationContext<Context>()
    private val requested = app.packageManager
        .getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
        .requestedPermissions.orEmpty()

    @Test
    fun noInternetPermission() {
        assertFalse(Manifest.permission.INTERNET in requested)
        assertFalse(Manifest.permission.ACCESS_NETWORK_STATE in requested)
        assertEquals(PackageManager.PERMISSION_DENIED, app.checkSelfPermission(Manifest.permission.INTERNET))
    }

    @Test
    fun aPhoneWithoutACameraCanHaveTheApp() {
        val features = app.packageManager
            .getPackageInfo(app.packageName, PackageManager.GET_CONFIGURATIONS)
            .reqFeatures.orEmpty()

        assertTrue(Manifest.permission.CAMERA in requested)
        assertTrue(features.none { it.flags and FeatureInfo.FLAG_REQUIRED != 0 && "camera" in it.name.orEmpty() })
    }
}
