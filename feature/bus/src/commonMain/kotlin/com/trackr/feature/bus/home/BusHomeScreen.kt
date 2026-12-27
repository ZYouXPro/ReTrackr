package com.trackr.feature.bus.home

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.trackr.core.designsystem.coui.CouiCollapsingSearchTopAppBar
import com.trackr.core.designsystem.coui.Scaffold
import com.trackr.core.designsystem.coui.Surface
import androidx.compose.material3.Text
import com.trackr.core.designsystem.coui.TextButton
import com.trackr.core.designsystem.coui.PullToRefreshBox
import com.trackr.core.designsystem.coui.rememberCouiCollapsingSearchState
import com.trackr.core.designsystem.coui.rememberPullToRefreshState
import com.trackr.ui.bottombar.LocalBottomBarHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.trackr.ui.components.message.HostMessage
import com.trackr.ui.components.message.UserMessageHost
import com.trackr.core.designsystem.resources.Res
import com.trackr.core.designsystem.resources.action_cancel
import com.trackr.core.designsystem.resources.action_clear
import com.trackr.core.designsystem.resources.ic_chevron_right
import com.trackr.core.designsystem.resources.ic_my_location
import com.trackr.core.designsystem.component.TrackrPullToRefreshIndicator
import com.trackr.core.designsystem.component.SectionTitle
import com.trackr.core.designsystem.theme.TrackrTheme
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.topappbar.CouiCollapsingAppBarDefaults
import com.trackr.feature.bus.citypicker.CityPickerBottomSheet
import com.trackr.feature.bus.resources.Res as BusRes
import com.trackr.feature.bus.resources.bus_home_search_hint
import com.trackr.feature.bus.resources.bus_home_switch_city
import com.trackr.feature.bus.resources.bus_nearby_city_mismatch
import com.trackr.ui.components.transitcode.TransitCodeChooserSheet
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** 测试用的 tag */
internal object BusHomeTags {
    const val LIST = "bus_home_list"
    const val CITY_TITLE = "bus_home_city"
    const val SEARCH = "bus_home_search"
    const val TRACKING_CARD = "bus_home_tracking"
    const val STOP_TRACKING = "bus_home_stop_tracking"
    const val EDIT_FAVORITES = "bus_home_edit_favorites"
    const val FAVORITES_CITY_FILTER_TRIGGER = "bus_home_fav_city_filter"
    const val FAVORITES_CITY_FILTER_ALL = "bus_home_fav_city_all"
    const val FAVORITES_CITY_FILTER_CURRENT = "bus_home_fav_city_current"
    const val FAVORITES_SORT_TRIGGER = "bus_home_fav_sort"
    const val FAVORITES_SORT_DEFAULT = "bus_home_fav_sort_default"
    const val FAVORITES_SORT_ARRIVAL = "bus_home_fav_sort_arrival"
    const val FAVORITES_EXPAND_LIMIT_SUBMENU = "bus_home_fav_expand_limit_submenu"
    fun favoritesExpandLimitOption(limit: Int) = "bus_home_fav_expand_limit_$limit"
    const val FAVORITES_EXPAND_TOGGLE = "bus_home_fav_expand_toggle"
    const val FAVORITES_SHOW_ALL_CITIES = "bus_home_fav_show_all_cities"

    /** 收藏栏新手提示卡上的「知道了」 */
    const val FAVORITES_HINT_DISMISS = "bus_home_fav_hint_dismiss"

    /** 搜索栏下方「您似乎在 X，点击此处切换城市」那张卡 */
    const val CITY_MISMATCH_CARD = "bus_home_city_mismatch"
    const val NEARBY_HEADER = "bus_home_nearby_header"
    fun favoriteRow(key: String) = "bus_home_fav_$key"
    fun groupChip(id: String?) = "bus_home_group_${id ?: "all"}"

    /** 分组 chip 前的色点（分组设了颜色才有） */
    fun groupChipDot(id: String) = "bus_home_group_dot_$id"

    /** 卡片左边的分组色条，[cardTag] 是那张卡的 testTag */
    fun accentStripe(cardTag: String) = "${cardTag}_accent"
    fun nearbyStop(key: String) = "bus_home_nearby_$key"
    fun cityLine(key: String) = "bus_home_city_line_$key"
}

/**
 * 标准版首页顶栏内联搜索（COUI-Kit `CollapsingTopAppBar` + `SearchBar` 同款）：
 * 取消独立搜索页，展开时原地覆盖显示搜索历史与实时结果。
 */
