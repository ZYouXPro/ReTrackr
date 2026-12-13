package com.trackr.ui.screens.routeplan

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import com.trackr.ui.bottombar.LocalBottomBarHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.trackr.core.designsystem.resources.Res
import com.trackr.core.designsystem.resources.ic_arrow_drop_down
import com.trackr.feature.route.resources.Res as RouteRes
import com.trackr.feature.route.resources.route_minutes
import com.trackr.feature.route.resources.route_plan_empty
import com.trackr.feature.route.resources.route_plan_loading
import com.trackr.feature.route.resources.route_plan_retry
import com.trackr.ui.screens.routeplan.dialog.SaveFavoriteDialog
import com.trackr.ui.screens.routeplan.map.NoMapBackground
import com.trackr.ui.screens.routeplan.map.RouteMap
import com.trackr.ui.screens.routeplan.panel.SchemePanel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * 路线规划页（无状态）：全屏地图（没 Android Key / 平台没地图时只留底色）+ 顶部搜索岛 + 底部方案面板。
 * 状态全在 [state]，操作全走 [onEvent]；Snackbar 由 Route 管（[snackbarHostState]）。
 */
@Composable
fun RoutePlanScreen(
    state: RoutePlanUiState,
    onEvent: (RoutePlanEvent) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    val scope = rememberCoroutineScope()
    // 底部方案面板的实时高度：地图上的「回到定位」按钮贴着它的上沿一起上下移动
    val sheetHeight = remember { mutableStateOf(0.dp) }

    // 返回键先收起提示：先终点、再起点（和原来一样）
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = state.tipsField != null,
        onBackCompleted = { onEvent(RoutePlanEvent.DismissTips) }
    )

    // 方案详情的 HorizontalPager 和标签联动；选中的方案以停稳的那页为准
    val tabs by rememberUpdatedState(state.schemeTabs)
    val pagerState = rememberPagerState(initialPage = state.selectedTab) { tabs.size }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { onEvent(RoutePlanEvent.SelectScheme(it)) }
    }
    // 新的规划结果回到第一个方案；配置变更（同一份结果）时保持当前选择
    var handledTabs by remember { mutableStateOf(state.schemeTabs) }
    LaunchedEffect(state.schemeTabs) {
        if (state.schemeTabs !== handledTabs) {
            handledTabs = state.schemeTabs
            if (state.schemeTabs.isNotEmpty()) pagerState.scrollToPage(0)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (state.canShowMap) {
            RouteMap(
                state = state.map,
                modifier = Modifier.fillMaxSize(),
                bottomInset = { sheetHeight.value }
            )
        } else {
            NoMapBackground()
        }

        SearchConsole(
            originText = state.originText,
            destText = state.destText,
            tipsField = state.tipsField,
            tips = state.tips,
            onEvent = onEvent,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(top = 10.dp, start = 16.dp, end = 16.dp)
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
        ) {
            SnackbarHost(hostState = snackbarHostState, modifier = Modifier.fillMaxWidth())
            BottomSheetCard(
                state = state,
                pagerState = pagerState,
                onEvent = onEvent,
                onSelectTab = { index -> scope.launch { pagerState.animateScrollToPage(index) } },
                onHeightChanged = { height -> sheetHeight.value = height }
            )
        }
    }

    val saveScheme = state.currentScheme
    if (state.showSaveDialog && saveScheme != null) {
        SaveFavoriteDialog(
            scheme = saveScheme,
            favoriteGroups = state.favoriteGroups,
            onDismiss = { onEvent(RoutePlanEvent.DismissSaveDialog) },
            onConfirmSave = { groupId, name -> onEvent(RoutePlanEvent.ConfirmSave(groupId, name)) },
            onCreateNewGroup = { onEvent(RoutePlanEvent.CreateGroup(it)) }
        )
    }
}

