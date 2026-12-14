package com.trackr.core.navigation

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 转场选择：页签之间切换走淡入淡出，栈内进出走滑动。
 *
 * 这里只测「该不该按页签切换处理」这个判断——{@link TrackrTransitions.push} 本身要 Scene 才能跑，
 * 判断错了转场就一定错，判断对了剩下的只是选哪个 ContentTransform。
 */
class TrackrTransitionsTest {

    @Test
    fun tabToTab_isTabSwitch() {
        // 四个页签两两互切，都是淡入淡出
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
        // 从页签点进子页：这是「往里走」，要走滑动
        val line = ScreenKey.LineDetail(cityId = "034", lineId = "sh_71")
        assertFalse(TrackrTransitions.isTabSwitchBetween(ScreenKey.Home, line))
        assertFalse(TrackrTransitions.isTabSwitchBetween(ScreenKey.More, ScreenKey.AmapKey))
    }

    @Test
    fun childToTab_isNotTabSwitch() {
        // 从子页返回页签：这是「退出来」，也要滑动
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
        // 取不到 Key（Scene 里没有 entry，或 Key 不是 ScreenKey）时保守走滑动
        assertFalse(TrackrTransitions.isTabSwitchBetween(null, ScreenKey.Home))
        assertFalse(TrackrTransitions.isTabSwitchBetween(ScreenKey.Home, null))
    }
}
