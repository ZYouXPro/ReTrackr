package com.trackr.ui.components

import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.trackr.core.designsystem.theme.TrackrTheme
import com.trackr.core.model.BusStop
import com.trackr.core.model.LiveBus
import com.trackr.core.model.MetroTransfer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 横排走向条：站名竖排但无障碍读完整站名；点站换候车、点车标跟随。
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HorizontalRouteRailUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val stops = listOf(
        BusStop(stopId = "1", name = "汉口路", order = 1),
        BusStop(stopId = "2", name = "人民广场", order = 2),
        BusStop(stopId = "3", name = "上海体育馆", order = 3)
    )

    @Test
    fun rendersAllStops_clickSelectsStation() {
        var selected: BusStop? = null

        composeTestRule.setContent {
            TrackrTheme {
                HorizontalRouteRail(
                    stops = stops,
                    buses = emptyList(),
                    selectedStop = stops[1],
                    selectedBusId = null,
                    scrollState = rememberScrollState(),
                    onSelectStop = { selected = it },
                    onSelectBus = {}
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("汉口路").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("人民广场").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("上海体育馆").assertIsDisplayed()

        composeTestRule.onNodeWithContentDescription("上海体育馆").performClick()

        assertEquals("上海体育馆", selected?.name)
        assertEquals(3, selected?.order)
    }

    @Test
    fun clickBusChip_followsBus() {
        var followed: LiveBus? = null
        val bus = LiveBus(
            busId = "bus_101",
            plateOrFleetNo = "沪A1234",
            order = 2,
            segmentProgress = 0.5f,
            wgsLat = 31.0,
            wgsLng = 121.0
        )

        composeTestRule.setContent {
            TrackrTheme {
                HorizontalRouteRail(
                    stops = stops,
                    buses = listOf(bus),
                    selectedStop = stops[1],
                    selectedBusId = null,
                    scrollState = rememberScrollState(),
                    onSelectStop = {},
                    onSelectBus = { followed = it }
                )
            }
        }

        // 车牌在窄车标里缩成 4 位
        composeTestRule.onNodeWithText("1234").performClick()

        assertEquals("bus_101", followed?.busId)
    }

    @Test
    fun inTransitBus_drawsPositionMarkerOnTrack() {
        // 有坐标、没到站：车真跑在两站之间，轨道上要有一个标位置的箭头
        val bus = LiveBus(
            busId = "bus_101",
            plateOrFleetNo = "沪A1234",
            order = 2,
            segmentProgress = 0.4f,
            wgsLat = 31.0,
            wgsLng = 121.0
        )

        composeTestRule.setContent {
            TrackrTheme {
                HorizontalRouteRail(
                    stops = stops,
                    buses = listOf(bus),
                    selectedStop = stops[1],
                    selectedBusId = null,
                    scrollState = rememberScrollState(),
                    onSelectStop = {},
                    onSelectBus = {}
                )
            }
        }

        composeTestRule.onNodeWithTag(HorizontalRailTags.BUS_MARKER).assertExists()
    }

    @Test
    fun arrivedBus_hasNoPositionMarker() {
        // 已到站的车贴在站上，节点本身就是位置，不再往轨道上打箭头
        val bus = LiveBus(
            busId = "bus_101",
            plateOrFleetNo = "沪A1234",
            order = 2,
            segmentProgress = 1f,
            isArrived = true,
            wgsLat = 31.0,
            wgsLng = 121.0
        )

        composeTestRule.setContent {
            TrackrTheme {
                HorizontalRouteRail(
                    stops = stops,
                    buses = listOf(bus),
                    selectedStop = stops[1],
                    selectedBusId = null,
                    scrollState = rememberScrollState(),
                    onSelectStop = {},
                    onSelectBus = {}
                )
            }
        }

        composeTestRule.onNodeWithTag(HorizontalRailTags.BUS_MARKER).assertDoesNotExist()
    }

    @Test
    fun busWithoutCoords_hasNoPositionMarker() {
        // 坐标缺失时上游一律给 segmentProgress = 1.0，画在中间等于编了个位置出来
        val bus = LiveBus(
            busId = "bus_101",
            plateOrFleetNo = "沪A1234",
            order = 2,
            segmentProgress = 0.5f
        )

        composeTestRule.setContent {
            TrackrTheme {
                HorizontalRouteRail(
                    stops = stops,
                    buses = listOf(bus),
                    selectedStop = stops[1],
                    selectedBusId = null,
                    scrollState = rememberScrollState(),
                    onSelectStop = {},
                    onSelectBus = {}
                )
            }
        }

        composeTestRule.onNodeWithTag(HorizontalRailTags.BUS_MARKER).assertDoesNotExist()
    }

    @Test
    fun emptyStops_rendersNothingAndDoesNotCrash() {        composeTestRule.setContent {
            TrackrTheme {
                HorizontalRouteRail(
                    stops = emptyList(),
                    buses = emptyList(),
                    selectedStop = null,
                    selectedBusId = null,
                    scrollState = rememberScrollState(),
                    onSelectStop = {},
                    onSelectBus = {}
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("汉口路").assertDoesNotExist()
    }

    @Test
    fun longStopName_getsFullHeightWithoutEllipsis() {
        val longName = "浦东国际机场T2航站楼"
        composeTestRule.setContent {
            TrackrTheme {
                HorizontalRouteRail(
                    stops = listOf(BusStop(stopId = "1", name = longName, order = 1)),
                    buses = emptyList(),
                    selectedStop = null,
                    selectedBusId = null,
                    scrollState = rememberScrollState(),
                    onSelectStop = {},
                    onSelectBus = {}
                )
            }
        }

        // 站名一个字一行，逐行读：字数全部渲染出来，最后一行没有省略号
        val vertical = longName.map { it.toString() }.joinToString("\n")
        val results = mutableListOf<TextLayoutResult>()
        composeTestRule.onNodeWithText(vertical, useUnmergedTree = true)
            .fetchSemanticsNode()
            .config.getOrNull(SemanticsActions.GetTextLayoutResult)
            ?.action
            ?.invoke(results)
            .let { }

        val layout = results.single()
        assertEquals(longName.length, layout.lineCount)
        assertFalse("站名高度被裁", layout.didOverflowHeight)
        assertFalse("站名被省略号截断", layout.isLineEllipsized(layout.lineCount - 1))
    }

    @Test
    fun bracketedStopName_drawsBracketsInsteadOfText() {
        // #23：整段还是一个 Text（拆成单字会被逐个截底），括号那两行换成占位空格，
        // 横版括号画在占位上；读屏仍读完整站名
        val name = "人民广场（武胜路）"
        composeTestRule.setContent {
            TrackrTheme {
                HorizontalRouteRail(
                    stops = listOf(BusStop(stopId = "1", name = name, order = 1)),
                    buses = emptyList(),
                    selectedStop = null,
                    selectedBusId = null,
                    scrollState = rememberScrollState(),
                    onSelectStop = {},
                    onSelectBus = {}
                )
            }
        }

        composeTestRule.onNodeWithContentDescription(name).assertIsDisplayed()
        // 括号不再是文字，位置留成全角空格
        composeTestRule.onNodeWithText("（", useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("）", useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithText(railVerticalNameText(name), useUnmergedTree = true).assertExists()
    }

    @Test
    fun rail_fillsFullWidthWithoutCard() {
        composeTestRule.setContent {
            TrackrTheme {
                HorizontalRouteRail(
                    stops = stops,
                    buses = emptyList(),
                    selectedStop = stops[1],
                    selectedBusId = null,
                    scrollState = rememberScrollState(),
                    onSelectStop = {},
                    onSelectBus = {}
                )
            }
        }

        // 没有卡片外壳：贴满整宽，左右不再留页面边距（轨道自己留 16dp）
        val bounds = composeTestRule.onNodeWithTag(HorizontalRailTags.ROOT).getUnclippedBoundsInRoot()
        assertEquals(360f, (bounds.right - bounds.left).value, 0.5f)
    }

    @Test
    fun railHeight_followsLongestStopName() {
        val short = listOf(BusStop(stopId = "1", name = "汉口路", order = 1))
        val long = listOf(BusStop(stopId = "2", name = "浦东国际机场T2航站楼", order = 1))

        assertEquals(3, railNameLines(short))
        assertEquals(11, railNameLines(long))

        val lineHeight = 14.dp
        assertEquals(
            horizontalRailHeight(short, lineHeight) + lineHeight * (11 - 3),
            horizontalRailHeight(long, lineHeight)
        )
    }

    @Test
    fun suspendedStop_isLabelledNotStopping() {
        val withSuspended = listOf(
            BusStop(stopId = "1", name = "大嵙码头", order = 1),
            BusStop(
                stopId = "2",
                name = "北门",
                order = 2,
                statusNote = BusStop.SUSPENDED_NOTE,
                isSuspended = true
            ),
            BusStop(stopId = "3", name = "双沪", order = 3)
        )

        composeTestRule.setContent {
            TrackrTheme {
                HorizontalRouteRail(
                    stops = withSuspended,
                    buses = emptyList(),
                    selectedStop = null,
                    selectedBusId = null,
                    scrollState = rememberScrollState(),
                    onSelectStop = {},
                    onSelectBus = {}
                )
            }
        }

        // 「暂时不停靠」单独标出来，不是笼统的「响应」
        composeTestRule.onNodeWithText("不停靠").assertIsDisplayed()
        composeTestRule.onNodeWithText("响应").assertDoesNotExist()
    }

    @Test
    fun conditionalStop_keepsResponsiveLabel() {
        val conditional = listOf(
            BusStop(stopId = "1", name = "北门", order = 1, statusNote = "响应式停靠")
        )

        composeTestRule.setContent {
            TrackrTheme {
                HorizontalRouteRail(
                    stops = conditional,
                    buses = emptyList(),
                    selectedStop = null,
                    selectedBusId = null,
                    scrollState = rememberScrollState(),
                    onSelectStop = {},
                    onSelectBus = {}
                )
            }
        }

        composeTestRule.onNodeWithText("响应").assertIsDisplayed()
        composeTestRule.onNodeWithText("不停靠").assertDoesNotExist()
    }

    @Test
    fun longMetroTransferName_staysSingleLineForMarqueeWithoutClipOrWrap() {
        val longMetro = MetroTransfer(name = "地铁2号线（8号线）", colorHex = "C65B12")
        val shortMetro = MetroTransfer(name = "地铁5号线", colorHex = "9B59B6")
        val withLongMetro = listOf(
            BusStop(stopId = "1", name = "广岭", order = 1, metroTransfers = listOf(longMetro)),
            BusStop(stopId = "2", name = "天井湖", order = 2, metroTransfers = listOf(shortMetro))
        )

        composeTestRule.setContent {
            TrackrTheme {
                HorizontalRouteRail(
                    stops = withLongMetro,
                    buses = emptyList(),
                    selectedStop = withLongMetro[0],
                    selectedBusId = null,
                    scrollState = rememberScrollState(),
                    onSelectStop = {},
                    onSelectBus = {}
                )
            }
        }

        // 长地铁线路名通过跑马灯完整排版在单行内，不再静态裁切或折行
        val longNode = composeTestRule.onNodeWithText("2号线（8号线）", useUnmergedTree = true)
            .fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        longNode.config.getOrNull(SemanticsActions.GetTextLayoutResult)
            ?.action
            ?.invoke(results)
            .let { }

        val layout = results.single()
        assertEquals(1, layout.lineCount)
        assertFalse("地铁线路名被省略号截断", layout.isLineEllipsized(0))
        assertFalse("地铁线路名纵向溢出裁切", layout.didOverflowHeight)
        // 验证跑马灯内层文字由 MarqueeModifierNode 以无限宽完整测量，且自然宽度 > 徽章最大宽度（触发滚动），
        // 同时外层徽章经 clip 后严格收束在单列上限（56dp - 6dp = 50dp）内不挤占邻站
        assertEquals(Constraints.Infinity, layout.layoutInput.constraints.maxWidth)
        val maxChipOuterPx = with(composeTestRule.density) { (HorizontalRailColumnWidth - 6.dp).toPx() }
        val visibleWidthPx = longNode.boundsInRoot.width
        val naturalWidthPx = layout.getLineRight(0) - layout.getLineLeft(0)
        assertTrue("地铁徽章可见宽($visibleWidthPx)不应超出列内上限($maxChipOuterPx)", visibleWidthPx <= maxChipOuterPx + 1f)
        assertTrue("长线名自然宽($naturalWidthPx)应大于徽章上限($maxChipOuterPx)以触发跑马灯", naturalWidthPx > maxChipOuterPx)

        // 短线名装得下，保持单行静态显示
        composeTestRule.onNodeWithText("5号线", useUnmergedTree = true).assertIsDisplayed()
    }
}
