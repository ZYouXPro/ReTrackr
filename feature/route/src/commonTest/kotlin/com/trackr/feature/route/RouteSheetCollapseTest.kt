package com.trackr.feature.route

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
}
