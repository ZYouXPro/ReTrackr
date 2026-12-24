package com.trackr.ui.screens.routeplan

import androidx.compose.animation.AnimatedVisibility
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
import com.trackr.core.designsystem.coui.Button
import com.trackr.core.designsystem.coui.Card
import com.trackr.core.designsystem.coui.CardDefaults
import com.trackr.core.designsystem.coui.CircularProgressIndicator
import com.trackr.core.designsystem.coui.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.trackr.core.designsystem.coui.OutlinedButton
import com.trackr.core.designsystem.coui.SnackbarHost
import com.trackr.core.designsystem.coui.SnackbarHostState
import androidx.compose.material3.Text
import com.trackr.ui.bottombar.LocalBottomBarHeight
import com.trackr.ui.bottombar.LocalBottomBarRevealer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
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
import com.trackr.core.domain.math.RouteProjectionMath
import com.trackr.core.model.AmapBusStopItem
import com.trackr.core.model.GeoPoint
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.draw.alpha
import com.trackr.ui.screens.routeplan.panel.SchemeTabs
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import kotlin.time.Clock
import androidx.compose.runtime.withFrameNanos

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

    val density = LocalDensity.current
    val hasPanel = state.isPlanning || state.planError != null || state.schemeTabs.isNotEmpty()
    val selectedStop = state.selectedBusStop.takeIf { !hasPanel }

    Box(modifier = modifier.fillMaxSize()) {
        if (state.canShowMap) {
            RouteMap(
                state = state.map,
                modifier = Modifier.fillMaxSize(),
                bottomInset = { sheetHeight.value },
                onCameraIdle = { center, zoom -> onEvent(RoutePlanEvent.MapCameraIdle(center, zoom)) },
                onBusStopClick = { stop -> onEvent(RoutePlanEvent.SelectMapBusStop(stop)) }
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
            if (selectedStop != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged { sheetHeight.value = with(density) { it.height.toDp() } }
                ) {
                    SelectedBusStopCard(
                        stop = selectedStop,
                        myLocation = state.map.myLocation,
                        onDismiss = { onEvent(RoutePlanEvent.DismissMapBusStop) },
                        onSetOrigin = { onEvent(RoutePlanEvent.SetBusStopAsOrigin(selectedStop)) },
                        onSetDest = { onEvent(RoutePlanEvent.SetBusStopAsDest(selectedStop)) }
                    )
                }
            } else {
                BottomSheetCard(
                    state = state,
                    pagerState = pagerState,
                    onEvent = onEvent,
                    onSelectTab = { index -> scope.launch { pagerState.animateScrollToPage(index) } },
                    onHeightChanged = { height -> sheetHeight.value = height }
                )
            }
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

/**
 * 底部方案面板：规划中 / 出错 / 方案 / 引导 四种。
 *
 * **无极调节**：面板高度是一个连续值 [heightPx]，手指拖多少就变多少，松手停在哪儿就是哪儿，不吸附到档位。
 * - 最高 = 屏幕可用高度的 [MaxPanelHeightFraction]（和系统底部弹层一个量级，不会顶掉搜索岛）；
 * - 最矮 = 把手 + 页签头部 + 摘要行 + 底部留白，再矮就看不出这个面板是什么了；
 * - 中间任何高度都行：正文在滚动区里，压矮了靠滚动看，不会被裁；
 * - 摘要行只在接近最矮时浮出来（[summaryAlpha]），全展开时是透明的，不挡正文。
 */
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
    // 拖面板 / 收起面板时把应用底栏叫回来。
    // 底栏本来只由滚动手势控制：正文区滚动会把它藏起来（根布局的 nestedScroll），
    // 但**改变面板高度不是滚动**，不主动叫它就一直不回来——用户看到的现象就是
    // 「划了内容底栏没了，把面板一收它还是不回来」。
    val revealBottomBar = LocalBottomBarRevealer.current

    // 各段的实测高度（都是自然短内容，受约束也量得准）
    var handlePx by remember { mutableIntStateOf(0) }
    var headerPx by remember { mutableIntStateOf(0) }
    var summaryPx by remember { mutableIntStateOf(0) }
    // 滚动区里内容的**自然高度**（含它自己的底部留白）：决定「全展开」有多高
    var contentPx by remember { mutableIntStateOf(0) }
    val bottomPx = with(density) { (navBarPadding + LocalBottomBarHeight.current).toPx() }.toInt()

    // 当前高度（px）；0 = 还没量出来
    var heightPx by remember { mutableIntStateOf(0) }
    // 最高高度：由外层 BoxWithConstraints 给出可用高度
    var maxHeightPx by remember { mutableIntStateOf(0) }

    // 最矮：把手 + 页签头部 + 摘要行（摘要自带底部留白）
    val minHeightPx = (handlePx + headerPx + summaryPx).coerceAtLeast(1)
    // 最高：内容自然高度，但不超过屏幕可用高度的 MaxPanelHeightFraction
    val upperPx = (handlePx + headerPx + contentPx)
        .coerceAtMost(maxHeightPx.takeIf { it > 0 } ?: Int.MAX_VALUE)
        .coerceAtLeast(minHeightPx)
    val ready = handlePx > 0 && headerPx > 0 && summaryPx > 0 && contentPx > 0 && maxHeightPx > 0

    // 「想把面板顶到最高」的请求：新结果到达 / 用户点摘要时置位。
    // 不能直接写 heightPx = upperPx —— 新方案到的那一帧，正文还没量出新高度，
    // upperPx 还是旧方案的（常常更小）。所以先记下这个意图，等高度量准了再执行。
    var expandRequest by remember { mutableStateOf(0) }

    // 第一次量出来时默认全展开；之后只在「有展开请求」时顶到最高，
    // 用户手动停在别的高度就不打扰。
    LaunchedEffect(ready, upperPx, minHeightPx, expandRequest) {
        if (!ready) return@LaunchedEffect
        heightPx = when {
            heightPx == 0 -> upperPx
            expandRequest > 0 -> upperPx
            heightPx >= upperPx - 2 -> upperPx
            else -> heightPx.coerceIn(minHeightPx, upperPx)
        }
    }

    // 搜索出结果（换了新的方案列表）时，面板重新完全展开：
    // 用户刚点了搜索，注意力就在结果上，这时候面板还缩在下面等于没结果。
    // 用「方案列表的实例」判断新结果——同一个列表重排（轮询刷新）不该把面板弹回去。
    val resultTabs = state.schemeTabs
    var lastTabs by remember { mutableStateOf<List<SchemeTabUi>?>(null) }
    LaunchedEffect(resultTabs) {
        if (resultTabs.isEmpty()) {
            lastTabs = resultTabs
            return@LaunchedEffect
        }
        if (resultTabs !== lastTabs) {
            lastTabs = resultTabs
            // 置位后由上面那个 LaunchedEffect 在高度量准时执行，不在这里抢时序
            expandRequest++
            revealBottomBar()
        }
    }

    val dragState = rememberDraggableState { delta ->
        // 手指往下 delta > 0 = 面板变矮。拖多少变多少，松手就地停住，**不做任何吸附**
        if (heightPx > 0) {
            val next = (heightPx - delta).coerceIn(minHeightPx.toFloat(), upperPx.toFloat()).toInt()
            if (next != heightPx) {
                heightPx = next
                // 一动面板就把底栏叫回来：拖的时候底栏可能正被正文滚动藏起来
                revealBottomBar()
            }
        }
    }
    val dragModifier = Modifier.draggable(
        orientation = Orientation.Vertical,
        state = dragState
    )

    val expandFraction = if (upperPx > minHeightPx) {
        ((heightPx - minHeightPx).toFloat() / (upperPx - minHeightPx)).coerceIn(0f, 1f)
    } else {
        1f
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        // 屏幕可用高度只作为「上限的上限」：内容短时面板就该贴着内容，不留一大片空白
        val availablePx = with(density) { maxHeight.toPx() }.toInt()
        val targetMax = (availablePx * MaxPanelHeightFraction).toInt()
        if (targetMax != maxHeightPx) maxHeightPx = targetMax

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 16.dp, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                // 在高度变化外面：拿到的是拖动中的实时高度，「回到定位」按钮才能跟着一起滑
                .onSizeChanged { onHeightChanged(with(density) { it.height.toDp() }) }
                .testTag("bottom_route_sheet"),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (heightPx > 0) Modifier.height(with(density) { heightPx.toDp() }) else Modifier
                    )
            ) {
                // 整条 28dp 高的头部都能拖（只画 4dp 的横条，但触摸区要够大）
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(SheetHandleHeight)
                        .onSizeChanged { handlePx = it.height }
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

                // 页签头部：常驻。拖到最矮也留着，用户还看得出选的是哪个方案、走多久
                Box(modifier = Modifier.onSizeChanged { headerPx = it.height }) {
                    PlanHeader(state = state, pagerState = pagerState, onSelectTab = onSelectTab)
                }

                // 摘要行该不该露面：接近最矮时才出现。全展开时它不进语义树、也不接收点击——
                // 一个看不见却能点的行是无障碍隐患（读屏会念出来）。
                val summaryVisible = summaryAlpha(expandFraction) >= SummaryVisibleThreshold

                // 正文：占剩下的空间，内部可滚。压矮了不会裁字，往上滑就能看全
                Box(modifier = Modifier.weight(1f)) {
                    // 隐形测量：摘要行的高度决定「最矮能到多高」，它自己不显示、不发语义
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .alpha(0f)
                            .clearAndSetSemantics { }
                    ) {
                        CollapsedSummaryRow(
                            state = state,
                            navBarPadding = navBarPadding,
                            dragModifier = Modifier,
                            onClick = {},
                            modifier = Modifier.onSizeChanged { summaryPx = it.height }
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            // 摘要行出现时，正文给它让出这一段高度：两者不叠在一起
                            // （叠着的话最矮时摘要会压住「收藏 / 开始追踪」，字糊成一团）
                            .padding(bottom = if (summaryVisible) with(density) { summaryPx.toDp() } else 0.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        // 这一层在滚动区内部：高度不受限，量到的就是内容的自然高度
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onSizeChanged { contentPx = it.height }
                                .padding(horizontal = 16.dp)
                        ) {
                            PlanPanelBody(
                                state = state,
                                pagerState = pagerState,
                                onEvent = onEvent,
                                onSelectTab = onSelectTab
                            )
                            // 展开时按钮不贴着导航栏
                            Spacer(modifier = Modifier.height(navBarPadding + LocalBottomBarHeight.current + 12.dp))
                        }
                    }

                    // 摘要行：贴在底边，占的是正文刚让出来的那段高度
                    if (summaryVisible) {
                        CollapsedSummaryRow(
                            state = state,
                            navBarPadding = navBarPadding,
                            dragModifier = dragModifier,
                            onClick = {
                                expandRequest++
                                revealBottomBar()
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .alpha(summaryAlpha(expandFraction))
                                .onSizeChanged { summaryPx = it.height }
                        )
                    }
                }
            }
        }
    }
}

