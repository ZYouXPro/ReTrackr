package com.trackr.ui.screens.routeplan.panel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.trackr.core.designsystem.resources.Res
import com.trackr.core.designsystem.resources.action_favorite
import com.trackr.core.designsystem.resources.action_start_tracking
import com.trackr.core.designsystem.resources.ic_play
import com.trackr.core.designsystem.resources.ic_star
import com.trackr.core.model.AmapTransitSchemeResult
import com.trackr.core.model.CandidateLine
import com.trackr.core.model.GroupTrackingSessionState
import com.trackr.feature.route.resources.Res as RouteRes
import com.trackr.feature.route.resources.route_leg_n
import com.trackr.feature.route.resources.route_minutes
import com.trackr.feature.route.resources.route_scheme_or
import com.trackr.ui.screens.favoritesgroup.components.legLineColor
import com.trackr.ui.screens.routeplan.SchemeTabUi
import com.trackr.ui.screens.routeplan.departArriveText
import com.trackr.ui.screens.routeplan.planSegments
import com.trackr.ui.screens.routeplan.schemeSummaryText
import com.trackr.ui.screens.routeplan.schemeTransferText
import kotlin.time.Clock
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * 方案面板的**页签行**：最多 3 个方案（最快 / 少换乘 / 少走路），一直可见，点一下切换。
 *
 * 无极调节下它是常驻头部的唯一内容：面板被拖到最矮时，用户还能看见「有几个方案、选的是哪个」。
 */
@Composable
internal fun SchemeTabs(
    tabs: List<SchemeTabUi>,
    pagerState: PagerState,
    onSelectScheme: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        tabs.forEachIndexed { index, tab ->
            SchemeTab(
                tab = tab,
                selected = pagerState.currentPage == index,
                onClick = { onSelectScheme(index) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("scheme_tab_$index")
            )
        }
    }
}

/**
 * 面板正文（滚动区里的部分）：当前方案的「出发 · 到」+ 走向条 + 每一段的线路 + 收藏 / 开始追踪。
 *
 * 分钟和摘要已由常驻头部写过，这里不重复。整块会被放进 verticalScroll，
 * 面板压矮时靠滚动看全，不会被裁。
 */
@Composable
internal fun SchemePanel(
    tabs: List<SchemeTabUi>,
    pagerState: PagerState,
    trackingSession: GroupTrackingSessionState?,
    onSelectScheme: (Int) -> Unit,
    onLineClick: (CandidateLine) -> Unit,
    onSaveFavorite: () -> Unit,
    onStartTracking: (AmapTransitSchemeResult) -> Unit,
    onConfirmBoarded: () -> Unit,
    onStopTracking: () -> Unit,
    modifier: Modifier = Modifier,
    nowMillis: () -> Long = { Clock.System.now().toEpochMilliseconds() }
) {
    // 出发时间按拿到方案的那一刻算（和原来一样，方案变了才重算）
    val planNowMillis = remember(tabs) { nowMillis() }
    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("scheme_pager"),
            verticalAlignment = Alignment.Top,
            pageSpacing = 16.dp
        ) { page ->
            tabs.getOrNull(page)?.let { tab ->
                SchemeDetails(
                    page = page,
                    scheme = tab.scheme,
                    nowMillis = planNowMillis,
                    onLineClick = onLineClick
                )
            }
        }

        // 分页点已删：上面那排页签本身就是选中指示器，同一件事不再放两个入口
        Spacer(modifier = Modifier.height(14.dp))

        SchemeActions(
            current = tabs.getOrNull(pagerState.currentPage)?.scheme,
            trackingSession = trackingSession,
            onSaveFavorite = onSaveFavorite,
            onStartTracking = onStartTracking,
            onConfirmBoarded = onConfirmBoarded,
            onStopTracking = onStopTracking
        )
    }
}

/** 收藏 / 开始追踪；正在追当前方案时换成追踪状态条 */
@Composable
private fun SchemeActions(
    current: AmapTransitSchemeResult?,
    trackingSession: GroupTrackingSessionState?,
    onSaveFavorite: () -> Unit,
    onStartTracking: (AmapTransitSchemeResult) -> Unit,
    onConfirmBoarded: () -> Unit,
    onStopTracking: () -> Unit
) {
    val isTrackingCurrent = trackingSession != null && !trackingSession.isCompleted &&
        current != null && trackingSession.groupId == current.group.id
    if (isTrackingCurrent) {
        TrackingStatusBar(
            session = trackingSession,
            onConfirmBoarded = onConfirmBoarded,
            onStopTracking = onStopTracking
        )
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onSaveFavorite,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("btn_save_favorite")
            ) {
                Icon(vectorResource(Res.drawable.ic_star), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(Res.string.action_favorite), fontWeight = FontWeight.Bold)
            }
            // 只追踪这一次，不收藏（规划出来的多半是临时走一趟）
            Button(
                onClick = { current?.let(onStartTracking) },
                enabled = current != null,
                modifier = Modifier
                    .weight(2f)
                    .height(48.dp)
                    .testTag("btn_start_monitor")
            ) {
                Icon(vectorResource(Res.drawable.ic_play), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(Res.string.action_start_tracking), fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** 一个方案标签：名字（最快 / 少换乘 / 少走路）+ 分钟 + 换乘 */
@Composable
private fun SchemeTab(
    tab: SchemeTabUi,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = tab.scheme
    val subColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = tab.label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("scheme_tab_label")
            )
            Text(
                text = stringResource(RouteRes.string.route_minutes, scheme.durationMinutes),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = schemeTransferText(scheme),
                style = MaterialTheme.typography.labelSmall,
                color = subColor,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SchemeDetails(
    page: Int,
    scheme: AmapTransitSchemeResult,
    nowMillis: Long,
    onLineClick: (CandidateLine) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // 分钟、出发 · 到、摘要都在常驻的头部写过了，这里不重复，只放走向条和每一段
        SegmentBar(segments = remember(scheme) { planSegments(scheme) })

        scheme.group.legs.forEachIndexed { legIndex, leg ->
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(RouteRes.string.route_leg_n, legIndex + 1),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                leg.candidateLines.forEachIndexed { lineIndex, line ->
                    val isMain = lineIndex == 0
                    Surface(
                        onClick = { onLineClick(line) },
                        shape = MaterialTheme.shapes.small,
                        color = if (isMain) legLineColor(legIndex) else MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.testTag("scheme_line_chip_${line.lineName}")
                    ) {
                        Text(
                            text = if (isMain) line.lineName else stringResource(RouteRes.string.route_scheme_or, line.lineName),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = when {
                                !isMain -> MaterialTheme.colorScheme.onSurfaceVariant
                                legIndex == 0 -> MaterialTheme.colorScheme.onPrimary
                                else -> MaterialTheme.colorScheme.surface
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}
