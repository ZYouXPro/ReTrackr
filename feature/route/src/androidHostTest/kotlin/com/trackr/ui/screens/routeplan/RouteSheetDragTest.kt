package com.trackr.ui.screens.routeplan

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.runtime.CompositionLocalProvider
import com.trackr.core.designsystem.theme.TrackrTheme
import com.trackr.ui.bottombar.LocalBottomBarRevealer
import com.trackr.core.model.AmapTransitSchemeResult
import com.trackr.core.model.CandidateLine
import com.trackr.core.model.TransitGroup
import com.trackr.core.model.TransitLeg
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 底部方案面板的拖动 —— 现在是**无极调节**：
 *
 * - 拖多少，面板就矮多少 / 高多少，不吸附到任何档位；
 * - 松手停在手指离开的高度；
 * - 再矮也留着「页签 + 一行摘要」，面板不会消失（用户报过的「拖一下直接没了」）；
 * - 再矮也不会沉到屏幕外。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xhdpi", sdk = [34])
class RouteSheetDragTest {

    @get:Rule
    val rule = createComposeRule()

    private val scheme = AmapTransitSchemeResult(
        title = "方案一",
        durationMinutes = 32,
        walkingMeters = 420,
        costYuan = "4.0",
        transferCount = 1,
        group = TransitGroup(id = "g1", name = "方案一")
    )

    /**
     * 换乘三次的方案：正文足够高，面板的「可拖区间」才够大。
     *
     * 只有一段的短方案，内容加起来才 223dp、最矮 201dp，能拖的只有 22dp——
     * 拿它测连续拖动会误判成「不跟手」。
     */
    private val longScheme = AmapTransitSchemeResult(
        title = "方案二",
        durationMinutes = 58,
        walkingMeters = 880,
        costYuan = "6.0",
        transferCount = 3,
        group = TransitGroup(
            id = "g2",
            name = "方案二",
            legs = (0 until 4).map { i ->
                TransitLeg(
                    legIndex = i,
                    fromStopName = "站$i",
                    toStopName = "站${i + 1}",
                    candidateLines = listOf(
                        CandidateLine(
                            cityId = "0755",
                            lineId = "amap_L$i",
                            lineName = "L$i",
                            fromStopOrder = 1,
                            toStopOrder = 5
                        )
                    ),
                    walkingDistanceMeters = if (i == 0) 0 else 90
                )
            }
        )
    )

    private fun setScreen(tab: AmapTransitSchemeResult = scheme) {
        val state = RoutePlanUiState(
            originText = "软件园",
            destText = "中山路",
            schemeTabs = listOf(SchemeTabUi("最快 · 少换乘", tab)),
            // 不画地图：Robolectric 里地图是 AndroidView，会把下面的手势挡掉
            canShowMap = false
        )
        rule.setContent {
            TrackrTheme(darkTheme = false) {
                RoutePlanScreen(state = state, onEvent = {}, modifier = Modifier.fillMaxSize())
            }
        }
    }

    private fun sheetHeightDp(): Float {
        val bounds = rule.onNodeWithTag("bottom_route_sheet").getUnclippedBoundsInRoot()
        return (bounds.bottom - bounds.top).value
    }