@Immutable
data class HomeInlineSearch(
    val expanded: Boolean,
    val query: String,
    val onExpandedChange: (Boolean) -> Unit,
    val onQueryChange: (String) -> Unit,
    val onSearch: () -> Unit = {},
    val content: @Composable (PaddingValues) -> Unit,
)

/**
 * 公交首页（无状态）：COUI-Kit 大标题折叠城市名 + 顶栏常驻悬浮搜索条（原地展开搜索历史与结果）、
 * 追踪 Hero 卡、收藏（车和路线一个列表 + 分组 chips）、附近站。下拉刷新。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusHomeScreen(
    state: BusHomeUiState,
    onEvent: (BusHomeEvent) -> Unit,
    modifier: Modifier = Modifier,
    inlineSearch: HomeInlineSearch? = null,
) {
    val listState = rememberLazyListState()
    val searchExpanded = inlineSearch?.expanded == true
    val topBarState = rememberCouiCollapsingSearchState(scrollState = listState, expanded = searchExpanded)
    val density = LocalDensity.current
    val pageColors = CouiPageDefaults.themeColors()

    // 搜索展开时优先由返回键收起顶栏搜索，不直接退出应用
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = searchExpanded,
        onBackCompleted = { inlineSearch?.onExpandedChange(false) },
    )

    Scaffold(
        modifier = modifier
            .nestedScroll(topBarState.nestedScrollConnection),
        // 与 COUI Scaffold 默认值一致：仅含系统栏与刘海，不含 IME；
        // 搜索层单独通过 imePadding() 避让软键盘，避免 safeDrawing + imePadding 双重扣除导致历史记录被压扁遮挡。
        contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
        topBar = {
            CouiCollapsingSearchTopAppBar(
                state = topBarState,
                title = state.currentCity.cityName,
                onTitleClick = { onEvent(BusHomeEvent.OpenCityPicker) },
                titleActive = state.isCityPickerOpen,
                titleTag = BusHomeTags.CITY_TITLE,
                titleActionDescription = stringResource(BusRes.string.bus_home_switch_city),
                query = inlineSearch?.query.orEmpty(),
                onQueryChange = { q -> inlineSearch?.onQueryChange(q) },
                onExpandedChange = { target ->
                    if (inlineSearch != null) {
                        inlineSearch.onExpandedChange(target)
                    } else if (target) {
                        onEvent(BusHomeEvent.OpenSearch)
                    }
                },
                onSearch = { inlineSearch?.onSearch?.invoke() },
                placeholder = stringResource(BusRes.string.bus_home_search_hint, state.currentCity.cityName),
                cancelText = stringResource(Res.string.action_cancel),
                clearDescription = stringResource(Res.string.action_clear),
                searchTag = BusHomeTags.SEARCH,
            )
        },
        // 一次性消息：一条一条显示，显示完回报
        snackbarHost = {
            UserMessageHost(
                message = state.userMessages.firstOrNull()?.let { HostMessage(key = it.id, text = it.text) },
                onResult = { key, _ -> onEvent(BusHomeEvent.MessageShown(key as Long)) },
                modifier = Modifier.padding(bottom = LocalBottomBarHeight.current)
            )
        }
    ) { innerPadding ->
        val pullState = rememberPullToRefreshState()
        val bottomBarHeight = LocalBottomBarHeight.current
        val homePadding = remember(topBarState, innerPadding, density) {
            topBarState.contentPadding(innerPadding, density)
        }
        val listContentPadding = remember(homePadding, bottomBarHeight) {
            object : PaddingValues {
                override fun calculateLeftPadding(layoutDirection: LayoutDirection) =
                    homePadding.calculateLeftPadding(layoutDirection)

                override fun calculateTopPadding() =
                    homePadding.calculateTopPadding()

                override fun calculateRightPadding(layoutDirection: LayoutDirection) =
                    homePadding.calculateRightPadding(layoutDirection)

                // 留出底栏高度，最后一个站不被挡住（乘车码按钮已经移到右侧底栏动作位）
                override fun calculateBottomPadding() =
                    homePadding.calculateBottomPadding() + bottomBarHeight + 16.dp
            }
        }
        val indicatorTopPadding = remember(homePadding) {
            object : PaddingValues {
                override fun calculateLeftPadding(layoutDirection: LayoutDirection) = 0.dp
                override fun calculateTopPadding() = homePadding.calculateTopPadding()
                override fun calculateRightPadding(layoutDirection: LayoutDirection) = 0.dp
                override fun calculateBottomPadding() = 0.dp
            }
        }
        val searchActive = topBarState.active && inlineSearch != null

        Box(modifier = Modifier.fillMaxSize()) {
            // 底层首页列表：搜索展开时随 COUI 弹簧淡出并隔离交互与语义，退出搜索后无缝恢复且保留滚动位置
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = topBarState.contentAlpha }
                    .then(if (searchExpanded) Modifier.clearAndSetSemantics {} else Modifier),
            ) {
                PullToRefreshBox(
                    isRefreshing = state.isRefreshing && !searchActive,
                    onRefresh = { if (!searchActive) onEvent(BusHomeEvent.Refresh) },
                    state = pullState,
                    modifier = Modifier.fillMaxSize(),
                    indicator = {
                        TrackrPullToRefreshIndicator(
                            state = pullState,
                            isRefreshing = state.isRefreshing && !searchActive,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(indicatorTopPadding)
                        )
                    }
                ) {
                    LazyColumn(
                        state = listState,
                        userScrollEnabled = !searchActive,
                        modifier = Modifier
                            .fillMaxSize()
                            .consumeWindowInsets(innerPadding)
                            .testTag(BusHomeTags.LIST),
                        contentPadding = listContentPadding,
                        verticalArrangement = Arrangement.spacedBy(TrackrTheme.dimens.spaceS)
                    ) {
                        // 常驻 index 0 的顶部锚点（0dp + spacedBy 8dp）：锁定 LazyListState 顶部锚点为固定 key，
                        // 异步出现/消失的追踪卡、定位提示、切换城市卡均插在其后，避免锚点锁在 fav_header 上
                        // 把新插入的卡片向上顶进悬浮搜索框区域，同时保留各张追踪卡独立懒加载与滚动定位能力。
                        item(key = "home_top_anchor", contentType = "home_top_anchor") {
                            Spacer(modifier = Modifier.fillMaxWidth())
                        }

                        // 同时追多项时一项一张卡（一起等的每条线也各一张），各自点进自己的线路页
                        state.trackingCards.forEach { card ->
                            item(key = card.key, contentType = "tracking") {
                                TrackingCard(
                                    card = card,
                                    onOpen = { onEvent(BusHomeEvent.OpenLine(card.open)) },
                                    onStop = { onEvent(BusHomeEvent.StopTracking(card.sessionId, card.watchLineId)) }
                                )
                            }
                        }

                        if (state.showLocationStatusHint) {
                            state.locationIssue?.let { issue ->
                                item(key = "location_hint", contentType = "location_hint") {
                                    LocationHint(issue = issue, onEvent = onEvent)
                                }
                            }
                            // 定位城市与当前查询城市不一致时，紧跟搜索栏下方提醒切换城市
                            state.cityMismatch?.let { located ->
                                item(key = "nearby_city_mismatch", contentType = "city_mismatch") {
                                    CityMismatchCard(
                                        locatedCityName = located.cityName,
                                        onClick = { onEvent(BusHomeEvent.SwitchToLocatedCity(located)) }
                                    )
                                }
                            }
                        }

                        favoritesSection(state = state, onEvent = onEvent)

                        cityLinesSection(state = state, onEvent = onEvent)

                        nearbySection(state = state, onEvent = onEvent)
                    }
                }
            }

            // 顶栏搜索覆盖层：原地承接最近搜索与实时结果，不跳转独立搜索页
            val activeInlineSearch = if (topBarState.active) inlineSearch else null
            if (activeInlineSearch != null) {
                val imeInsets = WindowInsets.ime
                val navBarInsets = WindowInsets.navigationBars
                val keyboardVisible by remember(density) {
                    derivedStateOf { imeInsets.getBottom(density) > navBarInsets.getBottom(density) }
                }
                val searchPadding = remember(innerPadding, keyboardVisible, bottomBarHeight) {
                    object : PaddingValues {
                        override fun calculateLeftPadding(layoutDirection: LayoutDirection) =
                            innerPadding.calculateLeftPadding(layoutDirection)

                        override fun calculateTopPadding() = innerPadding.calculateTopPadding()

                        override fun calculateRightPadding(layoutDirection: LayoutDirection) =
                            innerPadding.calculateRightPadding(layoutDirection)

                        // 键盘弹出时由外层 imePadding() 避让且底栏已隐藏，不再重复叠加底部留白；
                        // 键盘收起后底栏回弹，预留底栏高度避免末行被底栏挡住。
                        override fun calculateBottomPadding() = if (keyboardVisible) {
                            0.dp
                        } else {
                            innerPadding.calculateBottomPadding() + bottomBarHeight
                        }
                    }
                }
                val startOffsetPx = with(density) { CouiCollapsingAppBarDefaults.resultsStartOffset.toPx() }
                // 将 resultsAlpha 读取延迟到绘制与图层阶段，避免搜索展开 / 收起动画每帧重组整个搜索结果树
                val overlayBgColor = pageColors.background
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            val alpha = topBarState.resultsAlpha.coerceIn(0f, 1f)
                            if (alpha > 0f) drawRect(overlayBgColor.copy(alpha = alpha))
                        }
                        .imePadding()
                        .then(if (searchExpanded) Modifier else Modifier.clearAndSetSemantics {})
                        .pointerInput(Unit) {},
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val a = topBarState.resultsAlpha
                                alpha = a
                                translationY = startOffsetPx * (1f - a)
                            },
                    ) {
                        activeInlineSearch.content(searchPadding)
                    }
                }
            }
        }
    }

    if (state.isCityPickerOpen) {
        CityPickerBottomSheet(
            currentCity = state.currentCity,
            locatedCity = state.locatedCity,
            selectedProvince = state.selectedProvince,
            cities = state.cities,
            searchQuery = state.citySearchQuery,
            onSearchQueryChange = { onEvent(BusHomeEvent.CitySearchChanged(it)) },
            onSelectProvince = { onEvent(BusHomeEvent.ProvinceSelected(it)) },
            onSelectCity = { onEvent(BusHomeEvent.CitySelected(it)) },
            onRelocate = { onEvent(BusHomeEvent.RelocateCity) },
            onDismiss = { onEvent(BusHomeEvent.CloseCityPicker) },
            unreachableCityNames = state.unreachableCityNames
        )
    }

    if (state.isTransitCodeSheetOpen) {
        TransitCodeChooserSheet(
            onDismiss = { onEvent(BusHomeEvent.TransitCodeSheetDismissed) },
            onSelect = { provider, save -> onEvent(BusHomeEvent.TransitCodeChosen(provider, save)) },
            showTransitCodeButton = state.showTransitCodeButton,
            onShowTransitCodeButtonChange = { onEvent(BusHomeEvent.SetShowTransitCodeButton(it)) },
            preferredTransitCodeProvider = state.preferredTransitCodeProvider,
            onPreferredTransitCodeProviderChange = { onEvent(BusHomeEvent.SetPreferredTransitCodeProvider(it)) },
        )
    }
}

/** 定位拿不到时的常驻提示（是状态，不是一次性消息）：文案和按钮跟着原因变，见 [LocationIssue] */
@Composable
private fun LocationHint(issue: LocationIssue, onEvent: (BusHomeEvent) -> Unit) {
    val dimens = TrackrTheme.dimens
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = TrackrTheme.colors.warnContainer,
        contentColor = TrackrTheme.colors.warn,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = dimens.screenPadding)
    ) {
        Row(
            modifier = Modifier.padding(start = dimens.spaceL, end = dimens.spaceS, top = dimens.spaceS, bottom = dimens.spaceS),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = vectorResource(Res.drawable.ic_my_location),
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(dimens.spaceS))
            Text(
                text = stringResource(issue.messageRes),
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { onEvent(issue.actionEvent) }) {
                Text(stringResource(issue.actionRes), color = TrackrTheme.colors.warn, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/**
 * 「您似乎在…，点击此处切换城市」：定位城市与当前查询城市不一致时，显示在搜索栏下方、收藏上方。
 *
 * 做成整张卡可点（不是只有右边一个按钮）：这句话本身就是一个动作，用户会直接点文字。
 * 配色走 `primaryContainer` 而不是警示色——人跑到外地是正常事，不是错误。
 */
@Composable
private fun CityMismatchCard(
    locatedCityName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dimens = TrackrTheme.dimens
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = dimens.screenPadding)
            .testTag(BusHomeTags.CITY_MISMATCH_CARD)
    ) {
        Row(
            modifier = Modifier.padding(
                start = dimens.spaceL,
                end = dimens.spaceS,
                top = dimens.spaceM,
                bottom = dimens.spaceM
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = vectorResource(Res.drawable.ic_my_location),
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(dimens.spaceM))
            Text(
                text = stringResource(BusRes.string.bus_nearby_city_mismatch, locatedCityName),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(dimens.spaceS))
            Icon(
                imageVector = vectorResource(Res.drawable.ic_chevron_right),
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** 区块标题（「收藏」「附近」）：Expressive 22sp 粗体 + 可选数量胶囊 + 行尾操作 */
@Composable
internal fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    count: String? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    SectionTitle(
        title = title,
        count = count,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = TrackrTheme.dimens.screenPadding),
        trailing = if (trailing != null) {
            { trailing() }
        } else {
            null
        }
    )
}
