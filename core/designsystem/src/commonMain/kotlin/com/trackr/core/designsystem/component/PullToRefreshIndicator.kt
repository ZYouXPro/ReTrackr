package com.trackr.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.trackr.core.designsystem.coui.PullToRefreshDefaults
import com.trackr.core.designsystem.coui.PullToRefreshState

/**
 * 下拉刷新指示器（COUI 版）：与 [PullToRefreshDefaults.Indicator] 同一实现——
 * 圆形卡片底 + 强调色圆弧，随下拉进度从顶栏下方滑入并旋转，刷新中持续旋转。
 * 三处下拉刷新（首页 / 线路 / 站点）共用。
 */
@Composable
fun TrackrPullToRefreshIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier,
) {
    PullToRefreshDefaults.Indicator(
        state = state,
        isRefreshing = isRefreshing,
        modifier = modifier,
    )
}
