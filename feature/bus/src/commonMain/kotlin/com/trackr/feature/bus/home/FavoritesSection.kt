package com.trackr.feature.bus.home

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.trackr.core.designsystem.coui.Surface
import androidx.compose.material3.Text
import com.trackr.core.designsystem.coui.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.trackr.core.designsystem.resources.Res
import com.trackr.core.designsystem.resources.action_edit
import com.trackr.core.designsystem.resources.ic_arrow_drop_down
import com.trackr.core.designsystem.resources.ic_chevron_right
import com.trackr.core.designsystem.resources.ic_place
import com.trackr.core.designsystem.resources.ic_star
import com.trackr.core.designsystem.component.LocalSegmentedShape
import com.trackr.core.designsystem.component.SegmentedGroup
import com.trackr.core.designsystem.component.SegmentedOuterRadius
import com.trackr.core.designsystem.component.TrackrChipTabItem
import com.trackr.core.designsystem.component.TrackrChipTabRow
import com.trackr.core.designsystem.coui.CouiMenuHost
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.couiMenuAnchor
import com.itos.coui.menu.rememberCouiMenuAnchor
import com.trackr.core.designsystem.component.TrackrPillButton
import com.trackr.core.designsystem.theme.MenuShape
import com.trackr.core.designsystem.theme.TrackrShape
import com.trackr.core.designsystem.theme.TrackrTheme
import com.trackr.core.designsystem.theme.groupAccentColor
import com.trackr.core.designsystem.theme.item
import com.trackr.core.model.FavoritesExpandLimit
import com.trackr.feature.bus.resources.Res as BusRes
import com.trackr.feature.bus.resources.bus_favorites_all
import com.trackr.feature.bus.resources.bus_favorites_all_cities
import com.trackr.feature.bus.resources.bus_favorites_city_empty
import com.trackr.feature.bus.resources.bus_favorites_collapse
import com.trackr.feature.bus.resources.bus_favorites_current_city_only
import com.trackr.feature.bus.resources.bus_favorites_empty
import com.trackr.feature.bus.resources.bus_favorites_expand
import com.trackr.feature.bus.resources.bus_favorites_expand_limit_header
import com.trackr.feature.bus.resources.bus_favorites_expand_limit_item
import com.trackr.feature.bus.resources.bus_favorites_expand_limit_submenu
import com.trackr.feature.bus.resources.bus_favorites_group_city_empty
import com.trackr.feature.bus.resources.bus_favorites_group_empty
import com.trackr.feature.bus.resources.bus_favorites_hint_dismiss
import com.trackr.feature.bus.resources.bus_favorites_show_all_cities
import com.trackr.feature.bus.resources.bus_favorites_sort_arrival
import com.trackr.feature.bus.resources.bus_favorites_sort_arrival_short
import com.trackr.feature.bus.resources.bus_favorites_sort_default
import com.trackr.feature.bus.resources.bus_favorites_new_route
import com.trackr.feature.bus.resources.bus_favorites_title
import com.trackr.feature.bus.resources.bus_station_icon
import com.trackr.feature.bus.resources.bus_station_loading
import com.trackr.feature.bus.resources.bus_station_not_found
import com.trackr.ui.components.arrival.ArrivalTrailing
import com.itos.coui.theme.CouiTheme
import com.trackr.ui.components.arrival.LineBadge
import com.trackr.ui.icons.TrackrIcons
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** 收藏栏折叠时默认显示的行数（issue #61）；实际阈值可在首页「编辑」右侧菜单中按 1–18 条自由调整 */
internal const val COLLAPSED_FAVORITES_LIMIT = FavoritesExpandLimit.DEFAULT

/**
 * 「收藏」：车和路线一个列表（§4.3：key = `stop_x` / `route_x`，contentType 两种）；
 * 有分组时上面一排 chips（全部 + 各分组），右上角「全部城市 / 仅本市」筛选（有跨城收藏或已开启时出现）+「新建路线」+「编辑」+ 默认展开条数菜单；
 * 超过当前设置的默认展开条数（默认 4，范围 1–18）时默认折叠，底部点「展开全部 / 收起」（issue #61）。
 */
