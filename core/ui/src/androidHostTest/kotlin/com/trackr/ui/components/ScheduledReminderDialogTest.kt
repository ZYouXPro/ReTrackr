package com.trackr.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.trackr.core.designsystem.theme.TrackrTheme
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowSystemClock

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScheduledReminderDialogTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun startTimeWheels_canBeScrolledDirectlyWithoutOpeningPopup() {
        var confirmedHour: Int? = null
        var confirmedMinute: Int? = null

        composeTestRule.setContent {
            TrackrTheme {
                ScheduledReminderDialog(
                    lineName = "325路",
                    endStopName = "科技园总站",
                    targetStopName = "白石洲",
                    onDismissRequest = {},
                    onConfirm = { hour, minute, _, _, _, _ ->
                        confirmedHour = hour
                        confirmedMinute = minute
                    }
                )
            }
        }

        // 打开新建定时提醒直接显示时 / 分滚轮，不再有二次确认弹窗
        composeTestRule.onNodeWithTag(ScheduledReminderDialogTags.START_HOUR_WHEEL).assertIsDisplayed()
        composeTestRule.onNodeWithTag(ScheduledReminderDialogTags.START_MINUTE_WHEEL).assertIsDisplayed()

        // 直接在小时滚轮上纵向拖动（向上滑增加小时）。
        // CouiWheelMotion 内部使用 Android Scroller（依赖系统 uptimeMillis），
        // Robolectric 下需同步推进 ShadowSystemClock 让吸附动画完成，避免 Espresso 判定 AppNotIdle。
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onNodeWithTag(ScheduledReminderDialogTags.START_HOUR_WHEEL).performTouchInput {
            swipe(
                start = Offset(centerX, bottom - 10f),
                end = Offset(centerX, top + 10f),
                durationMillis = 120
            )
        }
        repeat(4) {
            ShadowSystemClock.advanceBy(Duration.ofMillis(600))
            composeTestRule.mainClock.advanceTimeByFrame()
        }
        composeTestRule.mainClock.autoAdvance = true
        composeTestRule.waitForIdle()

        // 分钟滚轮通过无障碍步进设为 35 分
        composeTestRule.onNodeWithTag(ScheduledReminderDialogTags.START_MINUTE_WHEEL)
            .performSemanticsAction(SemanticsActions.SetProgress) { assertTrue(it(35f)) }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("保存提醒").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(confirmedHour)
        assertTrue("向上滑动小时滚轮应改变默认 8 时，实际=$confirmedHour", confirmedHour != 8)
        assertEquals(35, confirmedMinute)
    }

    @Test
    fun endTimeWheels_appearInlineWhenEnabled_andSubmitAdjustedValues() {
        var confirmedEndHour: Int? = null
        var confirmedEndMinute: Int? = null

        composeTestRule.setContent {
            TrackrTheme {
                ScheduledReminderDialog(
                    lineName = "325路",
                    endStopName = "科技园总站",
                    targetStopName = "白石洲",
                    onDismissRequest = {},
                    onConfirm = { _, _, _, _, endHour, endMinute ->
                        confirmedEndHour = endHour
                        confirmedEndMinute = endMinute
                    }
                )
            }
        }

        composeTestRule.onNodeWithText("到点自动开始追踪").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("到点自动结束").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag(ScheduledReminderDialogTags.END_HOUR_WHEEL)
            .performScrollTo()
            .assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.SetProgress) { assertTrue(it(10f)) }
        composeTestRule.onNodeWithTag(ScheduledReminderDialogTags.END_MINUTE_WHEEL)
            .performScrollTo()
            .assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.SetProgress) { assertTrue(it(45f)) }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("保存提醒").performClick()
        composeTestRule.waitForIdle()

        assertEquals(10, confirmedEndHour)
        assertEquals(45, confirmedEndMinute)
    }
}
