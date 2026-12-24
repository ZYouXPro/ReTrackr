package com.trackr.data.location

import android.content.Context
import android.content.Intent
import android.location.LocationManager
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** 系统定位总开关变化流：先发当前状态，之后跟随系统开关广播（定位重新打开后首页靠它及时重新定位） */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AndroidLocationSourceTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val source = AndroidLocationSource(context)

    @Test
    fun locationEnabledChanges_emitsCurrentStateAndFollowsSystemToggle() = runBlocking {
        shadowOf(locationManager).setLocationEnabled(true)
        val emissions = mutableListOf<Boolean>()
        val job = launch(Dispatchers.Main.immediate) {
            source.locationEnabledChanges().take(2).collect { emissions += it }
        }
        shadowOf(Looper.getMainLooper()).idle()

        shadowOf(locationManager).setLocationEnabled(false)
        context.sendBroadcast(Intent(LocationManager.PROVIDERS_CHANGED_ACTION))
        shadowOf(Looper.getMainLooper()).idle()

        job.join()
        assertEquals(listOf(true, false), emissions)
    }
}