internal fun LazyListScope.favoritesSection(state: BusHomeUiState, onEvent: (BusHomeEvent) -> Unit) {
    val hasAny = state.favoriteItems.isNotEmpty() || state.favoriteGroups.isNotEmpty()
    val showCityFilter = state.favoritesCurrentCityOnly || state.hasOtherCityFavorites

    item(key = "fav_header", contentType = "section_header") {
        SectionHeader(
            title = stringResource(BusRes.string.bus_favorites_title),
            // 「新建路线」一直在（一条收藏都没有时也能起一条自建路线），筛选、「编辑」与默认展开数菜单按需出现
            trailing = {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (showCityFilter) {
                        FavoritesCityFilterToggle(
                            currentCityOnly = state.favoritesCurrentCityOnly,
                            onChange = { onEvent(BusHomeEvent.SetFavoritesCurrentCityOnly(it)) }
                        )
                    }
                    TrackrPillButton(
                        text = stringResource(BusRes.string.bus_favorites_new_route),
                        onClick = { onEvent(BusHomeEvent.CreateRoute) },
                        modifier = Modifier.testTag("btn_home_create_route"),
                    )
                    if (hasAny) {
                        TrackrPillButton(
                            text = stringResource(Res.string.action_edit),
                            onClick = { onEvent(BusHomeEvent.EditFavorites) },
                            modifier = Modifier.testTag(BusHomeTags.EDIT_FAVORITES),
                        )
                        FavoritesSortAndLimitToggle(
                            sortByArrival = state.sortFavoritesByArrival,
                            currentLimit = state.favoritesExpandLimit,
                            onSortChange = { onEvent(BusHomeEvent.SetFavoritesSortByArrival(it)) },
                            onLimitChange = { onEvent(BusHomeEvent.SetFavoritesExpandLimit(it)) },
                        )
                    }
                }
            }
        )
    }

    if (state.favoriteGroups.isNotEmpty()) {
        item(key = "fav_chips", contentType = "fav_chips") {
            GroupChips(state = state, onSelect = { onEvent(BusHomeEvent.SelectGroup(it)) })
        }
    }

    if (state.favoriteRows.isEmpty()) {
        val noFavoritesAtAll = state.favoriteItems.isEmpty()
        val filteredOutByCity = state.favoritesCurrentCityOnly && state.favoriteItems.isNotEmpty() && (
            state.selectedGroupId == null || state.favoriteItems.any { it.groupId == state.selectedGroupId }
            )
        if (noFavoritesAtAll) {
            // 一条收藏都没有：一张「怎么收藏」的引导卡。点过「知道了」之后连卡带文案都不再出现
            if (!state.favoritesHintDismissed) {
                item(key = "fav_hint", contentType = "empty_hint") {
                    FavoritesHintCard(
                        text = stringResource(BusRes.string.bus_favorites_empty),
                        onDismiss = { onEvent(BusHomeEvent.DismissFavoritesHint) }
                    )
                }
            }
        } else {
            item(key = "fav_empty", contentType = "empty_hint") {
                val text = when {
                    filteredOutByCity && state.selectedGroupId == null -> stringResource(BusRes.string.bus_favorites_city_empty)
                    filteredOutByCity -> stringResource(BusRes.string.bus_favorites_group_city_empty)
                    else -> stringResource(BusRes.string.bus_favorites_group_empty)
                }
                EmptyHint(
                    text = text,
                    action = if (filteredOutByCity) {
                        {
                            TextButton(
                                onClick = { onEvent(BusHomeEvent.SetFavoritesCurrentCityOnly(false)) },
                                modifier = Modifier.testTag(BusHomeTags.FAVORITES_SHOW_ALL_CITIES)
                            ) {
                                Text(stringResource(BusRes.string.bus_favorites_show_all_cities))
                            }
                        }
                    } else null
                )
            }
        }
    } else {
        val totalCount = state.favoriteRows.size
        val collapseLimit = state.favoritesExpandLimit.coerceIn(FavoritesExpandLimit.MIN, FavoritesExpandLimit.MAX)
        val canCollapse = totalCount > collapseLimit
        val visibleRows = if (canCollapse && !state.isFavoritesExpanded) {
            state.favoriteRows.take(collapseLimit)
        } else {
            state.favoriteRows
        }

        // 一整个收藏列表是一组「切开的卡片」：组内 2dp、首尾外圆角，和设置页同一套语言
        item(key = "fav_list", contentType = "fav_list") {
            SegmentedGroup {
                visibleRows.forEach { row ->
                    item {
                        when (row) {
                            is FavoriteRowUi.Stop -> FavoriteStopRow(row, onClick = { onEvent(BusHomeEvent.OpenLine(row.open)) })
                            is FavoriteRowUi.Route -> FavoriteRouteRow(row, onClick = { onEvent(BusHomeEvent.OpenRoute(row.routeId)) })
                            is FavoriteRowUi.Station -> FavoriteStationRow(row, onClick = { onEvent(BusHomeEvent.OpenStop(row.open)) })
                        }
                    }
                }
            }
        }

        if (canCollapse) {
            item(key = "fav_expand_toggle", contentType = "fav_expand_toggle") {
                FavoritesExpandToggle(
                    expanded = state.isFavoritesExpanded,
                    hiddenCount = totalCount - collapseLimit,
                    onClick = { onEvent(BusHomeEvent.ToggleFavoritesExpanded) }
                )
            }
        }
    }
}

