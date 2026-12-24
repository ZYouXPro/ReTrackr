package com.trackr

import android.content.Intent
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.trackr.core.model.DataSourceType
import com.trackr.core.navigation.ScreenKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Config(qualifiers = "w411dp-h891dp")
@RunWith(RobolectricTestRunner::class)
class SecondaryActivityTest {

    @get:Rule
    val composeTestRule = createEmptyComposeRule()

    @Test
    fun encodeAndDecodeScreenKey_roundTripsSecondaryDestinations() {
        val keys = listOf<ScreenKey>(
            ScreenKey.About,
            ScreenKey.ThemeSettings,
            ScreenKey.AmapKey,
            ScreenKey.FavoritesEdit,
            ScreenKey.Search,
            ScreenKey.ReminderEdit("rem-42"),
            ScreenKey.RouteDetail("group-1"),
            ScreenKey.RouteEdit(null),
            ScreenKey.RouteEdit("group-2"),
            ScreenKey.LineDetail(
                cityId = "034",
                lineId = "line_49",
                targetOrder = 4,
                stopId = "stop_004",
                source = DataSourceType.MYGOLBS,
                lineName = "49路",
            ),
            ScreenKey.StopDetail(
                cityId = "034",
                stopId = "stop_004",
                stopName = "人民广场",
                lat = 31.23,
                lng = 121.47,
            ),
        )
        for (key in keys) {
            val encoded = SecondaryActivity.encodeScreenKey(key)
            assertEquals(key, SecondaryActivity.decodeScreenKey(encoded))
        }
        assertNull(SecondaryActivity.decodeScreenKey(null))
        assertNull(SecondaryActivity.decodeScreenKey(""))
        assertNull(SecondaryActivity.decodeScreenKey("{broken"))
    }

    @Test
    fun launchWithoutKey_finishesImmediately() {
        val controller = Robolectric.buildActivity(SecondaryActivity::class.java)
        controller.create()
        assertTrue(controller.get().isFinishing)
        controller.destroy()
    }

    @Test
    fun launchWithAboutKey_rendersAboutScreen() {
        val intent = Intent(ApplicationProvider.getApplicationContext(), SecondaryActivity::class.java)
            .putExtra("com.trackr.SECONDARY_SCREEN_KEY", SecondaryActivity.encodeScreenKey(ScreenKey.About))
        val controller = Robolectric.buildActivity(SecondaryActivity::class.java, intent)
        try {
            controller.create().start().resume().visible()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("应用信息").assertExists()
            composeTestRule.onAllNodesWithText("ReTrackr").assertCountEquals(2)
        } finally {
            controller.pause().stop().destroy()
        }
    }
}