/** 底部方案面板：规划中 / 出错 / 方案 / 引导 四种 */
@Composable
private fun BottomSheetCard(
    state: RoutePlanUiState,
    pagerState: PagerState,
    onEvent: (RoutePlanEvent) -> Unit,
    onSelectTab: (Int) -> Unit,
    onHeightChanged: (Dp) -> Unit = {}
) {
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    // 面板能不能拖：把手原来只是画了一根横条，没有任何手势，用户拖它当然不动。
    // 往下拖收起（露出地图），往上拖再展开。
    var collapsed by rememberSaveable { mutableStateOf(false) }
    // 手指拖出来的位移（px，向下为正）。拖的过程中面板整体跟着手指走，
    // 只靠松手后的折叠动画的话，手感就是「拖了一下突然没了」。
    val pull = remember { Animatable(0f) }
    // 正文有多高：收起阈值按它算，正文越长越不容易被手滑收走
    var bodyHeight by remember { mutableIntStateOf(0) }
    val collapseThreshold = collapseDragThreshold(
        bodyHeightPx = bodyHeight,
        minThresholdPx = with(density) { MinCollapseDrag.toPx() }
    )
    // 收起后还要占的高度（摘要行 + 底部留白）。往下最多只能拖这么多：
    // 再往下整块面板就被屏幕底边吞掉了，看起来就是「拉下去关掉了」。
    val collapsedReservePx = with(density) {
        (CollapsedRowMinHeight + navBarPadding + LocalBottomBarHeight.current + 4.dp).toPx()
    }
    val maxPull = maxDownwardPull(
        bodyHeightPx = bodyHeight,
        collapsedReservePx = collapsedReservePx,
        collapsed = collapsed
    )
    // 把手和收起后的摘要行共用一套拖动：摘要行上往上拖也能展开，不用非得点
    val dragState = rememberDraggableState { delta ->
        scope.launch { pull.snapTo(pull.value + delta) }
    }
    val dragModifier = Modifier.draggable(
        orientation = Orientation.Vertical,
        state = dragState,
        // 松手：拖够了就收/展，没拖够弹回去
        onDragStopped = { velocity ->
            collapsed = nextCollapsedState(collapsed, pull.value, collapseThreshold, velocity)
            pull.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
        }
    )
    Card(
        modifier = Modifier
            .fillMaxWidth()
            // 往下拖时面板跟着手指往下沉（露出后面的地图），但**停在收起高度为止**，
            // 不会一路沉到屏幕外面；往上拖不跟着走（不然底下会露一条空）。
            .graphicsLayer { translationY = pull.value.coerceIn(0f, maxPull) }
            .shadow(elevation = 16.dp, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            // 在 animateContentSize 外面：拿到的是动画中的高度，「回到定位」按钮才能跟着一起滑
            .onSizeChanged { onHeightChanged(with(density) { it.height.toDp() }) }
            .animateContentSize()
            .testTag("bottom_route_sheet"),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 整条 28dp 高的头部都能拖（只画 4dp 的横条，但触摸区要够大）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .then(dragModifier)
                    .testTag("bottom_route_sheet_handle"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp, 4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            }

            AnimatedVisibility(visible = !collapsed) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged { bodyHeight = it.height }
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = 2.dp,
                            bottom = navBarPadding + LocalBottomBarHeight.current + 12.dp
                        )
                ) {
                    PlanPanelBody(
                        state = state,
                        pagerState = pagerState,
                        onEvent = onEvent,
                        onSelectTab = onSelectTab
                    )
                }
            }

            // 收起后不能只剩一根 4dp 的横条 —— 那样看起来就是「面板没了」，
            // 留一行摘要：既看得出面板还在，点一下就能展开。
            AnimatedVisibility(visible = collapsed) {
                CollapsedSummaryRow(
                    state = state,
                    navBarPadding = navBarPadding,
                    dragModifier = dragModifier,
                    onClick = { collapsed = false }
                )
            }
        }
    }
}

