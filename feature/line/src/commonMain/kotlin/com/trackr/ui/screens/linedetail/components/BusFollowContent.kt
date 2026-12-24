package com.trackr.ui.screens.linedetail.components

import com.trackr.core.designsystem.coui.tapThroughWhileScrolling
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import com.itos.coui.theme.CouiTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import com.trackr.core.designsystem.component.couiPressScale
import com.trackr.core.designsystem.coui.Button
import com.trackr.core.designsystem.coui.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.trackr.core.designsystem.coui.OutlinedButton
import com.trackr.core.designsystem.coui.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trackr.core.designsystem.resources.Res
import com.trackr.core.designsystem.resources.action_back
import com.trackr.core.designsystem.resources.ic_back
import com.trackr.core.designsystem.resources.ic_bus
import com.trackr.core.designsystem.resources.ic_chevron_right
import com.trackr.core.designsystem.theme.busColors
import com.trackr.core.domain.math.RouteProjectionMath
import com.trackr.core.model.BusLineDetail
import com.trackr.core.model.LiveBus
import com.trackr.core.model.sanitizePlateOrFleetNo
import com.trackr.feature.line.resources.Res as LineRes
import com.trackr.feature.line.resources.line_distance_to_wait_station
import com.trackr.feature.line.resources.line_follow_approaching
import com.trackr.feature.line.resources.line_follow_at_stop
import com.trackr.feature.line.resources.line_follow_eta
import com.trackr.feature.line.resources.line_follow_gone
import com.trackr.feature.line.resources.line_follow_heading
import com.trackr.feature.line.resources.line_follow_next
import com.trackr.feature.line.resources.line_follow_next_label
import com.trackr.feature.line.resources.line_follow_next_none
import com.trackr.feature.line.resources.line_follow_passed
import com.trackr.feature.line.resources.line_follow_speed
import com.trackr.feature.line.resources.line_follow_stops
import com.trackr.feature.line.resources.line_follow_stops_flow
import com.trackr.feature.line.resources.line_follow_title
import com.trackr.feature.line.resources.line_follow_track_bus
import com.trackr.feature.line.resources.line_follow_track_bus_hint
import com.trackr.feature.line.resources.line_follow_track_passed
import com.trackr.feature.line.resources.line_follow_tracking_bus
import com.trackr.feature.line.resources.line_follow_tracking_bus_hint
import com.trackr.feature.line.resources.line_follow_to_terminus
import com.trackr.feature.line.resources.line_follow_unknown_plate
import com.trackr.feature.line.resources.line_no_prediction
import com.trackr.ui.components.MetroTransferChip
import com.trackr.ui.components.StationNode
import com.trackr.ui.components.common.BusArrivalBadge
import com.trackr.ui.components.drawVerticalTrackLine
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * 单车跟随底部「追这辆车」（issue #52 下车提醒）的三种样子；[stopName] 是当前候车站（可以是下车站）。
 */
sealed interface FollowTrackAction {
    val stopName: String

    /** 还没追：点了只追这一辆到 [stopName] */
    data class Available(override val stopName: String) : FollowTrackAction

    /** 正在只追这一辆：点了结束 */
    data class Tracking(override val stopName: String) : FollowTrackAction

    /** 车已开过 [stopName]：不能追 */
    data class Passed(override val stopName: String) : FollowTrackAction
}

/**
 * 状态 3：单车跟随行程轴内容 (`BUS_FOLLOW`)
 * @param trackAction 底部「追这辆车」按钮；null = 不画（没选候车站、车已不在线上）
 */
