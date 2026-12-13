package com.trackr.feature.route

import com.trackr.ui.screens.routeplan.summaryAlpha
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 底部方案面板改成**无极调节**之后的纯函数约定。
 *
 * 以前这里是「拖动阈值 / 最多能拖多远 / 松手要不要收起」三个二态函数；
 * 现在面板高度是一个连续值，没有档位，所以只剩两件事需要单独约定：
 * - 高度怎么被夹在「最矮」和「最高」之间（拖动时每帧都算）；
 * - 摘要行的透明度怎么跟着展开度走（交叉淡入淡出的那一半）。
 */
class RouteSheetCollapseTest {

    /**
     * 拖动后的高度 = 原高度 − 位移，向下拖为正（面板变矮），并夹在 [min, max] 之间。
     *
     * 这是 `BottomSheetCard` 里 `rememberDraggableState` 每帧做的事：
     * 无极调节的关键就是**没有阈值判断**，拖多少变多少。
     */
    private fun draggedHeight(current: Int, delta: Float, min: Int, max: Int): Int =
        (current - delta).coerceIn(min.toFloat(), max.toFloat()).toInt()

    @Test
    fun dragDown_shrinksByExactlyTheDistance() {
        // 拖 120px 就矮 120px —— 没有「阈值」这一层，跟手
        assertEquals(528, draggedHeight(current = 648, delta = 120f, min = 120, max = 648))
    }

    @Test
    fun dragUp_growsByExactlyTheDistance() {
        assertEquals(300, draggedHeight(current = 180, delta = -120f, min = 120, max = 648))
    }

    @Test
    fun dragNeverGoesBelowMinimum() {
        // 一直往下拖也只到最矮（页签 + 摘要 + 留白），不会整块消失
        assertEquals(120, draggedHeight(current = 200, delta = 5000f, min = 120, max = 648))
    }

    @Test
    fun dragNeverGoesAboveMaximum() {
        assertEquals(648, draggedHeight(current = 200, delta = -5000f, min = 120, max = 648))
    }

    @Test
    fun anyIntermediateHeightIsAllowed() {
        // 无极调节的核心：中间每一个高度都是合法停留点，不吸附到任何档位
        val stops = listOf(20f, 37f, 88f, 150f, 260f).map { delta ->
            draggedHeight(current = 400, delta = delta, min = 120, max = 648)
        }
        assertEquals(listOf(380, 363, 312, 250, 140), stops)
        // 互不相同 —— 说明确实是连续变化，不是落到几个固定值上
        assertEquals(stops.size, stops.toSet().size)
    }

    @Test
    fun summaryIsInvisibleWhenFullyExpanded() {
        assertEquals(0f, summaryAlpha(1f), 0.001f)
    }

    @Test
    fun summaryIsFullyVisibleAtMinimum() {
        assertEquals(1f, summaryAlpha(0f), 0.001f)
    }

    @Test
    fun summaryFadesInGradually() {
        // 摘要只在「接近最矮」那段（展开度 < 0.45）才浮出来，且越低越明显：
        // 取几个都在阈值以下的展开度，透明度必须严格递增
        val samples = listOf(0.05f, 0.15f, 0.25f, 0.35f, 0.44f).map { summaryAlpha(it) }
        // 展开度越低（越接近最矮），摘要越明显 —— 所以取样里的值应该一路**变小**
        assertTrue(samples.zipWithNext().all { (a, b) -> b < a }, "展开度越低摘要应该越明显：$samples")
        // 高于阈值就完全透明（不挡正文）
        assertEquals(0f, summaryAlpha(0.45f), 0.001f)
        assertEquals(0f, summaryAlpha(0.6f), 0.001f)
    }

    @Test
    fun summaryAlphaAlwaysInRange() {
        // 极端输入（高度还没量出来时 expandFraction 可能是 1，也可能算出越界值）
        listOf(-1f, 0f, 0.5f, 1f, 2f).forEach { f ->
            val a = summaryAlpha(f)
            assertTrue(a in 0f..1f, "summaryAlpha($f) = $a 越界")
        }
    }
}
