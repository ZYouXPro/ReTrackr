package com.trackr.core.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 转场选择：页签之间整页横滑（方向跟底栏顺序），栈内进出也横滑。
 *
 * 这里只测「该不该按页签切换处理」和「往哪边滑」这两个判断——
 * [TrackrTransitions.push] 本身要 Scene 才能跑，判断错了转场就一定错。
 */
class TrackrTransitionsTest {

    @Test
    fun tabToTab_isTabSwitch() {
        TopLevel.tabs.forEach { from ->
            TopLevel.tabs.forEach { to ->
                if (from != to) {
                    assertTrue(TrackrTransitions.isTabSwitchBetween(from, to), "$from → $to 应该按页签切换处理")
                }
            }
        }
    }

    @Test
    fun sameKey_isNotTabSwitch() {
        // 同一个 Key 不会触发转场；写全是为了这个判断本身自洽
        assertFalse(TrackrTransitions.isTabSwitchBetween(ScreenKey.Home, ScreenKey.Home))
    }

    @Test
    fun tabToChild_isNotTabSwitch() {
        // 从页签点进子页：不是页签切换（按进栈滑动）
        val line = ScreenKey.LineDetail(cityId = "034", lineId = "sh_71")
        assertFalse(TrackrTransitions.isTabSwitchBetween(ScreenKey.Home, line))
        assertFalse(TrackrTransitions.isTabSwitchBetween(ScreenKey.More, ScreenKey.AmapKey))
    }

    @Test
    fun childToTab_isNotTabSwitch() {
        // 从子页返回页签：也不是
        assertFalse(TrackrTransitions.isTabSwitchBetween(ScreenKey.AmapKey, ScreenKey.More))
        assertFalse(TrackrTransitions.isTabSwitchBetween(ScreenKey.About, ScreenKey.Home))
    }

    @Test
    fun childToChild_isNotTabSwitch() {
        assertFalse(
            TrackrTransitions.isTabSwitchBetween(
                ScreenKey.LineDetail(cityId = "034", lineId = "a"),
                ScreenKey.LineDetail(cityId = "034", lineId = "b")
            )
        )
    }

    @Test
    fun unknownKey_isNotTabSwitch() {
        // 取不到 Key（Scene 里没有 entry，或 Key 不是 ScreenKey）时保守处理
        assertFalse(TrackrTransitions.isTabSwitchBetween(null, ScreenKey.Home))
        assertFalse(TrackrTransitions.isTabSwitchBetween(ScreenKey.Home, null))
    }

    // ---- 滑动方向 ----

    @Test
    fun slideDirection_followsTabOrder() {
        // 点靠右的页签：新页从右边进来（+1）
        assertEquals(1, TrackrTransitions.tabSlideDirection(ScreenKey.Home, ScreenKey.Reminders))
        // 点靠左的页签：新页从左边进来（-1）
        assertEquals(-1, TrackrTransitions.tabSlideDirection(ScreenKey.Reminders, ScreenKey.Home))
        // 相邻页签也要对
        assertEquals(1, TrackrTransitions.tabSlideDirection(ScreenKey.Home, ScreenKey.More))
    }

    @Test
    fun slideDirection_isMirrored_whenReversing() {
        // 反过来切一定是反方向，这样「切过去再切回来」看着才是对称的
        val tabs = TopLevel.tabs
        for (i in tabs.indices) {
            for (j in tabs.indices) {
                if (i == j) continue
                val forward = TrackrTransitions.tabSlideDirection(tabs[i], tabs[j])
                val backward = TrackrTransitions.tabSlideDirection(tabs[j], tabs[i])
                assertEquals(-forward, backward, "${tabs[i]} ↔ ${tabs[j]} 方向应该相反")
            }
        }
    }

    @Test
    fun slideDirection_isZero_whenNotTabSwitch() {
        assertEquals(0, TrackrTransitions.tabSlideDirection(ScreenKey.Home, null))
        assertEquals(0, TrackrTransitions.tabSlideDirection(ScreenKey.Home, ScreenKey.Home))
        assertEquals(
            0,
            TrackrTransitions.tabSlideDirection(
                ScreenKey.Home,
                ScreenKey.LineDetail(cityId = "034", lineId = "sh_71")
            )
        )
    }
}
