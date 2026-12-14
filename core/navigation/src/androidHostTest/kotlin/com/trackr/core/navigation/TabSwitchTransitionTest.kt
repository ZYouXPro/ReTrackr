package com.trackr.core.navigation

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * 真实 NavDisplay 下切页签，转场必须走淡入淡出（[TrackrTransitions.isTabSwitch] 要能认出页签）。
 *
 * 这条是回归测试：`contentKey` 是字符串 `"$key:${key::class}"` 而不是 NavKey，
 * 早先用 `as? NavKey` 判断，永远认不出页签，页签切换一直在横向滑动。
 */
@RunWith(RobolectricTestRunner::class)
class TabSwitchTransitionTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val tabSwitches = mutableListOf<String>()

    @Composable
    private fun Host(onReady: (Navigator) -> Unit) {
        val state = rememberNavigationState()
        val nav = remember(state) { Navigator(state) }
        SideEffect { onReady(nav) }
        NavDisplay(
            entries = state.toDecoratedEntries(startUnderneath = true) { key -> NavEntry(key) { Text("page") } },
            onBack = { nav.back() },
            transitionSpec = {
                if (TrackrTransitions.run { isTabSwitch() }) {
                    tabSwitches += "${initialState.entries.lastOrNull()?.contentKey} -> " +
                        "${targetState.entries.lastOrNull()?.contentKey}"
                }
                TrackrTransitions.push.invoke(this)
            },
        )
    }

    @Test
    fun switchingTabs_isDetectedAsTabSwitch() {
        var nav: Navigator? = null
        composeTestRule.setContent { Host { nav = it } }
        composeTestRule.waitForIdle()

        composeTestRule.runOnUiThread { nav?.selectTab(ScreenKey.Reminders) }
        composeTestRule.waitForIdle()
        composeTestRule.runOnUiThread { nav?.selectTab(ScreenKey.More) }
        composeTestRule.waitForIdle()
        composeTestRule.runOnUiThread { nav?.selectTab(ScreenKey.Home) }
        composeTestRule.waitForIdle()

        println("TAB SWITCHES: $tabSwitches")
        assertTrue(
            "底栏切页签必须被识别成页签切换（否则会走横向滑动），实际识别到：$tabSwitches",
            tabSwitches.isNotEmpty()
        )
    }
    /** 进子页不是页签切换（要走横向滑动）；从页签点进线路详情就是这样 */
    @Test
    fun enteringChildPage_isNotTabSwitch() {
        val switches = mutableListOf<String>()
        var nav: Navigator? = null
        composeTestRule.setContent {
            val state = rememberNavigationState()
            val navRef = remember(state) { Navigator(state) }
            SideEffect { nav = navRef }
            NavDisplay(
                entries = state.toDecoratedEntries(startUnderneath = true) { key -> NavEntry(key) { Text("p") } },
                onBack = { navRef.back() },
                transitionSpec = {
                    if (TrackrTransitions.run { isTabSwitch() }) {
                        switches += "${'$'}{initialState.entries.lastOrNull()?.contentKey} -> " +
                            "${'$'}{targetState.entries.lastOrNull()?.contentKey}"
                    }
                    TrackrTransitions.push.invoke(this)
                },
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.runOnUiThread {
            nav?.open(ScreenKey.LineDetail(cityId = "034", lineId = "sh_71"))
        }
        composeTestRule.waitForIdle()

        println("CHILD SWITCHES: $switches")
        assertTrue("进线路详情不该被当成页签切换：$switches", switches.isEmpty())
    }
}