/** 收藏栏按城市筛选下拉（issue #61）：和「编辑」「默认顺序」同一族的胶囊，只是带个下拉箭头 */
@Composable
private fun FavoritesCityFilterToggle(
    currentCityOnly: Boolean,
    onChange: (Boolean) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val anchor = rememberCouiMenuAnchor()
    val allCitiesLabel = stringResource(BusRes.string.bus_favorites_all_cities)
    val currentCityLabel = stringResource(BusRes.string.bus_favorites_current_city_only)
    val items = listOf(
        CouiMenuItem(value = false, text = allCitiesLabel, selected = !currentCityOnly),
        CouiMenuItem(value = true, text = currentCityLabel, selected = currentCityOnly),
    )
    Box {
        TrackrPillButton(
            text = if (currentCityOnly) currentCityLabel else allCitiesLabel,
            onClick = { anchor.open { expanded = true } },
            modifier = Modifier.couiMenuAnchor(anchor).testTag(BusHomeTags.FAVORITES_CITY_FILTER_TRIGGER),
            trailing = {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_arrow_drop_down),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            },
        )
        CouiMenuHost(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            items = items,
            onItemClick = { item ->
                expanded = false
                if (item.value != currentCityOnly) onChange(item.value)
            },
            anchor = anchor,
            itemModifier = { item ->
                Modifier.testTag(
                    if (item.value) BusHomeTags.FAVORITES_CITY_FILTER_CURRENT else BusHomeTags.FAVORITES_CITY_FILTER_ALL
                )
            },
        )
    }
}

private enum class FavoritesSortMenuAction {
    SortDefault,
    SortByArrival,
    OpenExpandLimit,
}

/** 收藏栏可滚动长菜单（默认展开数量子菜单）的高度上限，对齐 COUI-Kit 官方 Demo 长菜单规格（240.dp） */
private val FavoritesExpandLimitMenuMaxHeight = 240.dp

/**
 * 收藏栏排序与默认展开数量菜单：紧邻「编辑」右侧。
 * 主菜单切换「默认排序」/「到达时间先后」，下方以分隔线提供「默认展开数量」入口，
 * 点开后在同一锚点切出限高 240dp 的 COUI 可滚动长菜单（1–18 条）。
 */
