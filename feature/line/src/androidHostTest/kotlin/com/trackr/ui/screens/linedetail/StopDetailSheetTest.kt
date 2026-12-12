package com.trackr.ui.screens.linedetail

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.trackr.core.designsystem.theme.TrackrTheme
import com.trackr.core.domain.platform.ExternalMapApp
import com.trackr.core.model.BusStop
import com.trackr.core.model.MetroTransfer
import com.trackr.ui.screens.linedetail.components.StopDetailSheet
import com.trackr.ui.screens.linedetail.components.stopSheetMetroSummary
import com.trackr.ui.components.map.MapChooserSheet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 站点 Sheet：「站名 + 可换乘地铁」的标题区、两个动作、点动作发出的回调 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StopDetailSheetTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun stop(name: String, metros: List<MetroTransfer>) =
        BusStop(stopId = "s1", name = name, order = 3, wgsLat = 31.2, wgsLng = 121.4, metroTransfers = metros)

    private fun metro(name: String) = MetroTransfer(name = name, colorHex = "CC0000")

    @Test
    fun sheet_showsStopName_andMetroHint() {
        val target = stop("人民广场", listOf(metro("1号线"), metro("2号线"), metro("8号线")))
        composeTestRule.setContent {
            TrackrTheme {
                StopDetailSheet(stop = target, onOpenSameStopLines = {}, onNavigateToMap = {}, onDismiss = {})
            }
        }

        composeTestRule.onNodeWithText("人民广场").assertIsDisplayed()
        composeTestRule.onNodeWithText("本站可以换乘 1号线、2号线、8号线").assertIsDisplayed()
        composeTestRule.onNodeWithText("查看同站线路").assertIsDisplayed()
        composeTestRule.onNodeWithText("地图定位到这里").assertIsDisplayed()
    }

    @Test
    fun sheet_withoutMetro_hasNoMetroHint() {
        val target = stop("小站", emptyList())
        composeTestRule.setContent {
            TrackrTheme {
                StopDetailSheet(stop = target, onOpenSameStopLines = {}, onNavigateToMap = {}, onDismiss = {})
            }
        }

        composeTestRule.onNodeWithText("小站").assertIsDisplayed()
        // 不能冒出「本站可以换乘 」这种空话
        composeTestRule.onAllNodesWithText("本站可以换乘", substring = true).assertCountEquals(0)
    }

    @Test
    fun actions_fireTheirCallbacks() {
        var sameStop = 0
        var map = 0
        val target = stop("人民广场", listOf(metro("1号线")))
        composeTestRule.setContent {
            TrackrTheme {
                StopDetailSheet(
                    stop = target,
                    onOpenSameStopLines = { sameStop++ },
                    onNavigateToMap = { map++ },
                    onDismiss = {}
                )
            }
        }

        composeTestRule.onNodeWithText("查看同站线路").performClick()
        composeTestRule.onNodeWithText("地图定位到这里").performClick()

        assertEquals(1, sameStop)
        assertEquals(1, map)
    }

    @Test
    fun mapChooser_offersEveryInstalledApp() {
        var picked: ExternalMapApp? = null
        composeTestRule.setContent {
            TrackrTheme {
                MapChooserSheet(
                    apps = listOf(ExternalMapApp.AMAP, ExternalMapApp.BAIDU),
                    onSelect = { picked = it },
                    onDismiss = {}
                )
            }
        }

        composeTestRule.onNodeWithText("高德地图").assertIsDisplayed()
        composeTestRule.onNodeWithText("百度地图").performClick()
        assertEquals(ExternalMapApp.BAIDU, picked)
    }

    @Test
    fun metroSummary_truncatesToFourLines() {
        val many = (1..6).map { metro("${it}号线") }
        // 一个站挂五六条线极少见，写全反而读不完
        assertEquals("1号线、2号线、3号线、4号线", stopSheetMetroSummary(many))
    }
}