    /** 从把手上慢慢拖 [distancePx]（正数向下 = 变矮），松手 */
    private fun dragHandleBy(distancePx: Float) {
        rule.onNodeWithTag("bottom_route_sheet_handle").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + distancePx, durationMillis = 250)
        }
        rule.waitForIdle()
    }

    @Test
    fun dragDown_shrinksPanelByRoughlyTheDragDistance() {
        setScreen(longScheme)
        val before = sheetHeightDp()

        dragHandleBy(150f)

        val after = sheetHeightDp()
        val delta = before - after
        // 跟手：拖 150px（=75dp @xhdpi）就矮差不多这么多，允许一圈容差
        assertEquals("拖 150px 后只矮了 ${delta}dp", 75f, delta, 20f)
    }

    @Test
    fun anyIntermediateHeight_staysWhereItWasLeft() {
        setScreen()
        val before = sheetHeightDp()
        dragHandleBy(120f)
        val first = sheetHeightDp()
        rule.waitForIdle()

        // 松手后不再动（没有吸附动画把它拉回某个档位）
        assertEquals("松手后高度又变了，说明还在吸附", first, sheetHeightDp(), 0.5f)
        assertTrue("拖了却没变矮", first < before)
    }

    @Test
    fun dragDownToMinimum_keepsTabsAndSummary() {
        setScreen()
        // 往下拖到底：面板收成最矮，但页签和一行摘要都还在
        dragHandleBy(2000f)

        rule.onNodeWithTag("bottom_route_sheet").assertIsDisplayed()
        rule.onNodeWithTag("bottom_route_sheet_collapsed").assertIsDisplayed()
        rule.onNodeWithText("最快 · 少换乘 · 32 分钟").assertIsDisplayed()
        // 页签也还在（无极调节下最矮的高度里留着它）
        rule.onNodeWithTag("scheme_tab_0").assertIsDisplayed()
    }

    @Test
    fun dragDown_neverLeavesScreen() {
        setScreen()
        val screenBottom = rule.onNodeWithTag("bottom_route_sheet").getUnclippedBoundsInRoot().bottom

        rule.onNodeWithTag("bottom_route_sheet_handle").performTouchInput {
            down(center)
            moveBy(Offset(0f, 2000f))
        }
        rule.waitForIdle()

        val during = rule.onNodeWithTag("bottom_route_sheet").getUnclippedBoundsInRoot()
        val visible = screenBottom - during.top
        assertTrue("拖 2000px 后只剩 $visible 在屏幕上，面板被拉出屏幕了", visible.value > 60f)
        assertTrue("面板比之前还高，方向反了", visible.value < 891f)
    }

    @Test
    fun dragUp_growsBackAfterShrinking() {
        setScreen(longScheme)
        val before = sheetHeightDp()
        dragHandleBy(150f)
        val shrunk = sheetHeightDp()

        rule.onNodeWithTag("bottom_route_sheet_handle").performTouchInput {
            swipeUp(startY = centerY, endY = centerY - 150f, durationMillis = 250)
        }
        rule.waitForIdle()

        assertTrue("往上拖之后没有变回去", sheetHeightDp() > shrunk)
        assertEquals("变回的高度和原来差太多", before, sheetHeightDp(), 20f)
    }

    @Test
    fun summaryHiddenWhenFullyExpanded() {
        setScreen()
        // 全展开时摘要行不该在语义树里（透明又可点是无障碍隐患）
        rule.onNodeWithTag("bottom_route_sheet_collapsed").assertDoesNotExist()
    }

    @Test
    fun tapSummary_expandsToFull() {
        setScreen()
        dragHandleBy(2000f)
        rule.onNodeWithTag("bottom_route_sheet_collapsed").performClick()
        rule.waitForIdle()

        // 点摘要 = 拉到最高，摘要重新淡出
        rule.onNodeWithTag("bottom_route_sheet_collapsed").assertDoesNotExist()
        rule.onNodeWithText("开始追踪").assertIsDisplayed()
    }

    /**
     * 回归：正文滚动会把应用底栏藏起来（根布局的 nestedScroll 只管滚动），
     * 这时候**拖面板必须把底栏叫回来**——不然只能靠再滚回去才能看到底栏。
     *
     * 这里直接验证「拖面板会调用 revealer」这一环；底栏自己的显隐在 composeApp 的导航测试里。
     */
    @Test
    fun draggingSheet_asksToRevealBottomBar() {
        var revealed = 0
        val state = RoutePlanUiState(
            originText = "软件园",
            destText = "中山路",
            schemeTabs = listOf(SchemeTabUi("最快 · 少换乘", longScheme)),
            canShowMap = false
        )
        rule.setContent {
            TrackrTheme(darkTheme = false) {
                CompositionLocalProvider(LocalBottomBarRevealer provides { revealed++ }) {
                    RoutePlanScreen(state = state, onEvent = {}, modifier = Modifier.fillMaxSize())
                }
            }
        }
        rule.waitForIdle()

        dragHandleBy(120f)

        assertTrue("拖面板之后没有请求显示底栏，底栏会一直藏着", revealed > 0)
    }
}