@Composable
fun BusFollowContent(
    lineDetail: BusLineDetail,
    followedBus: LiveBus?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trackAction: FollowTrackAction? = null,
    onToggleTrackBus: () -> Unit = {},
    followUpRouteName: String? = null,
    hasFollowUpRoutes: Boolean = false,
    onOpenFollowUpPicker: () -> Unit = {}
) {
    val busColors = MaterialTheme.busColors

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        // 顶栏：返回按钮与车牌号
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val backSource = remember { MutableInteractionSource() }
            Surface(
                onClick = onBack,
                shape = CouiCapsuleShape,
                color = CouiTheme.colorScheme.container,
                contentColor = CouiTheme.colorScheme.onSurface,
                interactionSource = backSource,
                modifier = Modifier
                    .size(32.dp)
                    .couiPressScale(backSource, pressedScale = 0.88f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_back),
                        contentDescription = stringResource(Res.string.action_back),
                        tint = CouiTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                val followedPlate = followedBus?.let { sanitizePlateOrFleetNo(it.plateOrFleetNo) }?.ifBlank { null }
                Text(
                    text = stringResource(LineRes.string.line_follow_title, followedPlate ?: stringResource(LineRes.string.line_follow_unknown_plate)),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(LineRes.string.line_follow_heading, lineDetail.line.endStop),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (followedBus != null &&
                    (followedBus.crowdLevel != com.trackr.core.model.BusCrowdLevel.UNKNOWN || followedBus.vehicleTags.isNotEmpty())
                ) {
                    com.trackr.ui.components.common.BusFeatureBadges(
                        crowdLevel = followedBus.crowdLevel,
                        vehicleTags = followedBus.vehicleTags,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (followedBus == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(LineRes.string.line_follow_gone),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
            }
        } else {
            val stopsLeftToTerminus = (lineDetail.stops.size - followedBus.order).coerceAtLeast(0)

            // 统计概要卡（COUI 无描边柔底子块，与外层卡片拉开层次）
            Surface(
                shape = CouiShape(18.dp, 3f),
                color = CouiTheme.colorScheme.container,
                contentColor = CouiTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(LineRes.string.line_follow_to_terminus), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(stringResource(LineRes.string.line_follow_stops, stopsLeftToTerminus), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                    }
                    // 掌上公交不给时速（一直是 0），车来了停站时也是 0：和线路列表、到站页一样，没有时速就不画这一栏（#58）
                    if (followedBus.speedKmh > 0) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(LineRes.string.line_follow_speed), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${followedBus.speedKmh.toInt()} km/h", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(stringResource(LineRes.string.line_follow_eta), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val etaText = if (followedBus.etaSeconds > 0) RouteProjectionMath.formatEtaText(followedBus.etaSeconds) else stringResource(LineRes.string.line_no_prediction)
                        BusArrivalBadge(
                            text = etaText,
                            isHighlighted = followedBus.etaSeconds > 0
                        )
                    }
                }
            }

            val followDistance = RouteProjectionMath.formatDistanceText(followedBus.distanceToTargetMeters)
            if (followDistance.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(LineRes.string.line_distance_to_wait_station, followDistance),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(LineRes.string.line_follow_stops_flow),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            val scrollState = rememberScrollState()

            // 当选中的车辆位置发生变化时，平滑滚动使当前车辆所在站点居中可见
            LaunchedEffect(followedBus.order) {
                val currentIndex = (followedBus.order - 1).coerceAtLeast(0)
                val scrollOffset = ((currentIndex - 2).coerceAtLeast(0) * 110)
                scrollState.animateScrollTo(scrollOffset)
            }

            // 纵向行程节点流（展示已过站、当前接近站、未到站）
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .verticalScroll(scrollState)
            ) {
                lineDetail.stops.forEachIndexed { index, stop ->
                    val isPassed = stop.order < followedBus.order
                    val isCurrent = stop.order == followedBus.order
                    val isFirst = index == 0
                    val isLast = index == lineDetail.stops.size - 1
                    val isNextStop = stop.order == followedBus.order + 1

                    // 计算相邻站点轨道的严格连贯颜色，保证接缝处颜色严格一致无突变
                    val topTrackColor = if (stop.order <= followedBus.order) {
                        busColors.busPassedGray.copy(alpha = 0.35f)
                    } else {
                        busColors.routeTrackActive
                    }
                    val bottomTrackColor = if (stop.order < followedBus.order) {
                        busColors.busPassedGray.copy(alpha = 0.35f)
                    } else {
                        busColors.routeTrackActive
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawVerticalTrackLine(
                                isFirst = isFirst,
                                isLast = isLast,
                                topTrackColor = topTrackColor,
                                bottomTrackColor = bottomTrackColor,
                                centerX = 14.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 1. 左侧时间轴节点（单次测量，高度由整行撑开，轨道由 drawVerticalTrackLine 统一绘制）
                        Box(
                            modifier = Modifier.width(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCurrent) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .background(busColors.busArrivingAmber, CircleShape)
                                        .border(2.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = vectorResource(Res.drawable.ic_bus),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            } else {
                                StationNode(
                                    isSelected = false,
                                    isPassed = isPassed,
                                    isConditionStop = !stop.statusNote.isNullOrEmpty(),
                                    isSuspended = stop.isSuspended
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // 2. 站点右侧信息内容区
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 36.dp)
                                .padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 站点序号
                            Text(
                                text = stop.order.toString().padStart(2, '0'),
                                fontSize = 11.sp,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    isCurrent -> busColors.busArrivingAmber
                                    isPassed -> busColors.busPassedGray.copy(alpha = 0.6f)
                                    else -> busColors.routeTrackActive
                                },
                                modifier = Modifier.width(22.dp)
                            )

                            // 站点名称 + 可换乘的地铁线路（这站能换哪条线，跟着车走的时候也该看得见）
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = stop.name,
                                    fontSize = if (isCurrent) 14.sp else 13.sp,
                                    fontWeight = if (isCurrent) FontWeight.Bold else if (!isPassed) FontWeight.Medium else FontWeight.Normal,
                                    color = when {
                                        isCurrent -> busColors.busArrivingAmber
                                        isPassed -> busColors.busPassedGray
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                stop.metroTransfers.take(2).forEach { transfer ->
                                    MetroTransferChip(transfer)
                                }
                            }

                            // 右侧状态指示与徽标（复用 BusArrivalBadge 统一组件）
                            when {
                                isCurrent -> {
                                    BusArrivalBadge(
                                        text = if (followedBus.isArrived) stringResource(LineRes.string.line_follow_at_stop) else stringResource(LineRes.string.line_follow_approaching),
                                        isHighlighted = true
                                    )
                                }
                                isNextStop -> {
                                    BusArrivalBadge(
                                        text = stringResource(LineRes.string.line_follow_next),
                                        isHighlighted = false
                                    )
                                }
                                isPassed -> {
                                    Text(
                                        text = stringResource(LineRes.string.line_follow_passed),
                                        fontSize = 11.sp,
                                        color = busColors.busPassedGray.copy(alpha = 0.5f),
                                        modifier = Modifier.padding(end = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (trackAction != null) {
            Spacer(modifier = Modifier.height(12.dp))
            FollowTrackButton(
                action = trackAction,
                onClick = onToggleTrackBus,
                followUpRouteName = followUpRouteName,
                hasFollowUpRoutes = hasFollowUpRoutes,
                onOpenFollowUpPicker = onOpenFollowUpPicker
            )
        }
    }
}

@Composable
private fun FollowTrackButton(
    action: FollowTrackAction,
    onClick: () -> Unit,
    followUpRouteName: String? = null,
    hasFollowUpRoutes: Boolean = false,
    onOpenFollowUpPicker: () -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        when (action) {
            is FollowTrackAction.Available -> Button(
                onClick = onClick,
                shape = CouiCapsuleShape,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(
                    text = stringResource(LineRes.string.line_follow_track_bus, action.stopName),
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            is FollowTrackAction.Tracking -> OutlinedButton(
                onClick = onClick,
                shape = CouiCapsuleShape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(
                    text = stringResource(LineRes.string.line_follow_tracking_bus),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            is FollowTrackAction.Passed -> Unit
        }
        if (hasFollowUpRoutes && action !is FollowTrackAction.Passed) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = CouiShape(16.dp, 3f),
                color = CouiTheme.colorScheme.container,
                contentColor = CouiTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenFollowUpPicker)
                    .tapThroughWhileScrolling(onClick = onOpenFollowUpPicker)
                    .testTag("row_follow_up_route")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(LineRes.string.line_follow_next_label),
                        fontSize = 13.sp,
                        color = CouiTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = followUpRouteName ?: stringResource(LineRes.string.line_follow_next_none),
                        fontSize = 13.sp,
                        fontWeight = if (followUpRouteName != null) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (followUpRouteName != null) {
                            CouiTheme.colorScheme.controlAccent
                        } else {
                            CouiTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_chevron_right),
                        contentDescription = null,
                        tint = CouiTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = when (action) {
                is FollowTrackAction.Available -> stringResource(LineRes.string.line_follow_track_bus_hint, action.stopName)
                is FollowTrackAction.Tracking -> stringResource(LineRes.string.line_follow_tracking_bus_hint, action.stopName)
                is FollowTrackAction.Passed -> stringResource(LineRes.string.line_follow_track_passed, action.stopName)
            },
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
