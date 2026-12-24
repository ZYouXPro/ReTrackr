package com.trackr.ui.components

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.graphics.Color
import com.itos.coui.theme.CouiColor
import com.itos.coui.theme.CouiPresets
import com.trackr.core.designsystem.theme.TrackrTheme
import com.trackr.core.model.BusStop
import com.trackr.core.model.LiveBus
import com.trackr.core.model.SegmentTrafficLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ExpressiveRouteRailUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testRouteRail_rendersStopsAndHandlesClick() {
        val stops = listOf(
            BusStop(stopId = "1", name = "汉口路", order = 1),
            BusStop(stopId = "2", name = "人民广场", order = 2),
            BusStop(stopId = "3", name = "上海体育馆", order = 3)
        )
        val buses = listOf(
            LiveBus(busId = "bus_101", plateOrFleetNo = "沪A1234", order = 2, etaSeconds = 60)
        )

        var selectedStop: BusStop? = null
        var selectedBus: LiveBus? = null

        composeTestRule.setContent {
            TrackrTheme {
                ExpressiveRouteRail(
                    stops = stops,
                    buses = buses,
                    selectedStop = stops[1],
                    onSelectStop = { selectedStop = it },
                    onSelectBus = { selectedBus = it }
                )
            }
        }

        // 纵向时间轴：站名完整横排显示
        composeTestRule.onNodeWithText("汉口路").assertIsDisplayed()
        composeTestRule.onNodeWithText("人民广场").assertIsDisplayed()
        composeTestRule.onNodeWithText("上海体育馆").assertIsDisplayed()
        // 选中站（人民广场）带「候车中」标签：竖排里没有横排那种空间限制，站名旁边一个标签更好认
        composeTestRule.onNodeWithText("候车中").assertIsDisplayed()

        // 点击第三站（上海体育馆）触发站台选择
        composeTestRule.onNodeWithText("上海体育馆").performClick()

        assertNotNull(selectedStop)
        assertEquals("上海体育馆", selectedStop?.name)
        assertEquals(3, selectedStop?.order)
    }

    @Test
    fun testRouteRailItems_insideLazyColumn_rendersAndHandlesClick() {
        val stops = listOf(
            BusStop(stopId = "1", name = "汉口路", order = 1),
            BusStop(stopId = "2", name = "人民广场", order = 2),
            BusStop(stopId = "3", name = "上海体育馆", order = 3)
        )
        val buses = listOf(
            LiveBus(busId = "bus_101", plateOrFleetNo = "沪A1234", order = 2, etaSeconds = 60)
        )

        var selectedStop: BusStop? = null

        composeTestRule.setContent {
            TrackrTheme {
                LazyColumn {
                    routeRailItems(
                        stops = stops,
                        busesByOrder = buses.groupBy { it.order },
                        selectedOrder = 1,
                        selectedBusId = null,
                        onSelectStop = { selectedStop = it },
                        onSelectBus = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("汉口路").assertIsDisplayed()
        composeTestRule.onNodeWithText("1234").assertIsDisplayed()

        composeTestRule.onNodeWithText("上海体育馆").performClick()
        assertEquals(3, selectedStop?.order)
        assertEquals(2, routeRailItemIndex(stops, 3))
    }

    @Test
    fun testVerticalRouteRail_rendersStopsInVerticalMode() {
        val stops = listOf(
            BusStop(stopId = "1", name = "汉口路", order = 1),
            BusStop(stopId = "2", name = "人民广场", order = 2)
        )

        var clickedStop: BusStop? = null

        composeTestRule.setContent {
            TrackrTheme {
                ExpressiveRouteRail(
                    stops = stops,
                    buses = emptyList(),
                    selectedStop = stops[0],
                    onSelectStop = { clickedStop = it },
                    onSelectBus = {}
                )
            }
        }

        // 纵向模式下站名横排完整显示
        composeTestRule.onNodeWithText("汉口路").assertIsDisplayed()
        composeTestRule.onNodeWithText("人民广场").assertIsDisplayed()

        composeTestRule.onNodeWithText("人民广场").performClick()
        assertEquals("人民广场", clickedStop?.name)
    }

    @Test
    fun testVerticalRouteRail_rendersBusChipWithoutEnteringText() {
        val stops = listOf(
            BusStop(stopId = "1", name = "汉口路", order = 1),
            BusStop(stopId = "2", name = "人民广场", order = 2)
        )
        val buses = listOf(
            LiveBus(busId = "bus_101", plateOrFleetNo = "沪A1234", order = 2, isArrived = false),
            LiveBus(busId = "bus_102", plateOrFleetNo = "沪A5678", order = 1, isArrived = true)
        )

        composeTestRule.setContent {
            TrackrTheme {
                ExpressiveRouteRail(
                    stops = stops,
                    buses = buses,
                    selectedStop = stops[0],
                    onSelectStop = {},
                    onSelectBus = {}
                )
            }
        }

        // 未到站的车辆只展示简短车牌号，不再包含“进站中”后缀
        composeTestRule.onNodeWithText("1234").assertIsDisplayed()
        // 已到站的车辆保持展示“已到站”
        composeTestRule.onNodeWithText("已到站").assertIsDisplayed()
    }

    @Test
    fun testVerticalRouteRail_inTransitBusSitsBetweenStops() {
        val stops = listOf(
            BusStop(stopId = "1", name = "汉口路", order = 1),
            BusStop(stopId = "2", name = "人民广场", order = 2)
        )
        // 有坐标、没到站：车真跑在两站之间，车标应该落在两站中间，而不是被吸到某一站上
        val buses = listOf(
            LiveBus(
                busId = "bus_101",
                plateOrFleetNo = "沪A1234",
                order = 2,
                segmentProgress = 0.5f,
                wgsLat = 31.0,
                wgsLng = 121.0
            )
        )

        composeTestRule.setContent {
            TrackrTheme {
                ExpressiveRouteRail(
                    stops = stops,
                    buses = buses,
                    selectedStop = stops[0],
                    onSelectStop = {},
                    onSelectBus = {}
                )
            }
        }

        val firstStop = composeTestRule.onNodeWithText("汉口路").getUnclippedBoundsInRoot()
        val secondStop = composeTestRule.onNodeWithText("人民广场").getUnclippedBoundsInRoot()
        val chip = composeTestRule.onNodeWithText("1234").getUnclippedBoundsInRoot()
        val chipCenterY = (chip.top + chip.bottom) / 2

        assertTrue("车标应在第一站下面（跑在站间）", chipCenterY > firstStop.bottom)
        assertTrue("车标应在第二站上面（还没进站）", chipCenterY < secondStop.top)
    }

    @Test
    fun testGetRouteSegmentColor_consistentLogic() {
        val lightColors = com.trackr.core.designsystem.theme.LightBusSemanticColors

        // 1. 首站或全景模式 (currentSelectedOrder <= 1)：所有路段均为活跃绿
        assertEquals(
            lightColors.routeTrackActive,
            getRouteSegmentColor(fromOrder = 1, toOrder = 2, currentSelectedOrder = 1, busColors = lightColors)
        )
        assertEquals(
            lightColors.routeTrackActive,
            getRouteSegmentColor(fromOrder = 2, toOrder = 3, currentSelectedOrder = 1, busColors = lightColors)
        )

        // 2. 候车中模式 (currentSelectedOrder = 3)：候车站之前的各路段为已过站灰，候车站及之后路段为活跃绿
        // 路段 1->2 (已过站)
        assertEquals(
            lightColors.busPassedGray,
            getRouteSegmentColor(fromOrder = 1, toOrder = 2, currentSelectedOrder = 3, busColors = lightColors)
        )
        // 路段 2->3 (到达候车站之前的进站路段，亦属于用户无法乘坐的历史区间 -> 灰)
        assertEquals(
            lightColors.busPassedGray,
            getRouteSegmentColor(fromOrder = 2, toOrder = 3, currentSelectedOrder = 3, busColors = lightColors)
        )
        // 路段 3->4 (候车站出发路段，属于乘车可达区间 -> 绿)
        assertEquals(
            lightColors.routeTrackActive,
            getRouteSegmentColor(fromOrder = 3, toOrder = 4, currentSelectedOrder = 3, busColors = lightColors)
        )
        // 路段 4->5 (后续乘车区间 -> 绿)
        assertEquals(
            lightColors.routeTrackActive,
            getRouteSegmentColor(fromOrder = 4, toOrder = 5, currentSelectedOrder = 3, busColors = lightColors)
        )
    }

    @Test
    fun testResolveRailBusMarkerColor_usesCouiBlueWhenTrafficAvailable() {
        val lightColors = com.trackr.core.designsystem.theme.LightBusSemanticColors
        val selectedAccent = CouiColor.Day.BLUE

        // 无路况或仅有 UNKNOWN：未选中车辆箭头维持绿色
        assertFalse(emptyMap<Int, SegmentTrafficLevel>().hasKnownTraffic())
        assertFalse(mapOf(1 to SegmentTrafficLevel.UNKNOWN).hasKnownTraffic())
        assertEquals(
            lightColors.busChipContent,
            resolveRailBusMarkerColor(
                isSelected = false,
                hasTraffic = false,
                isDark = false,
                selectedAccentColor = selectedAccent,
                defaultTransitColor = lightColors.busChipContent,
            )
        )

        // 有路况数据时：未选中车辆箭头切为 COUI 主题蓝（区分浅深色）
        assertTrue(mapOf(1 to SegmentTrafficLevel.SMOOTH).hasKnownTraffic())
        assertEquals(
            CouiColor.Day.BLUE,
            resolveRailBusMarkerColor(
                isSelected = false,
                hasTraffic = true,
                isDark = false,
                selectedAccentColor = selectedAccent,
                defaultTransitColor = lightColors.busChipContent,
            )
        )
        assertEquals(
            CouiColor.Night.BLUE,
            resolveRailBusMarkerColor(
                isSelected = false,
                hasTraffic = true,
                isDark = true,
                selectedAccentColor = CouiColor.Night.BLUE,
                defaultTransitColor = lightColors.busChipContent,
            )
        )

        // 选中车辆始终使用强调色
        assertEquals(
            selectedAccent,
            resolveRailBusMarkerColor(
                isSelected = true,
                hasTraffic = false,
                isDark = false,
                selectedAccentColor = selectedAccent,
                defaultTransitColor = lightColors.busChipContent,
            )
        )
    }

    @Test
    fun testResolveRailBusChipColors_matchesArrowColorWhenTrafficAvailable() {
        val lightColors = com.trackr.core.designsystem.theme.LightBusSemanticColors
        val lightPreset = CouiPresets.Light
        val darkPreset = CouiPresets.Dark

        // 无路况时保持原绿色系与选中强调色浅底
        assertEquals(
            RailBusChipColors(lightColors.busChipContainer, lightColors.busChipContent),
            resolveRailBusChipColors(
                isSelected = false,
                isArrived = false,
                hasTraffic = false,
                isDark = false,
                selectedAccentColor = lightPreset.accentOnSurface,
                selectedControlAccentColor = lightPreset.controlAccent,
                selectedOnAccentColor = lightPreset.onAccent,
                busColors = lightColors,
            )
        )
        assertEquals(
            RailBusChipColors(lightColors.busArrivingAmber, Color.White),
            resolveRailBusChipColors(
                isSelected = false,
                isArrived = true,
                hasTraffic = false,
                isDark = false,
                selectedAccentColor = lightPreset.accentOnSurface,
                selectedControlAccentColor = lightPreset.controlAccent,
                selectedOnAccentColor = lightPreset.onAccent,
                busColors = lightColors,
            )
        )

        // 有路况时：未选中在途车标切换为 COUI 主题蓝浅底 + 蓝字（浅/深色分别对齐），与下方蓝色箭头统一
        assertEquals(
            RailBusChipColors(CouiColor.Day.BLUE.copy(alpha = 0.12f), CouiColor.Day.BLUE),
            resolveRailBusChipColors(
                isSelected = false,
                isArrived = false,
                hasTraffic = true,
                isDark = false,
                selectedAccentColor = lightPreset.accentOnSurface,
                selectedControlAccentColor = lightPreset.controlAccent,
                selectedOnAccentColor = lightPreset.onAccent,
                busColors = lightColors,
            )
        )
        assertEquals(
            RailBusChipColors(CouiColor.Night.BLUE.copy(alpha = 0.22f), CouiPresets.Dark.accentOnSurface),
            resolveRailBusChipColors(
                isSelected = false,
                isArrived = false,
                hasTraffic = true,
                isDark = true,
                selectedAccentColor = darkPreset.accentOnSurface,
                selectedControlAccentColor = darkPreset.controlAccent,
                selectedOnAccentColor = darkPreset.onAccent,
                busColors = lightColors,
            )
        )

        // 有路况时：已到站车标改为 COUI 主题蓝实心底 + 白字
        assertEquals(
            RailBusChipColors(CouiColor.Day.BLUE, Color.White),
            resolveRailBusChipColors(
                isSelected = false,
                isArrived = true,
                hasTraffic = true,
                isDark = false,
                selectedAccentColor = lightPreset.accentOnSurface,
                selectedControlAccentColor = lightPreset.controlAccent,
                selectedOnAccentColor = lightPreset.onAccent,
                busColors = lightColors,
            )
        )

        // 有路况时：选中跟随车标改用实心强调色底 + 白字，与未选中浅蓝车标清晰区分
        assertEquals(
            RailBusChipColors(lightPreset.controlAccent, lightPreset.onAccent),
            resolveRailBusChipColors(
                isSelected = true,
                isArrived = false,
                hasTraffic = true,
                isDark = false,
                selectedAccentColor = lightPreset.accentOnSurface,
                selectedControlAccentColor = lightPreset.controlAccent,
                selectedOnAccentColor = lightPreset.onAccent,
                busColors = lightColors,
            )
        )
    }
}
