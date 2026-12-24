package com.trackr.feature.bus.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Icon
import com.trackr.core.designsystem.coui.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import com.trackr.core.designsystem.coui.Surface
import com.trackr.core.designsystem.coui.tapThroughWhileScrolling
import androidx.compose.material3.Text
import com.trackr.core.designsystem.coui.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.trackr.core.designsystem.resources.Res
import com.trackr.core.designsystem.resources.action_relocate
import com.trackr.core.designsystem.resources.action_retry
import com.trackr.core.designsystem.resources.ic_chevron_right
import com.trackr.core.designsystem.resources.ic_my_location
import com.trackr.core.designsystem.theme.TrackrShape
import com.trackr.core.designsystem.theme.TrackrTheme
import com.trackr.core.designsystem.theme.item
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.theme.CouiTheme
import com.trackr.feature.bus.resources.Res as BusRes
import com.trackr.feature.bus.resources.bus_nearby_empty
import com.trackr.feature.bus.resources.bus_nearby_stop_detail
import com.trackr.feature.bus.resources.bus_nearby_city_mismatch
import com.trackr.feature.bus.resources.bus_nearby_title
import com.trackr.ui.components.arrival.LineBadge
import com.trackr.ui.components.arrival.arrivalToneColor
import com.trackr.ui.components.sort.LineSortToggle
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** 站与站之间的缝：比组内 2dp 宽，读起来才是两组卡而不是一整块板 */
private val NearbyCardGap = 8.dp

/**
 * 「附近」：固定 6 个站，每个站一张卡，站名一行点进站点页，下面每条线一行点进线路页。
 * 卡里的线不多，用 Column 不用 Lazy（§4.3）。
 */
internal fun LazyListScope.nearbySection(state: BusHomeUiState, onEvent: (BusHomeEvent) -> Unit) {
    // 定位在外地时先提醒一句再列附近的站：不然用户看到的是「别的城市的站」却不知道为什么
    state.cityMismatch?.let { located ->
        item(key = "nearby_city_mismatch", contentType = "city_mismatch") {
            CityMismatchCard(
                locatedCityName = located.cityName,
                onClick = { onEvent(BusHomeEvent.SwitchToLocatedCity(located)) }
            )
        }
    }

    item(key = "nearby_header", contentType = "section_header") {
        SectionHeader(
            title = stringResource(BusRes.string.bus_nearby_title),
            modifier = Modifier.testTag(BusHomeTags.NEARBY_HEADER),
            trailing = if (state.nearbyCards.isNotEmpty()) {
                {
                    LineSortToggle(
                        sortByArrival = state.sortNearbyByArrival,
                        onChange = { onEvent(BusHomeEvent.SetNearbySortByArrival(it)) }
                    )
                }
            } else {
                null
            }
        )
    }

    when {
        state.nearbyCards.isEmpty() && state.isBusy -> item(key = "nearby_loading", contentType = "loading") {
            LoadingPlaceholder()
        }

        // 加载失败且一个站都没有：把原因说出来（不然静默显示「附近暂无站点」，像附近真的没站）
        state.nearbyCards.isEmpty() && state.nearbyError != null ->
            item(key = "nearby_error", contentType = "empty_hint") {
                EmptyHint(text = state.nearbyError) {
                    TextButton(onClick = { onEvent(BusHomeEvent.Refresh) }) {
                        Text(stringResource(Res.string.action_retry))
                    }
                }
            }

        state.nearbyCards.isEmpty() -> item(key = "nearby_empty", contentType = "empty_hint") {
            EmptyHint(text = stringResource(BusRes.string.bus_nearby_empty)) {
                TextButton(onClick = { onEvent(BusHomeEvent.RetryLocation) }) {
                    Text(stringResource(Res.string.action_relocate))
                }
            }
        }

        // 每个站连同它的各路公交独立作为 LazyColumn 懒加载项，保持与 COUI Group 相同的 16dp 卡片间距
        else -> itemsIndexed(
            items = state.nearbyCards,
            key = { _, stop -> "nearby_${stop.key}" },
            contentType = { _, _ -> "nearby_stop" },
        ) { index, stop ->
            NearbyStopCard(
                stop = stop,
                topSpacing = if (index == 0) CouiPageDefaults.groupSpacing else 8.dp,
                onOpenStop = { onEvent(BusHomeEvent.OpenStop(stop.open)) },
                onOpenLine = { line -> onEvent(BusHomeEvent.OpenLine(line.open)) }
            )
        }
    }
}

