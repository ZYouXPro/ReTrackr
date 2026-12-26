package com.trackr.ui.screens.routeedit

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.trackr.core.designsystem.theme.TrackrTheme
import com.trackr.core.model.BusLineDirection
import com.trackr.core.model.DataSourceType
import com.trackr.core.model.NearbyStop
import com.trackr.core.model.NearbyStopLineStatus
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * 新建多段路线页面回归测试：
 * 确认选站 -> 选线路点「完成」只发送 ConfirmLinePicker（不会先发 DismissSheet 清空选单），
 * 以及关闭按钮正常发送 DismissSheet。
 */
@RunWith(RobolectricTestRunner::class)
class RouteEditScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun linePicker_clickDone_dispatchesConfirmWithoutDismissingFirst() {
        val events = mutableListOf<RouteEditEvent>()
        val line1 = BusLineDirection(
            lineId = "L1",
            name = "1路",
            lineNo = "1",
            direction = 0,
            startStop = "火车站",
            endStop = "厦大",
            source = DataSourceType.CHELAILE,
        )
        val platform = NearbyStop(
            stopId = "st_1",
            name = "火车站南广场站",
            lines = listOf(
                NearbyStopLineStatus(
                    line = line1,
                    targetOrder = 1,
                    targetStopId = "st_1",
                    targetStopName = "火车站南广场站",
                )
            ),
        )
        val stateHolder = mutableStateOf(
            RouteEditUiState(
                legs = listOf(
                    DraftLeg(
                        key = "leg_0",
                        fromStop = DraftStop(stopId = "st_1", name = "火车站南广场站"),
                    )
                ),
                sheet = RouteEditSheet.LinePicker(
                    legIndex = 0,
                    stopName = "火车站南广场站",
                    isLoading = false,
                    platforms = listOf(platform),
                    platformLabels = listOf("往 厦大"),
                    selectedPlatformIndex = 0,
                    selectedLineIds = emptySet(),
                ),
            )
        )

        composeTestRule.setContent {
            TrackrTheme {
                RouteEditScreen(
                    state = stateHolder.value,
                    onEvent = { event ->
                        events += event
                        if (event is RouteEditEvent.ToggleCandidateLine) {
                            val cur = stateHolder.value.sheet as RouteEditSheet.LinePicker
                            val next = if (event.lineId in cur.selectedLineIds) {
                                cur.selectedLineIds - event.lineId
                            } else {
                                cur.selectedLineIds + event.lineId
                            }
                            stateHolder.value = stateHolder.value.copy(sheet = cur.copy(selectedLineIds = next))
                        }
                    },
                )
            }
        }

        // 勾选「1路」并点右上角「完成」
        composeTestRule.onNodeWithText("1路").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("完成").performClick()
        composeTestRule.waitForIdle()

        assertEquals(
            listOf<RouteEditEvent>(
                RouteEditEvent.ToggleCandidateLine("L1"),
                RouteEditEvent.ConfirmLinePicker,
            ),
            events,
        )

        // 点「关闭」应发出 DismissSheet
        composeTestRule.onNodeWithText("关闭").performClick()
        composeTestRule.waitForIdle()
        assertEquals(RouteEditEvent.DismissSheet, events.last())
    }

    @Test
    fun stopPicker_pickNearbyStop_dispatchesPickWithoutDismissingFirst() {
        val events = mutableListOf<RouteEditEvent>()
        val stop = NearbyStop(stopId = "st_1", name = "火车站南广场站")
        val state = RouteEditUiState(
            legs = listOf(DraftLeg(key = "leg_0")),
            sheet = RouteEditSheet.StopPicker(
                legIndex = 0,
                nearbyStops = listOf(stop),
            ),
        )

        composeTestRule.setContent {
            TrackrTheme {
                RouteEditScreen(state = state, onEvent = { events += it })
            }
        }

        composeTestRule.onNodeWithText("火车站南广场站").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        assertEquals(
            listOf<RouteEditEvent>(
                RouteEditEvent.PickBoardStop(0, DraftStop(stopId = "st_1", name = "火车站南广场站"))
            ),
            events,
        )
        // 验证页面上仍可找到「选线路」按钮节点
        composeTestRule.onNodeWithTag("btn_pick_lines_0").assertExists()
    }
}
