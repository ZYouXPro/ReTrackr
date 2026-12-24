package com.trackr.ui.components.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.theme.CouiTheme
import com.trackr.core.designsystem.theme.TrackrTheme
import com.trackr.core.model.BusCrowdLevel
import com.trackr.core.model.BusLineDirection
import com.trackr.core.model.displayLineName

/** 拥挤度语义色：不拥挤=绿、适中=橙、拥挤/满载=红 */
@Composable
fun busCrowdColor(level: BusCrowdLevel): Color = when (level) {
    BusCrowdLevel.COMFORTABLE -> TrackrTheme.colors.go
    BusCrowdLevel.MODERATE -> TrackrTheme.colors.warn
    BusCrowdLevel.CROWDED, BusCrowdLevel.FULL -> MaterialTheme.colorScheme.error
    BusCrowdLevel.UNKNOWN -> Color.Transparent
}

/** 车标里的小圆点：只表示拥挤度，不占宽度 */
@Composable
fun BusCrowdDot(
    level: BusCrowdLevel,
    modifier: Modifier = Modifier,
    size: Dp = 6.dp,
) {
    if (level == BusCrowdLevel.UNKNOWN) return
    Box(
        modifier = modifier
            .size(size)
            .background(busCrowdColor(level), CircleShape)
    )
}

private val BusBadgeShape = RoundedCornerShape(8.dp)

/** 车内拥挤度标签：「不拥挤 / 适中 / 拥挤 / 满载」，未知不画 */
@Composable
fun BusCrowdBadge(level: BusCrowdLevel, modifier: Modifier = Modifier) {
    if (level == BusCrowdLevel.UNKNOWN) return
    val color = busCrowdColor(level)
    Text(
        text = level.label,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = color,
        maxLines = 1,
        modifier = modifier
            .background(color.copy(alpha = 0.12f), BusBadgeShape)
            .padding(horizontal = 5.dp, vertical = 1.dp),
    )
}

/** 车辆 / 线路小标签：无障碍等特色标签用强调色，其余用中性色 */
@Composable
fun BusTagBadge(
    tag: String,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
) {
    if (tag.isBlank()) return
    val scheme = CouiTheme.colorScheme
    val content = if (emphasized) scheme.accentOnSurface else scheme.onSurfaceVariant
    val container = if (emphasized) scheme.accentOnSurface.copy(alpha = 0.12f) else scheme.onSurface.copy(alpha = 0.06f)
    Text(
        text = tag,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Medium,
        color = content,
        maxLines = 1,
        modifier = modifier
            .background(container, BusBadgeShape)
            .padding(horizontal = 5.dp, vertical = 1.dp),
    )
}

/** 一辆车的拥挤度 + 车辆标签（无障碍 / 铛铛车 等），无数据时不占位 */
@Composable
fun BusFeatureBadges(
    crowdLevel: BusCrowdLevel,
    vehicleTags: List<String>,
    modifier: Modifier = Modifier,
    maxVehicleTags: Int = 2,
) {
    val tags = vehicleTags.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(maxVehicleTags)
    if (crowdLevel == BusCrowdLevel.UNKNOWN && tags.isEmpty()) return
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BusCrowdBadge(crowdLevel)
        tags.forEach { tag ->
            BusTagBadge(tag = tag, emphasized = tag.contains("无障碍"))
        }
    }
}

/**
 * 线路级标签：上游 lineDisplayTags + 线路名里的「敬老」（福州 121路敬老、莆田 1路敬老 等）。
 */
fun lineDisplayTagsOf(line: BusLineDirection): List<String> = buildList {
    addAll(line.lineTags)
    if (line.name.contains("敬老") || line.displayLineName.contains("敬老")) add("敬老专线")
}.map { it.trim() }.filter { it.isNotBlank() }.distinct()

@Composable
fun BusLineTags(tags: List<String>, modifier: Modifier = Modifier) {
    val visible = tags.map { it.trim() }.filter { it.isNotBlank() }.distinct()
    if (visible.isEmpty()) return
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        visible.forEach { tag -> BusTagBadge(tag = tag, emphasized = true) }
    }
}
