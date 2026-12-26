package com.trackr.core.designsystem.coui

import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.trackr.core.designsystem.theme.TrackrTheme
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * 底部面板退场回调回归测试：
 * - 真机退场动画（animateExit = true）路径下，`onDone` / `dismissThen` 播完动画后只能执行提交回调，
 *   绝不能先调用 `onDismissRequest` 导致宿主提前清空 sheet 状态而丢弃提交；
 * - 退场期间重复点击应去重；
 * - 点击默认「关闭」时必须正常触发 `onDismissRequest`。
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ModalBottomSheetDismissTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun animatedDismissThen_runsOnlyCommitAfterExitDelay_andIgnoresDuplicateClicks() = runTest {
        val visible = mutableStateOf(true)
        val sheetState = SheetState(SheetValue.Expanded, visible)
        val coordinator = SheetDismissCoordinator(
            scope = this,
            sheetState = sheetState,
            animateExit = true,
            exitDelayMillis = SheetExitAnimationMillis,
        )
        val events = mutableListOf<String>()

        coordinator.dismissThen { events += "confirm" }
        // 退场期间重复点击应被忽略
        coordinator.dismissThen { events += "confirm_duplicate" }

        assertFalse("应立即将面板状态置为隐藏以播放退场动画", sheetState.isVisible)
        assertEquals(SheetValue.Hidden, sheetState.currentValue)
        assertEquals("动画未结束前不应提前回调", emptyList<String>(), events)

        advanceTimeBy(SheetExitAnimationMillis - 1)
        runCurrent()
        assertEquals(emptyList<String>(), events)

        advanceTimeBy(1)
        runCurrent()
        assertEquals(listOf("confirm"), events)
    }

    @Test
    fun modalBottomSheet_doneInvokesOnDoneWithoutDismiss_andCloseInvokesDismiss() {
        val events = mutableListOf<String>()

        composeTestRule.setContent {
            TrackrTheme {
                ModalBottomSheet(
                    onDismissRequest = { events += "dismiss" },
                    title = "选线路",
                    closeLabel = "关闭",
                    doneLabel = "完成",
                    onDone = { events += "done" },
                ) {
                    Text("线路列表")
                }
            }
        }

        composeTestRule.onNodeWithText("完成").performClick()
        assertEquals(listOf("done"), events)

        composeTestRule.onNodeWithText("关闭").performClick()
        assertEquals(listOf("done", "dismiss"), events)
    }
}