/**
 * 「您似乎在…，点击此处切换城市」：看到的城市和人在的城市不是一个时，压在「附近」上方。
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

/** 加载占位：COUI 风格的圆形进度指示器 */
@Composable
internal fun LoadingPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = TrackrTheme.dimens.space2xl),
        contentAlignment = Alignment.Center
    ) {
        LoadingIndicator(
            modifier = Modifier.size(40.dp),
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun NearbyStopCard(
    stop: NearbyStopUi,
    topSpacing: androidx.compose.ui.unit.Dp,
    onOpenStop: () -> Unit,
    onOpenLine: (NearbyLineUi) -> Unit
) {
    val pageColors = CouiPageDefaults.themeColors()
    // 一个站 = 一张 COUI 设置页同款分组大卡片：站名行 + 每条线路行，行间用 COUI 细分隔线；
    // 水平边距 / 24dp 连续曲率圆角 / 卡片底色完全沿用 CouiPageDefaults，上边距配合 LazyColumn 的 8dp spacedBy 保持 16dp 组间距。
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = topSpacing)
            .testTag(BusHomeTags.nearbyStop(stop.key))
            .padding(horizontal = CouiPageDefaults.horizontalMargin)
            .clip(CouiPageDefaults.shape)
            .background(pageColors.card),
    ) {
        NearbyStopHeaderRow(stop = stop, onClick = onOpenStop)
        stop.lines.forEach { line ->
            Divider()
            NearbyLineRow(line = line, onClick = { onOpenLine(line) })
        }
    }
}

/** 站名行：站名 + 距离/线路数，行尾一个浅色圆形箭头（COUI 列表行排版）。 */
@Composable
private fun NearbyStopHeaderRow(stop: NearbyStopUi, onClick: () -> Unit) {
    val dimens = TrackrTheme.dimens
    val pageColors = CouiPageDefaults.themeColors()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .tapThroughWhileScrolling(onClick = onClick)
            .padding(
                start = CouiPageDefaults.rowPadding,
                end = CouiPageDefaults.rowPadding,
                top = 12.dp,
                bottom = 12.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stop.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = pageColors.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (stop.meta.isNotBlank()) {
                Text(
                    text = stop.meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = pageColors.summary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(dimens.spaceS))
        Surface(
            shape = TrackrShape.pill,
            color = CouiTheme.colorScheme.container,
            contentColor = pageColors.summary,
            modifier = Modifier.size(32.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_chevron_right),
                    contentDescription = stringResource(BusRes.string.bus_nearby_stop_detail),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/** 上下两行：「325 → 科技园」一行，「4 分钟 · 2 站」一行（右对齐）。
 *  线路名可能很长（如「盘龙大观园河西旅游专线」），挤一行会把终点方向压没；
 *  名字在自己的格子里省略，终点和到站信息都留得住。 */
@Composable
private fun NearbyLineRow(line: NearbyLineUi, onClick: () -> Unit) {
    val dimens = TrackrTheme.dimens
    val pageColors = CouiPageDefaults.themeColors()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .tapThroughWhileScrolling(onClick = onClick)
            .padding(horizontal = CouiPageDefaults.rowPadding, vertical = 12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            LineBadge(name = line.lineName, modifier = Modifier.widthIn(max = 200.dp))
            Spacer(modifier = Modifier.width(dimens.spaceM))
            Text(
                text = line.direction,
                style = MaterialTheme.typography.bodyMedium,
                color = pageColors.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(dimens.spaceS))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = line.arrival.big,
                style = MaterialTheme.typography.item,
                color = arrivalToneColor(line.arrival.tone),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (line.arrival.small.isNotBlank()) {
                Spacer(modifier = Modifier.width(dimens.spaceS))
                Text(
                    text = line.arrival.small,
                    style = MaterialTheme.typography.bodySmall,
                    color = pageColors.summary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
