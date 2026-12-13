package com.trackr.ui.screens.routeplan

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import com.trackr.core.designsystem.theme.TrackrTheme
import com.trackr.core.model.AmapTransitSchemeResult
import com.trackr.core.model.TransitGroup
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 底部方案面板的拖动：往下拖要收起，但**面板不能消失**——
 * 收起后留一行摘要（点一下能展开），这是用户报过的问题：「拖了一下直接消失了」。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xhdpi", sdk = [34])
class RouteSheetDragTest {

    @get:Rule
    val rule = createComposeRule()

    private val scheme = AmapTransitSchemeResult(
        title = "方案一",
        durationMinutes = 32,
        walkingMeters = 420,
        costYuan = "4.0",
        transferCount = 1,
        group = TransitGroup(id = "g1", name = "方案一")
    )

    private fun setScreen() {
        val state = RoutePlanUiState(
            originText = "软件园",
            destText = "中山路",
            schemeTabs = listOf(SchemeTabUi("最快 · 少换乘", scheme)),
            // 不画地图：Robolectric 里地图是 AndroidView，会把下面的手势挡掉
            canShowMap = false
        )
        rule.setContent {
            TrackrTheme(darkTheme = false) {
                RoutePlanScreen(state = state, onEvent = {}, modifier = Modifier.fillMaxSize())
            }
        }
    }

    private fun dragHandle(distancePx: Float) {
        rule.onNodeWithTag("bottom_route_sheet_handle").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + distancePx, durationMillis = 250)
        }
        rule.waitForIdle()
    }

    @Test
    fun dragDown_collapsesButKeepsSummaryRow() {
        setScreen()
        rule.onNodeWithTag("bottom_route_sheet_collapsed").assertDoesNotExist()

        dragHandle(500f)

        // 面板还在，只是收成一行摘要
        rule.onNodeWithTag("bottom_route_sheet").assertIsDisplayed()
        rule.onNodeWithTag("bottom_route_sheet_collapsed").assertIsDisplayed()
        // 摘要说的是当前方案：标签 + 时长
        rule.onNodeWithText("最快 · 少换乘 · 32 分钟").assertIsDisplayed()
    }

    @Test
    fun smallDrag_doesNotCollapse() {
        setScreen()
        // 手滑一下（不到阈值，也没甩起来）不该把面板收走
        dragHandle(60f)
        rule.onNodeWithTag("bottom_route_sheet_collapsed").assertDoesNotExist()
    }

    @Test
    fun quickFlickDown_collapsesEvenWhenShort() {
        setScreen()
        // 拖得短但甩得快，也算有意收起（速度方向不能搞反：往下甩是收起，不是展开）
        rule.onNodeWithTag("bottom_route_sheet_handle").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 100f, durationMillis = 60)
        }
        rule.waitForIdle()
        rule.onNodeWithTag("bottom_route_sheet_collapsed").assertIsDisplayed()
    }

    @Test
    fun tapSummary_expandsAgain() {
        setScreen()
        dragHandle(500f)
        rule.onNodeWithTag("bottom_route_sheet_collapsed").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("bottom_route_sheet_collapsed").assertDoesNotExist()
        rule.onNodeWithText("开始追踪").assertIsDisplayed()
    }
}
