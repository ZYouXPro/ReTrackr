package com.trackr.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.trackr.core.designsystem.theme.TrackrTheme
import com.trackr.core.model.TransitCodeProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TransitCodeBottomSheetTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testTransitCodeBottomSheet_showsProvidersAndSelectsAlipay() {
        var selected: Pair<TransitCodeProvider, Boolean>? = null

        composeTestRule.setContent {
            TrackrTheme {
                TransitCodeBottomSheet(
                    onDismiss = {},
                    onSelectProvider = { provider, saveAsDefault -> selected = provider to saveAsDefault }
                )
            }
        }

        composeTestRule.onNodeWithText("支付宝乘车码").assertIsDisplayed()
        composeTestRule.onNodeWithText("云闪付乘车码").assertIsDisplayed()
        // 底部不再保留「记住选择」勾选框，默认渠道统一由右上角 More 子菜单设定
        composeTestRule.onNodeWithText("记住选择，下次直接打开").assertDoesNotExist()

        composeTestRule.mainClock.advanceTimeBy(1_000L)
        composeTestRule.waitForIdle()
        // Robolectric 里弹层在单独窗口，坐标点击偶尔落不到；直接触发选项卡的点击动作
        composeTestRule.onNodeWithText("支付宝乘车码").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()

        assertEquals(TransitCodeProvider.ALIPAY to false, selected)
    }

    @Test
    fun testTransitCodeBottomSheet_moreMenuTogglesShowButtonAndSelectsDefaultProviderSubmenu() {
        var showButton by mutableStateOf(true)
        var preferredProvider by mutableStateOf(TransitCodeProvider.ASK_ALWAYS)

        composeTestRule.setContent {
            TrackrTheme {
                TransitCodeBottomSheet(
                    onDismiss = {},
                    onSelectProvider = { _, _ -> },
                    showTransitCodeButton = showButton,
                    onShowTransitCodeButtonChange = { showButton = it },
                    preferredTransitCodeProvider = preferredProvider,
                    onPreferredTransitCodeProviderChange = { preferredProvider = it },
                )
            }
        }

        composeTestRule.mainClock.advanceTimeBy(1_000L)
        composeTestRule.waitForIdle()

        // 右上角为 More 按钮，不再是「完成」
        composeTestRule.onNodeWithText("完成").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("更多操作").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()

        // 一级菜单：显示乘车码按钮（勾选切换） + 默认乘车码（子菜单）
        composeTestRule.onNodeWithText("显示乘车码按钮").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertFalse(showButton)

        // 点击「默认乘车码」展开子菜单，显示支付宝和云闪付两项
        composeTestRule.onNodeWithText("默认乘车码").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("支付宝").assertIsDisplayed()
        composeTestRule.onNodeWithText("云闪付").assertIsDisplayed()

        composeTestRule.onNodeWithText("云闪付").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertEquals(TransitCodeProvider.UNIONPAY, preferredProvider)
    }
}
