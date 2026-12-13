package com.trackr.feature.route

import com.trackr.ui.screens.routeplan.collapseDragThreshold
import com.trackr.ui.screens.routeplan.maxDownwardPull
import com.trackr.ui.screens.routeplan.nextCollapsedState
import kotlin.test.Test
import kotlin.test.assertEquals

/** 底部方案面板：拖多远才收起 / 展开 */
class RouteSheetCollapseTest {

    private val threshold = 24f

    @Test
    fun dragDownPastThreshold_collapses() {
        assertEquals(true, nextCollapsedState(collapsed = false, dragged = 30f, threshold = threshold))
    }

    @Test
    fun dragUpPastThreshold_expands() {
        assertEquals(false, nextCollapsedState(collapsed = true, dragged = -30f, threshold = threshold))
    }

    @Test
    fun smallDrag_keepsCurrentState() {
        // 手滑一下不该把面板收走
        assertEquals(false, nextCollapsedState(collapsed = false, dragged = 10f, threshold = threshold))
        assertEquals(true, nextCollapsedState(collapsed = true, dragged = -10f, threshold = threshold))
    }

    @Test
    fun exactlyAtThreshold_countsAsCrossed() {
        // 用 > 判断：正好等于阈值算没动，避免临界点抖动
        assertEquals(false, nextCollapsedState(collapsed = false, dragged = threshold, threshold = threshold))
    }

    @Test
    fun quickFling_countsEvenWhenDragIsShort() {
        // 拖得短但甩得够快，也算有意的收起 / 展开
        assertEquals(
            true,
            nextCollapsedState(collapsed = false, dragged = 8f, threshold = threshold, velocity = 2000f)
        )
        assertEquals(
            false,
            nextCollapsedState(collapsed = true, dragged = -8f, threshold = threshold, velocity = -2000f)
        )
    }

    @Test
    fun slowShortDrag_keepsCurrentState() {
        assertEquals(
            false,
            nextCollapsedState(collapsed = false, dragged = 8f, threshold = threshold, velocity = 300f)
        )
    }

    @Test
    fun thresholdNeverDropsBelowTheMinimum() {
        // 正文很矮（还没量出来 = 0）时用下限，不能一碰就收
        assertEquals(64f, collapseDragThreshold(bodyHeightPx = 0, minThresholdPx = 64f))
        assertEquals(64f, collapseDragThreshold(bodyHeightPx = 100, minThresholdPx = 64f))
    }

    @Test
    fun thresholdGrowsWithBodyHeight() {
        // 正文 400px：要拖 100px（1/4）才收，比 64px 下限更严
        assertEquals(100f, collapseDragThreshold(bodyHeightPx = 400, minThresholdPx = 64f))
    }

    @Test
    fun maxDownwardPull_stopsAtCollapsedHeight() {
        // 正文 400px、收起后还要占 100px：最多只能往下拖 300px，再多就被屏幕吞掉了
        assertEquals(300f, maxDownwardPull(bodyHeightPx = 400, collapsedReservePx = 100f, collapsed = false))
    }

    @Test
    fun maxDownwardPull_isZeroWhenAlreadyCollapsed() {
        // 已经收起了就不要再往下拖，否则整块会被拉出屏幕
        assertEquals(0f, maxDownwardPull(bodyHeightPx = 400, collapsedReservePx = 100f, collapsed = true))
    }

    @Test
    fun maxDownwardPull_neverNegative() {
        // 正文比收起后的高度还矮：不许往下拖（不然「收起」反而变高）
        assertEquals(0f, maxDownwardPull(bodyHeightPx = 80, collapsedReservePx = 100f, collapsed = false))
    }
}
