package com.trackr

import android.Manifest
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.trackr.app.TrackrRoot
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * 回归：从页签根页进入子页再返回，根页列表的滚动位置不能被改掉。
 *
 * 根页列表底部留白按 `LocalBottomBarHeight` 预留；以前进子页时底栏隐藏、高度被清成 0，
 * 还留在转场里的根页在同一帧变矮、滚动位置被夹紧，滑到底时整页内容会突然往下跳一截
 * （对应「点击进入其他界面，原有界面之前滑动的位置被刷新更改位置」）。
 */
@Config(qualifiers = "w411dp-h891dp")
@RunWith(RobolectricTestRunner::class)
class ScrollPositionStabilityTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUp() {
        shadowOf(ApplicationProvider.getApplicationContext<TrackrApp>()).grantPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.POST_NOTIFICATIONS
        )
        composeTestRule.setContent { TrackrRoot() }
        composeTestRule.waitForIdle()
    }

    private fun clickTab(label: String) {
        composeTestRule.onNode(
            hasText(label) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)
        ).performClick()
        composeTestRule.waitForIdle()
    }

    /** 当前可见滚动节点的 (滚动位置, 最大可滚动距离) */
    private fun scrollState(): Pair<Float, Float> {
        val node = composeTestRule.onAllNodes(hasScrollAction()).fetchSemanticsNodes().first()
        val range = node.config[SemanticsProperties.VerticalScrollAxisRange]
        return range.value() to range.maxValue()
    }

    private fun topOf(text: String): Float =
        composeTestRule.onAllNodes(hasText(text)).fetchSemanticsNodes().first().boundsInRoot.top

    @Test
    fun pushingChildPage_andComingBack_keepsScrolledPosition() {
        clickTab("设置")
        repeat(4) {
            composeTestRule.onNode(hasScrollAction()).performTouchInput {
                swipeUp(startY = bottom * 0.8f, endY = top + height * 0.2f)
            }
            composeTestRule.waitForIdle()
        }
        val (valueBefore, maxBefore) = scrollState()
        val topBefore = topOf("语音播报提醒")

        // 逐帧检查推入转场的前几帧：根页还在画面里，位置不能动
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onNodeWithText("关于乐追").performClick()
        repeat(4) {
            composeTestRule.mainClock.advanceTimeByFrame()
            val (value, max) = scrollState()
            assertEquals("推入转场中根页滚动位置不变", valueBefore, value)
            assertEquals("推入转场中根页最大滚动范围不变", maxBefore, max)
            assertEquals("推入转场中根页内容位置不变", topBefore, topOf("语音播报提醒"))
        }
        composeTestRule.mainClock.autoAdvance = true
        composeTestRule.waitForIdle()

        composeTestRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeTestRule.waitForIdle()
        val (valueBack, maxBack) = scrollState()
        assertEquals("返回后恢复原滚动位置", valueBefore, valueBack)
        assertEquals("返回后滚动范围不变", maxBefore, maxBack)
        assertEquals("返回后内容位置不变", topBefore, topOf("语音播报提醒"))
    }
}
