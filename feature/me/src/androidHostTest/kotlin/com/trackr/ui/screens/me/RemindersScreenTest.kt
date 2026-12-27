package com.trackr.ui.screens.me

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.trackr.core.designsystem.theme.TrackrTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RemindersScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun banners_insertedAsync_stayBelowTopBarWithoutOverlap() {
        val stateHolder = mutableStateOf(
            RemindersUiState(
                notificationsEnabled = true,
                showExactAlarmBanner = false,
                reminders = emptyList()
            )
        )
        composeTestRule.setContent {
            TrackrTheme {
                RemindersScreen(state = stateHolder.value, onEvent = {})
            }
        }
        composeTestRule.waitForIdle()

        // 异步检测到通知权限与精确闹钟权限缺失：横幅插入到常驻 index 0 槽位，不顶进顶栏
        stateHolder.value = stateHolder.value.copy(
            notificationsEnabled = false,
            showExactAlarmBanner = true
        )
        composeTestRule.waitForIdle()

        val titleBounds = composeTestRule.onNodeWithText("定时").assertIsDisplayed().getUnclippedBoundsInRoot()
        val notifyBounds = composeTestRule.onNodeWithTag(RemindersTags.NOTIFY_PERMISSION_BANNER).assertIsDisplayed().getUnclippedBoundsInRoot()
        val alarmBounds = composeTestRule.onNodeWithTag(RemindersTags.EXACT_ALARM_BANNER).assertIsDisplayed().getUnclippedBoundsInRoot()

        assertTrue("通知权限横幅与顶栏重合: bannerTop=${notifyBounds.top}, titleBottom=${titleBounds.bottom}", notifyBounds.top >= titleBounds.bottom)
        assertTrue("精确闹钟横幅应在通知权限横幅下方", alarmBounds.top >= notifyBounds.bottom)
    }
}
