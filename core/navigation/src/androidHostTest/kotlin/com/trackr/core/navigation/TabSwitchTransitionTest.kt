package com.trackr.core.navigation

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * 真 NavDisplay 下切页签，必须认出是哪两个页签、并且方向跟着底栏顺序走。
 *
 * 这是回归测试：`contentKey` 是字符串 `"$key:${key::class}"` 而不是 NavKey，
 * 早先用 `as? NavKey` 判断，永远认不出页签（那段判断等于没写）。
 */
@RunWith(RobolectricTestRunner::class)
class TabSwitchTransitionTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    /** 记录每次转场：(from, to, 滑动方向) */
    private val transitions = mutableListOf<Triple<ScreenKey?, ScreenKey?, Int>>()

    private fun topKeyOf(scene: Scene<NavKey>): ScreenKey? {
        val contentKey = scene.entries.lastOrNull()?.contentKey as? String ?: return null
        return TopLevel.tabs.firstOrNull { it.toString() == contentKey.substringBefore(':') }
    }

    @Composable
    private fun Host(onReady: (Navigator) -> Unit) {
        val state = rememberNavigationState()
        val nav = remember(state) { Navigator(state) }
        SideEffect { onReady(nav) }
        NavDisplay(
            entries = state.toDecoratedEntries(startUnderneath = true) { key -> NavEntry(key) { Text("page") } },
            onBack = { nav.back() },
            transitionSpec = {
                val from = topKeyOf(initialState)
                val to = topKeyOf(targetState)
                transitions += Triple(from, to, TrackrTransitions.tabSlideDirection(from, to))
                TrackrTransitions.push.invoke(this)
            },
        )
    }

    @Test
    fun switchingTabs_slidesTowardsTheClickedTab() {
        var nav: Navigator? = null
        composeTestRule.setContent { Host { nav = it } }
        composeTestRule.waitForIdle()

        // 首页 → 定时（在右边）→ 设置（再往右）→ 定时（往左回）→ 首页（回到最左）
        composeTestRule.runOnUiThread { nav?.selectTab(ScreenKey.Reminders) }
        composeTestRule.waitForIdle()
        composeTestRule.runOnUiThread { nav?.selectTab(ScreenKey.More) }
        composeTestRule.waitForIdle()
        composeTestRule.runOnUiThread { nav?.selectTab(ScreenKey.Reminders) }
        composeTestRule.waitForIdle()
        composeTestRule.runOnUiThread { nav?.selectTab(ScreenKey.Home) }
        composeTestRule.waitForIdle()
        // 再往右翻回定时，验证来回切换对称
        composeTestRule.runOnUiThread { nav?.selectTab(ScreenKey.Reminders) }
        composeTestRule.waitForIdle()

        // 首次组合也会走一次转场（from == to），那不是切换，剔掉
        val real = transitions.filter { (from, to, _) -> from != to }
        println("TRANSITIONS: $real")
        assertTrue("页签切换必须被识别出来：$real", real.isNotEmpty())
        assertTrue(
            "定时 → 设置 应为 +1：$real",
            real.any { (from, to, dir) -> from == ScreenKey.Reminders && to == ScreenKey.More && dir == 1 }
        )
        assertTrue(
            "设置 → 定时 应为 -1：$real",
            real.any { (from, to, dir) -> from == ScreenKey.More && to == ScreenKey.Reminders && dir == -1 }
        )

        real.forEach { (from, to, direction) ->
            assertTrue("$from → $to 应该是页签切换", from in TopLevel.tabs && to in TopLevel.tabs)
            val expected = if (TopLevel.tabs.indexOf(to!!) > TopLevel.tabs.indexOf(from!!)) 1 else -1
            assertEquals("$from → $to 的滑动方向", expected, direction)
        }
    }

    /** 进子页不是页签切换（走进出栈滑动），不该被算成页签方向 */
    @Test
    fun enteringChildPage_isNotTabSlide() {
        val directions = mutableListOf<Int>()
        var nav: Navigator? = null
        composeTestRule.setContent {
            val state = rememberNavigationState()
            val navRef = remember(state) { Navigator(state) }
            SideEffect { nav = navRef }
            NavDisplay(
                entries = state.toDecoratedEntries(startUnderneath = true) { key -> NavEntry(key) { Text("p") } },
                onBack = { navRef.back() },
                transitionSpec = {
                    directions += TrackrTransitions.tabSlideDirection(
                        topKeyOf(initialState),
                        topKeyOf(targetState)
                    )
                    TrackrTransitions.push.invoke(this)
                },
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.runOnUiThread {
            nav?.open(ScreenKey.LineDetail(cityId = "034", lineId = "sh_71"))
        }
        composeTestRule.waitForIdle()

        println("CHILD DIRECTIONS: $directions")
        assertTrue("进线路详情不该被当成页签切换：$directions", directions.all { it == 0 })
    }

    /** 验证 tabMetadata 同时覆盖 push 与 pop 通道，供 PredictiveBackNavDisplay 识别双向页签切换 */
    @Test
    fun tabMetadata_containsBothPushAndPopTransitionSpecs() {
        assertTrue(TrackrTransitions.tabMetadata.containsKey(NavDisplay.TransitionKey.toString()))
        assertTrue(TrackrTransitions.tabMetadata.containsKey(NavDisplay.PopTransitionKey.toString()))
    }
}