/**
 * 常驻头部：方案页签 + 当前方案的「出发 · 到」+ 一句摘要。
 *
 * 这是无极调节下唯一**永远可见**的内容——面板被拖到最矮时，它就是整个面板，
 * 所以信息按「决定要不要选它」来挑：几个方案、选的是哪个、走多久、几点到、步行多少。
 */
@Composable
private fun PlanHeader(
    state: RoutePlanUiState,
    pagerState: PagerState,
    onSelectTab: (Int) -> Unit
) {
    val current = state.schemeTabs.getOrNull(pagerState.currentPage)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 6.dp)
    ) {
        SchemeTabs(
            tabs = state.schemeTabs,
            pagerState = pagerState,
            onSelectScheme = onSelectTab
        )
        if (current != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = departArriveText(headerNowMillis(state), current.scheme.durationMinutes),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("scheme_depart_arrive_${pagerState.currentPage}")
            )
            Text(
                text = schemeSummaryText(current.scheme),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("scheme_summary_${pagerState.currentPage}")
            )
        }
    }
}

/** 头部「几点出发 / 几点到」用的时间：方案变了才重算，和详情区一致 */
@Composable
private fun headerNowMillis(state: RoutePlanUiState): Long =
    remember(state.schemeTabs) { Clock.System.now().toEpochMilliseconds() }