@Composable
private fun FavoritesSortAndLimitToggle(
    sortByArrival: Boolean,
    currentLimit: Int,
    onSortChange: (Boolean) -> Unit,
    onLimitChange: (Int) -> Unit,
) {
    val clampedLimit = currentLimit.coerceIn(FavoritesExpandLimit.MIN, FavoritesExpandLimit.MAX)
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var limitMenuExpanded by remember { mutableStateOf(false) }
    val anchor = rememberCouiMenuAnchor()

    val defaultSortLabel = stringResource(BusRes.string.bus_favorites_sort_default)
    val arrivalSortLabel = stringResource(BusRes.string.bus_favorites_sort_arrival)
    val arrivalSortShortLabel = stringResource(BusRes.string.bus_favorites_sort_arrival_short)
    val limitHeaderText = stringResource(BusRes.string.bus_favorites_expand_limit_header)
    val limitSubmenuLabel = stringResource(BusRes.string.bus_favorites_expand_limit_submenu, clampedLimit)
    val triggerText = if (sortByArrival) arrivalSortShortLabel else defaultSortLabel

    val sortMenuItems = listOf(
        CouiMenuItem(
            value = FavoritesSortMenuAction.SortDefault,
            text = defaultSortLabel,
            selected = !sortByArrival,
        ),
        CouiMenuItem(
            value = FavoritesSortMenuAction.SortByArrival,
            text = arrivalSortLabel,
            selected = sortByArrival,
        ),
        CouiMenuItem(
            value = FavoritesSortMenuAction.OpenExpandLimit,
            text = limitSubmenuLabel,
            dividerBefore = true,
        ),
    )
    val limitMenuItems = (FavoritesExpandLimit.MIN..FavoritesExpandLimit.MAX).map { count ->
        CouiMenuItem(
            value = count,
            text = stringResource(BusRes.string.bus_favorites_expand_limit_item, count),
            selected = count == clampedLimit,
        )
    }

    Box {
        TrackrPillButton(
            text = triggerText,
            onClick = {
                anchor.open {
                    limitMenuExpanded = false
                    sortMenuExpanded = true
                }
            },
            modifier = Modifier
                .couiMenuAnchor(anchor)
                .testTag(BusHomeTags.FAVORITES_SORT_TRIGGER),
            trailing = {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_arrow_drop_down),
                    contentDescription = triggerText,
                    modifier = Modifier.size(20.dp)
                )
            },
        )
        CouiMenuHost(
            expanded = sortMenuExpanded,
            onDismissRequest = { sortMenuExpanded = false },
            items = sortMenuItems,
            onItemClick = { item ->
                sortMenuExpanded = false
                when (item.value) {
                    FavoritesSortMenuAction.SortDefault -> if (sortByArrival) onSortChange(false)
                    FavoritesSortMenuAction.SortByArrival -> if (!sortByArrival) onSortChange(true)
                    FavoritesSortMenuAction.OpenExpandLimit -> limitMenuExpanded = true
                }
            },
            anchor = anchor,
            itemModifier = { item ->
                Modifier.testTag(
                    when (item.value) {
                        FavoritesSortMenuAction.SortDefault -> BusHomeTags.FAVORITES_SORT_DEFAULT
                        FavoritesSortMenuAction.SortByArrival -> BusHomeTags.FAVORITES_SORT_ARRIVAL
                        FavoritesSortMenuAction.OpenExpandLimit -> BusHomeTags.FAVORITES_EXPAND_LIMIT_SUBMENU
                    }
                )
            },
        )
        CouiMenuHost(
            expanded = limitMenuExpanded,
            onDismissRequest = { limitMenuExpanded = false },
            items = limitMenuItems,
            headerText = limitHeaderText,
            onItemClick = { item ->
                limitMenuExpanded = false
                if (item.value != clampedLimit) onLimitChange(item.value)
            },
            modifier = Modifier.heightIn(max = FavoritesExpandLimitMenuMaxHeight),
            anchor = anchor,
            itemModifier = { item ->
                Modifier.testTag(BusHomeTags.favoritesExpandLimitOption(item.value))
            },
        )
    }
}

