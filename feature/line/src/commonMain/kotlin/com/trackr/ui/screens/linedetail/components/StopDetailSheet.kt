package com.trackr.ui.screens.linedetail.components

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.trackr.core.designsystem.coui.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trackr.core.designsystem.component.TrackrBottomSheet
import com.trackr.core.designsystem.coui.rememberSheetDismissThen
import com.trackr.core.designsystem.theme.TrackrTheme
import com.trackr.core.model.BusStop
import com.trackr.core.model.MetroTransfer
import com.trackr.feature.line.resources.Res as LineRes
import com.trackr.feature.line.resources.line_stop_sheet_map
import com.trackr.feature.line.resources.line_stop_sheet_map_desc
import com.trackr.feature.line.resources.line_stop_sheet_metro
import com.trackr.feature.line.resources.line_stop_sheet_same_stop_lines
import com.trackr.feature.line.resources.line_stop_sheet_same_stop_lines_desc
import com.trackr.ui.components.MetroTransferChip
import com.trackr.ui.icons.TrackrIcons
import org.jetbrains.compose.resources.stringResource

/**
 * 再点一次走向条上已经选中的那一站弹出来的详情层。
 *
 * 为什么要有它：选站本身已经能把这一站的到站算准，但如果用户想问「这站还有哪几路车」
 * 或者「怎么走过去」，原来的界面上没有入口——只能记住站名再回首页搜一遍。
 *
 * 标题是站名，站名下直接写能换乘几号线（这一站能不能换地铁是选址时最关键的一条信息）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StopDetailSheet(
    stop: BusStop,
    onOpenSameStopLines: () -> Unit,
    onNavigateToMap: () -> Unit,
    onDismiss: () -> Unit
) {
    val dimens = TrackrTheme.dimens
    TrackrBottomSheet(
        onDismissRequest = onDismiss,
        title = stop.name,
    ) {
        // 必须在面板内容里取，才能拿到面板提供的退场动画入口
        val dismissThen = rememberSheetDismissThen()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = dimens.spaceXl)
                .padding(bottom = dimens.spaceXl)
        ) {
            if (stop.metroTransfers.isNotEmpty()) {
                Spacer(modifier = Modifier.height(dimens.spaceS))
                Text(
                    text = stringResource(LineRes.string.line_stop_sheet_metro, stopSheetMetroSummary(stop.metroTransfers)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(dimens.spaceM))
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(dimens.spaceS),
                    verticalArrangement = Arrangement.spacedBy(dimens.spaceS)
                ) {
                    stop.metroTransfers.forEach { MetroTransferChip(it) }
                }
            }
            Spacer(modifier = Modifier.height(dimens.spaceL))
            StopSheetAction(
                icon = TrackrIcons.Swap,
                title = stringResource(LineRes.string.line_stop_sheet_same_stop_lines),
                subtitle = stringResource(LineRes.string.line_stop_sheet_same_stop_lines_desc),
                onClick = { dismissThen { onOpenSameStopLines() } }
            )
            Spacer(modifier = Modifier.height(dimens.spaceM))
            StopSheetAction(
                icon = TrackrIcons.Navigation,
                title = stringResource(LineRes.string.line_stop_sheet_map),
                subtitle = stringResource(LineRes.string.line_stop_sheet_map_desc),
                onClick = { dismissThen { onNavigateToMap() } }
            )
        }
    }
}

/**
 * 站名下面那句「本站可以换乘 1号线、2号线」。
 *
 * 用线路名的短写（去掉「地铁」前缀），「地铁1号线、地铁2号线」连读太啰嗦；
 * 超过 4 条时截断——一个站挂五六条线的情况极少，写全反而读不完。
 */
internal fun stopSheetMetroSummary(transfers: List<MetroTransfer>, maxShown: Int = 4): String =
    transfers.take(maxShown).joinToString("、") { it.shortName }

@Composable
private fun StopSheetAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val dimens = TrackrTheme.dimens
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = dimens.cardPadding, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(dimens.spaceM))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = TrackrIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
