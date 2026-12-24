package com.trackr.service.vendor

import android.app.Application
import androidx.core.app.NotificationCompat
import androidx.test.core.app.ApplicationProvider
import com.trackr.R
import com.trackr.core.model.TrackingSessionState
import com.trackr.service.LiveProgressNotifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LiveUpdatePromotionTest {

    /** App 启动时 Koin 建好的实例（原来经 object 转发） */
    private val liveNotifier: LiveProgressNotifier get() = GlobalContext.get().get()

    private lateinit var context: Application

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun testIsColorOs_recognizesOppoFamilyBrands() {
        assertTrue(OppoFluidCloudAdapter.isColorOs("OnePlus", "OnePlus"))
        assertTrue(OppoFluidCloudAdapter.isColorOs("OPPO", "OPPO"))
        assertTrue(OppoFluidCloudAdapter.isColorOs("realme", "realme"))
        assertTrue(OppoFluidCloudAdapter.isColorOs("oplus", "OPPO"))
        assertFalse(OppoFluidCloudAdapter.isColorOs("Xiaomi", "Xiaomi"))
        assertFalse(OppoFluidCloudAdapter.isColorOs("google", "Google"))
    }

    @Test
    fun testCanPromote_isTrueWhenPlatformHasNoPromotionSupport() {
        assertTrue(LiveUpdatePromotion.canPromote(context))
        assertTrue(OppoFluidCloudAdapter.canShowFluidCloud(context))
    }

    @Test
    fun testBuildNotification_usesBusTabIconAsSmallIcon() {
        val state = TrackingSessionState(
            isActive = true,
            lineName = "49路",
            targetStopName = "上海体育馆",
            targetOrder = 10,
            startTrackingOrder = 7,
            currentBusOrder = 9,
            currentBusProgress = 0.5f,
            stopsRemaining = 1
        )

        val notification = liveNotifier.buildNotification(context, state)
        // 流体云里的 App 图标用 App 公交页的图标（与底栏「公交」页签同款）
        assertEquals(R.drawable.ic_stat_bus, notification.smallIcon.resId)
    }

    @Test
    fun testBuildNotification_requestsPromotedOngoingWithShortCriticalText() {
        val state = TrackingSessionState(
            isActive = true,
            lineName = "49路",
            targetStopName = "上海体育馆",
            targetOrder = 10,
            startTrackingOrder = 7,
            currentBusOrder = 9,
            currentBusProgress = 0.5f,
            stopsRemaining = 1
        )

        val notification = liveNotifier.buildNotification(context, state)
        assertTrue(NotificationCompat.isRequestPromotedOngoing(notification))

        val shortCriticalText = NotificationCompat.getShortCriticalText(notification)
        assertNotNull(shortCriticalText)
        assertTrue(shortCriticalText!!.length <= 7)
        assertEquals("剩1站", shortCriticalText)
    }

    @Test
    fun testBuildNotification_isNotColorizedSoPromotionStaysEligible() {
        val state = TrackingSessionState(
            isActive = true,
            lineName = "49路",
            targetStopName = "上海体育馆",
            targetOrder = 10,
            startTrackingOrder = 7,
            currentBusOrder = 9,
            currentBusProgress = 0.5f,
            stopsRemaining = 1
        )

        val notification = liveNotifier.buildNotification(context, state)
        // Android 16 的 hasPromotableCharacteristics() 要求「不能染色」，setColorized(true) 会直接失去上岛资格
        assertFalse(notification.extras.getBoolean(NotificationCompat.EXTRA_COLORIZED))
    }

    @Test
    fun testBuildNotification_carriesExplicitAccentColor() {
        val state = TrackingSessionState(
            isActive = true,
            lineName = "49路",
            targetStopName = "上海体育馆",
            targetOrder = 10,
            startTrackingOrder = 7,
            currentBusOrder = 9,
            currentBusProgress = 0.5f,
            stopsRemaining = 1
        )

        val notification = liveNotifier.buildNotification(context, state)
        // 染色通知的前景/背景由系统按 notification.color 推算，不给颜色系统自己挑就会出浅底浅字（issue #31）；
        // 颜色跟随 App 当前主题色（默认设置下是岩灰主色，深色时取深一档容器色）
        assertEquals(liveNotifier.resolveThemeAccent(context).accentBg, notification.color)
    }

    @Test
    fun testBuildNotification_progressStyleIsSetAsCompatTemplate() {
        val state = TrackingSessionState(
            isActive = true,
            lineName = "49路",
            targetStopName = "上海体育馆",
            targetOrder = 10,
            startTrackingOrder = 7,
            currentBusOrder = 9,
            currentBusProgress = 0.5f,
            stopsRemaining = 1
        )

        val notification = liveNotifier.buildNotification(context, state)
        val template = notification.extras.getString(NotificationCompat.EXTRA_COMPAT_TEMPLATE)
        assertEquals(NotificationCompat.ProgressStyle::class.java.name, template)
    }
}