/** 收起后的一行摘要：现在是什么方案 / 在规划 / 出错了，点一下或往上拖都能展开 */
@Composable
private fun CollapsedSummaryRow(
    state: RoutePlanUiState,
    navBarPadding: Dp,
    dragModifier: Modifier,
    onClick: () -> Unit
) {
    val tab = state.schemeTabs.getOrNull(state.selectedTab)
    val text = when {
        state.isPlanning -> stringResource(RouteRes.string.route_plan_loading)
        tab != null -> tab.label + " · " +
            stringResource(RouteRes.string.route_minutes, tab.scheme.durationMinutes)
        state.planError != null -> state.planError
        else -> stringResource(RouteRes.string.route_plan_empty)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // 和展开时的正文同一份底部留白：面板收起后也得站在系统导航栏和底部标签栏上面
            .padding(
                start = 16.dp,
                end = 12.dp,
                bottom = navBarPadding + LocalBottomBarHeight.current + 4.dp
            )
            .heightIn(min = CollapsedRowMinHeight)
            .clickable(onClick = onClick)
            .then(dragModifier)
            .testTag("bottom_route_sheet_collapsed"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        // 箭头朝上：暗示「往上展开」
        Icon(
            imageVector = vectorResource(Res.drawable.ic_arrow_drop_down),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .size(24.dp)
                .rotate(180f)
        )
    }
}

/** 面板正文：规划中 / 出错 / 方案 / 引导 四种 */
@Composable
private fun PlanPanelBody(
    state: RoutePlanUiState,
    pagerState: PagerState,
    onEvent: (RoutePlanEvent) -> Unit,
    onSelectTab: (Int) -> Unit
) {
    when {
        state.isPlanning -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(RouteRes.string.route_plan_loading),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        state.planError != null -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = state.planError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("route_plan_error")
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = { onEvent(RoutePlanEvent.Retry) }) {
                    Text(stringResource(RouteRes.string.route_plan_retry))
                }
            }
        }

        state.schemeTabs.isNotEmpty() -> {
            SchemePanel(
                tabs = state.schemeTabs,
                pagerState = pagerState,
                trackingSession = state.trackingSession,
                onSelectScheme = onSelectTab,
                onLineClick = { onEvent(RoutePlanEvent.OpenLine(it)) },
                onSaveFavorite = { onEvent(RoutePlanEvent.OpenSaveDialog) },
                onStartTracking = { onEvent(RoutePlanEvent.StartTracking(it)) },
                onConfirmBoarded = { onEvent(RoutePlanEvent.ConfirmBoarded) },
                onStopTracking = { onEvent(RoutePlanEvent.StopTracking) }
            )
        }

        else -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(RouteRes.string.route_plan_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { onEvent(RoutePlanEvent.CreateCustomRoute) },
                    modifier = Modifier.testTag("btn_route_plan_create_custom")
                ) {
                    Text("自建多段路线")
                }
            }
        }
    }
}

/** 收起面板至少得拖这么远（px 下限）：手滑一下不该把面板收走 */
private val MinCollapseDrag = 64.dp

/** 收起后那行摘要的最小高度（不含底部留白） */
private val CollapsedRowMinHeight = 48.dp

/** 收起阈值还要占正文高度的这个比例：正文越长，越要拖得更多 */
private const val CollapseDragFraction = 0.25f

/** 甩得比这个快（px/s）就当成有意的收起/展开，不再看拖了多远 */
private const val CollapseFlingVelocity = 1200f

/**
 * 收起阈值：正文高度的 1/4，但不低于 [minThresholdPx]。
 *
 * @param bodyHeightPx 面板正文（不含把手）的高度；还没量出来时传 0
 */
internal fun collapseDragThreshold(bodyHeightPx: Int, minThresholdPx: Float): Float =
    maxOf(minThresholdPx, bodyHeightPx * CollapseDragFraction)

/**
 * 面板最多能往下拖多远（px）。
 *
 * 拖动时面板跟着手指走，但整块沉到屏幕外面就变成「拉下去关掉了」，
 * 所以只允许沉到「收起后的高度」为止：正文减掉收起后仍要占的 [collapsedReservePx]。
 * 已经收起时不再允许继续往下拖。
 *
 * @param bodyHeightPx 展开时正文（不含把手）的高度；还没量出来时传 0
 * @param collapsedReservePx 收起后摘要行 + 底部留白的高度
 */
internal fun maxDownwardPull(
    bodyHeightPx: Int,
    collapsedReservePx: Float,
    collapsed: Boolean
): Float = if (collapsed) 0f else (bodyHeightPx - collapsedReservePx).coerceAtLeast(0f)

/**
 * 松手后底部面板该不该收起。
 *
 * 往下拖过 [threshold] 就收起（露出地图），往上拖过同样的距离就展开；
 * 拖得不够就保持原状——用户可能只是手滑了一下，不该把面板收走。
 * 拖得短但甩得快（[velocity] 超过 [CollapseFlingVelocity]）也算数。
 *
 * @param dragged 这次拖动的累计位移（px，向下为正）
 * @param velocity 松手时的速度（px/s，向下为正）
 */
internal fun nextCollapsedState(
    collapsed: Boolean,
    dragged: Float,
    threshold: Float,
    velocity: Float = 0f
): Boolean = when {
    dragged > threshold -> true
    dragged < -threshold -> false
    velocity > CollapseFlingVelocity -> true
    velocity < -CollapseFlingVelocity -> false
    else -> collapsed
}
