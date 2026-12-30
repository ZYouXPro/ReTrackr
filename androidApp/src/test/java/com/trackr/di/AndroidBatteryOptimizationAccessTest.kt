package com.trackr.di

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import com.trackr.ui.platform.BatteryOptimizationMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AndroidBatteryOptimizationAccessTest {

    private val app: Application = ApplicationProvider.getApplicationContext()

    @Test
    fun colorOs_reportsColorOsModeWithoutFakeStatus_andOpensAppDetailsSettings() {
        val access = AndroidBatteryOptimizationAccess(app, isColorOs = true)

        val status = access.status()
        assertEquals(BatteryOptimizationMode.COLOR_OS, status.mode)
        assertNull(status.ignoring)

        assertTrue(access.openSettings())
        val started = shadowOf(app).nextStartedActivity
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, started.action)
        assertEquals(Uri.fromParts("package", app.packageName, null), started.data)
    }

    @Test
    fun standardAndroid_requestsIgnoreWhenRestricted_andOpensListWhenAlreadyIgnoring() {
        val pm = app.getSystemService(Context.POWER_SERVICE) as PowerManager
        val access = AndroidBatteryOptimizationAccess(app, isColorOs = false)

        shadowOf(pm).setIgnoringBatteryOptimizations(app.packageName, false)
        val restricted = access.status()
        assertEquals(BatteryOptimizationMode.STANDARD, restricted.mode)
        assertEquals(false, restricted.ignoring)

        assertTrue(access.openSettings())
        val requestIntent = shadowOf(app).nextStartedActivity
        assertEquals(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, requestIntent.action)
        assertEquals(Uri.fromParts("package", app.packageName, null), requestIntent.data)

        shadowOf(pm).setIgnoringBatteryOptimizations(app.packageName, true)
        val granted = access.status()
        assertEquals(BatteryOptimizationMode.STANDARD, granted.mode)
        assertEquals(true, granted.ignoring)

        assertTrue(access.openSettings())
        val settingsIntent = shadowOf(app).nextStartedActivity
        assertEquals(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS, settingsIntent.action)
    }
}