/** 收藏栏底部「展开全部（还有 N 条） ⌄」/「收起 ⌃」轻按钮 */
@Composable
private fun FavoritesExpandToggle(
    expanded: Boolean,
    hiddenCount: Int,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = TrackrTheme.dimens.screenPadding),
        contentAlignment = Alignment.Center
    ) {
        TextButton(
            onClick = onClick,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            modifier = Modifier.testTag(BusHomeTags.FAVORITES_EXPAND_TOGGLE)
        ) {
            Text(
                text = if (expanded) {
                    stringResource(BusRes.string.bus_favorites_collapse)
                } else {
                    stringResource(BusRes.string.bus_favorites_expand, hiddenCount)
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(
                imageVector = vectorResource(Res.drawable.ic_arrow_drop_down),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(if (expanded) 180f else 0f)
            )
        }
    }
}

@Composable
private fun GroupChips(state: BusHomeUiState, onSelect: (String?) -> Unit) {
    val allLabel = stringResource(BusRes.string.bus_favorites_all)
    val items = remember(allLabel, state.favoriteGroups) {
        buildList(state.favoriteGroups.size + 1) {
            add(TrackrChipTabItem(key = null, label = allLabel, tag = BusHomeTags.groupChip(null)))
            state.favoriteGroups.forEach { group ->
                add(
                    TrackrChipTabItem(
                        key = group.id,
                        label = group.name,
                        tag = BusHomeTags.groupChip(group.id),
                        // 设了颜色的分组前面一个色点，和下面卡片左边的色条对得上
                        leadingIcon = group.color?.let { color ->
                            {
                                Box(
                                    modifier = Modifier
                                        .size(GroupDotSize)
                                        .clip(CircleShape)
                                        .background(groupAccentColor(color))
                                        .testTag(BusHomeTags.groupChipDot(group.id))
                                )
                            }
                        },
                    )
                )
            }
        }
    }
    val onSelectChip: (Any?) -> Unit = remember(onSelect) { { onSelect(it as String?) } }
    TrackrChipTabRow(
        items = items,
        selectedKey = state.selectedGroupId,
        onSelect = onSelectChip,
    )
}

/** 收藏的车：线路号 | 「科技园站上车」「→ 科技园」 | 到站 */
@Composable
private fun FavoriteStopRow(row: FavoriteRowUi.Stop, onClick: () -> Unit) {
    RowCard(onClick = onClick, testTag = BusHomeTags.favoriteRow(row.key), accent = row.groupColor?.let { groupAccentColor(it) }) {
        LineBadge(name = row.lineName)
        Spacer(modifier = Modifier.width(TrackrTheme.dimens.spaceM))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = row.boardText, style = MaterialTheme.typography.item, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = row.direction,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(TrackrTheme.dimens.spaceS))
        ArrivalTrailing(arrival = row.arrival)
    }
}

/**
 * 收藏的站（issue #47，设计稿方案 A「一行」）：绿色图钉 |「科技园站 · 往北」「19 2 分 · 325 4 分 · M194 9 分」| 最先到那辆。
 * 整行点开站点页（停在默认站台）。
 */