/** 摘要行：现在是什么方案 / 在规划 / 出错了；点一下或往上拖到顶 */
@Composable
private fun CollapsedSummaryRow(
    state: RoutePlanUiState,
    navBarPadding: Dp,
    dragModifier: Modifier,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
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
        modifier = modifier
            .fillMaxWidth()
            // 和展开时正文同一份底部留白：压到最矮也得站在系统导航栏和底部标签栏上面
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
        // 箭头朝上：暗示「往上拖到全展开」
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

/** 把手触摸区高度 */
private val SheetHandleHeight = 28.dp

/** 摘要行的高度（不含底部留白） */
private val CollapsedRowMinHeight = 48.dp

/** 摘要行淡到这个程度以上才让它进布局 / 语义树 */
private const val SummaryVisibleThreshold = 0.05f

/**
 * 面板最高能占可用高度的多少。
 *
 * 0.62 时三段换乘的方案也会被裁掉一截，用户得滚一下才看得全；
 * 0.78 是「还留得住顶部搜索岛 + 一点地图」的上限（搜索岛约 120dp，导航栏约 80dp）。
 */
private const val MaxPanelHeightFraction = 0.78f

/**
 * 摘要行的透明度：展开度低于 [SummaryFadeInFraction] 才开始出现。
 *
 * 无极调节下摘要行一直参与布局（它决定最矮能到多高），只是全展开时透明。
 */
internal fun summaryAlpha(expandFraction: Float): Float =
    (1f - expandFraction / SummaryFadeInFraction).coerceIn(0f, 1f)

/** 摘要行在这个展开度以下开始出现 */
private const val SummaryFadeInFraction = 0.45f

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

/** 点击地图上的高德公交站标签后弹出的快捷操作卡：展示距离与途经线路，可一键设为起点 / 终点 */
@Composable
private fun SelectedBusStopCard(
    stop: AmapBusStopItem,
    myLocation: GeoPoint?,
    onDismiss: () -> Unit,
    onSetOrigin: () -> Unit,
    onSetDest: () -> Unit
) {
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val distanceMeters = remember(stop.point, myLocation) {
        myLocation?.let { loc ->
            RouteProjectionMath.calculateDistanceMeters(loc.lat, loc.lng, stop.point.lat, stop.point.lng)
        }
    }
    val distanceText = remember(distanceMeters) { RouteProjectionMath.formatDistanceText(distanceMeters) }
    val linesText = remember(stop.linesSummary) {
        stop.linesSummary.split(';', '；')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(" · ")
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 12.dp, shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .testTag("map_selected_bus_stop_card"),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = navBarPadding + LocalBottomBarHeight.current + 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stop.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (distanceText.isNotEmpty()) {
                            Text(
                                text = "距当前 $distanceText",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (linesText.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = linesText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Text(
                        text = "✕",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onSetOrigin,
                    modifier = Modifier.weight(1f).testTag("btn_bus_stop_as_origin")
                ) {
                    Text("设为起点")
                }
                Button(
                    onClick = onSetDest,
                    modifier = Modifier.weight(1f).testTag("btn_bus_stop_as_dest")
                ) {
                    Text("设为终点")
                }
            }
        }
    }
}