@Composable
private fun FavoriteStationRow(row: FavoriteRowUi.Station, onClick: () -> Unit) {
    RowCard(onClick = onClick, testTag = BusHomeTags.favoriteRow(row.key), accent = row.groupColor?.let { groupAccentColor(it) }) {
        StationBadge(muted = row.status == StationStatus.NotFound)
        Spacer(modifier = Modifier.width(TrackrTheme.dimens.spaceM))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = row.title,
                style = MaterialTheme.typography.item,
                color = if (row.status == StationStatus.NotFound) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            when (row.status) {
                StationStatus.Ready -> StationLinesText(row.lines)
                StationStatus.Loading -> SubText(stringResource(BusRes.string.bus_station_loading))
                StationStatus.NotFound -> SubText(stringResource(BusRes.string.bus_station_not_found))
            }
        }
        row.arrival?.let { arrival ->
            Spacer(modifier = Modifier.width(TrackrTheme.dimens.spaceS))
            ArrivalTrailing(arrival = arrival)
        }
        if (row.status == StationStatus.NotFound) {
            Icon(
                imageVector = vectorResource(Res.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** 「19 2 分 · 325 4 分 · M194 9 分」：线路号加粗，放不下就截掉 */
@Composable
private fun StationLinesText(lines: List<StationLineUi>) {
    val emphasis = MaterialTheme.colorScheme.onSurface
    val text = remember(lines, emphasis) {
        buildAnnotatedString {
            lines.forEachIndexed { index, line ->
                if (index > 0) append("  ")
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = emphasis)) { append(line.lineName) }
                if (line.short.isNotBlank()) {
                    append(" ")
                    append(line.short)
                }
            }
        }
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun SubText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

/** 收藏的站的徽标：绿底图钉，和蓝色线路号、路线图标区分开；站查不到时灰色 */
@Composable
internal fun StationBadge(muted: Boolean = false, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (muted) MaterialTheme.colorScheme.surfaceVariant else TrackrTheme.colors.goContainer,
        contentColor = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else TrackrTheme.colors.go,
        modifier = modifier
    ) {
        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = vectorResource(Res.drawable.ic_place),
                contentDescription = stringResource(BusRes.string.bus_station_icon),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/** 收藏的路线：「家 → 公司」「325 › 19 · 换乘 1 次」 */
@Composable
private fun FavoriteRouteRow(row: FavoriteRowUi.Route, onClick: () -> Unit) {
    RowCard(onClick = onClick, testTag = BusHomeTags.favoriteRow(row.key), accent = row.groupColor?.let { groupAccentColor(it) }) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = row.title, style = MaterialTheme.typography.item, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (row.linesText.isNotBlank()) {
                Text(
                    text = row.linesText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = vectorResource(Res.drawable.ic_chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** 分组颜色的色点（chip 前） */
private val GroupDotSize = 10.dp

/** 卡片左边分组颜色色条的宽度 */
private val AccentStripeWidth = 4.dp

/**
 * 一行一张卡（Expressive：圆角 28、按下收角缩放，见 [ExpressiveCard] 同款手感）。
 * @param accent 收藏所在分组的颜色（issue #38）：卡片左边画一条色条（跟着圆角裁），null 不画
 */
@Composable
internal fun RowCard(
    onClick: () -> Unit,
    testTag: String,
    accent: Color? = null,
    content: @Composable RowScope.() -> Unit
) {
    val dimens = TrackrTheme.dimens
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    // 圆角由「在组里的位置」决定（首尾外圆角、中间内圆角），见 SegmentedGroup
    val shape = LocalSegmentedShape.current
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "rowCardScale",
    )
    Surface(
        onClick = onClick,
        shape = shape,
        color = TrackrTheme.cardContainer,
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = dimens.screenPadding)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .then(
                    if (accent != null) {
                        Modifier
                            .drawBehind { drawRect(color = accent, size = Size(AccentStripeWidth.toPx(), size.height)) }
                            .testTag(BusHomeTags.accentStripe(testTag))
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = dimens.cardPadding, vertical = dimens.spaceM),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

/**
 * 收藏栏的新手引导卡：一条收藏都没有时出现，告诉用户收藏入口在哪。
 *
 * 点「知道了」之后整张卡消失，并且**不再出现**（`SettingsRepository.favoritesHintDismissed`）：
 * 它是引导，不是收藏为空时的常驻说明——用过一阵子还被天天教一遍会很烦。
 */
@Composable
private fun FavoritesHintCard(text: String, onDismiss: () -> Unit) {
    val dimens = TrackrTheme.dimens
    Surface(
        shape = RoundedCornerShape(SegmentedOuterRadius),
        color = TrackrTheme.cardContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = dimens.screenPadding)
    ) {
        Column(modifier = Modifier.padding(dimens.cardPadding)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = TrackrShape.pill,
                    color = CouiTheme.colorScheme.accentOnSurface.copy(alpha = 0.12f),
                    contentColor = CouiTheme.colorScheme.accentOnSurface,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.ic_star),
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(dimens.spaceM))
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = dimens.spaceM),
                horizontalArrangement = Arrangement.End
            ) {
                TrackrPillButton(
                    text = stringResource(BusRes.string.bus_favorites_hint_dismiss),
                    onClick = onDismiss,
                    modifier = Modifier.testTag(BusHomeTags.FAVORITES_HINT_DISMISS),
                )
            }
        }
    }
}

/** 空状态一句话：浅色容器里居中，比一行裸文字更有「这里还没内容」的体量感 */
@Composable
internal fun EmptyHint(text: String, action: (@Composable () -> Unit)? = null) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = TrackrTheme.dimens.screenPadding)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = TrackrTheme.dimens.cardPadding, vertical = TrackrTheme.dimens.spaceL)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            action?.invoke()
        }
    }
}
