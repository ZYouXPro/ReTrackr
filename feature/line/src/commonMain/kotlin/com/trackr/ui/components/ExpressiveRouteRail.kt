package com.trackr.ui.components

import com.itos.coui.shape.CouiShape
import com.itos.coui.theme.CouiColor
import com.itos.coui.theme.CouiPresets
import com.itos.coui.theme.CouiTheme
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.trackr.core.designsystem.coui.Surface
import com.trackr.core.designsystem.coui.tapThroughWhileScrolling
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trackr.core.designsystem.rail.RailDirection
import com.trackr.core.designsystem.rail.drawRailBusMarker
import com.trackr.core.designsystem.rail.drawVerticalRailTrack
import com.trackr.core.designsystem.resources.Res
import com.trackr.core.designsystem.resources.ic_accessible
import com.trackr.core.designsystem.resources.ic_bus
import com.trackr.core.designsystem.theme.BusSemanticColors
import com.trackr.core.designsystem.theme.TrackrTheme
import com.trackr.core.designsystem.theme.busColors
import com.trackr.core.designsystem.theme.extendedColors
import com.trackr.core.model.BusStop
import com.trackr.core.model.LiveBus
import com.trackr.core.model.MetroTransfer
import com.trackr.core.model.SegmentTrafficLevel
import com.trackr.core.model.sanitizePlateOrFleetNo
import com.trackr.ui.components.common.BusCrowdDot
import com.trackr.ui.screens.linedetail.components.overflowMarquee
import com.trackr.feature.line.resources.Res as LineRes
import com.trackr.feature.line.resources.line_arrived
import com.trackr.feature.line.resources.line_rail_bus
import com.trackr.feature.line.resources.line_rail_waiting
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

// 第 20 步：挪到 commonMain，只保留纵向时间轴（横向走向条与 RouteRailLayoutMode 已删除）

/**
 * 车是否真的跑在 A→B 之间（有可信坐标、还没到站）。
 *
 * 只有这种车的位置才值得画在两站之间、并在轨道上打箭头：坐标缺失时上游一律给
 * `segmentProgress = 1.0`，把它画在中间等于编了个位置出来。
 */
internal val LiveBus.isInTransit: Boolean
    get() = hasValidProgress && !isArrived

/** 站间轨道段高度（这一段没有在途车辆时） */
private val RailSegmentHeight = 16.dp

/** 站间轨道段高度（有车跑在这一段时）：给车标让出一行，位置按进度落在段内 */
private val RailSegmentWithBusHeight = 40.dp

/** 站间车标高度 */
private val RailTransitChipHeight = 18.dp

/** 站序号列宽 */
private val RailOrderColumnWidth = 26.dp

/** 轨道列宽 */
private val RailTrackColumnWidth = 28.dp

/** 站行/轨道段的左右留白 */
private val RailRowPadding = 8.dp

/**
 * 车牌简写转换函数：
 * 车牌号（如“桂K03853D”）在窄列宽走向条上提取核心号码（如“3853”），自编号（如“430”）保留；
 * 若无有效车牌/自编号则显示“在途”。
 */
fun formatBusChipShortText(plateOrFleetNo: String): String {
    val clean = sanitizePlateOrFleetNo(plateOrFleetNo)
    if (clean.isBlank()) return "在途"
    val hasChinese = clean.any { it in '\u4e00'..'\u9fa5' }
    return if (hasChinese) {
        val alphanum = clean.filter { it.isLetterOrDigit() }
        val suffix = alphanum.dropWhile { it.isLetter() }
        suffix.trimStart('0').ifEmpty { clean }
    } else {
        clean
    }
}

/**
 * 纵向时间轴实时公交走向条（普通 Column 版，站点不多或外层不需要懒加载时用）
 *
 * - 候车站呼吸高亮胶囊与「候车中」标签，条件停靠站空心描边节点
 * - 每站右侧展示停靠/接近本站的车辆小标签
 * - 外层是 LazyColumn 时请改用 [routeRailItems]
 */
@Composable
fun ExpressiveRouteRail(
    stops: List<BusStop>,
    buses: List<LiveBus>,
    selectedStop: BusStop?,
    selectedBusId: String? = null,
    onSelectStop: (BusStop) -> Unit,
    onSelectBus: (LiveBus) -> Unit,
    modifier: Modifier = Modifier,
    segmentTrafficByFromOrder: Map<Int, SegmentTrafficLevel> = emptyMap()
) {
    if (stops.isEmpty()) return

    // 循环前一次性对车辆按站序分组，实现 O(1) 查找并避免在 50+ 站点循环中重复 filter 与 remember 槽位开销
    val busesByOrder = remember(buses) {
        buses.groupBy { it.order }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        stops.indices.forEach { index ->
            RouteRailStopItem(
                stops = stops,
                index = index,
                busesByOrder = busesByOrder,
                selectedOrder = selectedStop?.order,
                selectedBusId = selectedBusId,
                onSelectStop = onSelectStop,
                onSelectBus = onSelectBus,
                segmentTrafficByFromOrder = segmentTrafficByFromOrder
            )
        }
    }
}

/**
 * 纵向时间轴走向条的 LazyList 版：一站一个 item（站行 + 到下一站的轨道段），
 * 让整页 LazyColumn 只组合可见站点。
 *
 * @param busesByOrder 车辆按 [LiveBus.order] 分组（调用方 remember 好再传）
 * @param selectedOrder 候车站站序，null 视为未选（轨道全绿）
 */
fun LazyListScope.routeRailItems(
    stops: List<BusStop>,
    busesByOrder: Map<Int, List<LiveBus>>,
    selectedOrder: Int?,
    selectedBusId: String?,
    onSelectStop: (BusStop) -> Unit,
    onSelectBus: (LiveBus) -> Unit,
    segmentTrafficByFromOrder: Map<Int, SegmentTrafficLevel> = emptyMap()
) {
    items(
        count = stops.size,
        // 按下标做 key：个别数据源的站表可能有重复站序，用站序做 key 会让 LazyColumn 崩溃
        key = { index -> "rail_$index" },
        contentType = { "rail_stop" }
    ) { index ->
        RouteRailStopItem(
            stops = stops,
            index = index,
            busesByOrder = busesByOrder,
            selectedOrder = selectedOrder,
            selectedBusId = selectedBusId,
            onSelectStop = onSelectStop,
            onSelectBus = onSelectBus,
            segmentTrafficByFromOrder = segmentTrafficByFromOrder,
            modifier = Modifier.padding(
                start = 16.dp,
                end = 16.dp,
                top = if (index == 0) 8.dp else 0.dp,
                bottom = if (index == stops.size - 1) 8.dp else 0.dp
            )
        )
    }
}

/**
 * 站序 [order] 在 [routeRailItems] 里的 0-based item 下标（不含调用方在前面放的其他 item）。
 * 找不到该站序时按 order - 1 夹到合法范围。
 */
fun routeRailItemIndex(stops: List<BusStop>, order: Int): Int {
    val index = stops.indexOfFirst { it.order == order }
    if (index >= 0) return index
    return (order - 1).coerceIn(0, (stops.size - 1).coerceAtLeast(0))
}

/**
 * 走向条单站 item：站行 + 到下一站的轨道连接段（末站没有）
 */
@Composable
private fun RouteRailStopItem(
    stops: List<BusStop>,
    index: Int,
    busesByOrder: Map<Int, List<LiveBus>>,
    selectedOrder: Int?,
    selectedBusId: String?,
    onSelectStop: (BusStop) -> Unit,
    onSelectBus: (LiveBus) -> Unit,
    modifier: Modifier = Modifier,
    segmentTrafficByFromOrder: Map<Int, SegmentTrafficLevel> = emptyMap()
) {
    val busColors = MaterialTheme.busColors
    val trafficColors = rememberTrafficColors()
    val hasTraffic = remember(segmentTrafficByFromOrder) {
        segmentTrafficByFromOrder.hasKnownTraffic()
    }
    val stop = stops[index]
    val currentSelectedOrder = selectedOrder ?: 1
    val isSelected = stop.order == selectedOrder
    val isPassed = stop.order < currentSelectedOrder
    val isLast = index == stops.size - 1
    val isFirst = index == 0

    // 计算该站点上方和下方轨道的连贯颜色，保证相邻站点接缝处颜色严格一致
    val topTrackColor = if (index > 0) {
        val prev = stops[index - 1]
        getRouteSegmentColor(
            fromOrder = prev.order,
            toOrder = stop.order,
            currentSelectedOrder = currentSelectedOrder,
            busColors = busColors,
            trafficLevel = segmentTrafficByFromOrder[prev.order] ?: SegmentTrafficLevel.UNKNOWN,
            trafficColors = trafficColors
        )
    } else {
        busColors.routeTrackActive
    }
    val bottomTrackColor = if (!isLast) {
        getRouteSegmentColor(
            fromOrder = stop.order,
            toOrder = stops[index + 1].order,
            currentSelectedOrder = currentSelectedOrder,
            busColors = busColors,
            trafficLevel = segmentTrafficByFromOrder[stop.order] ?: SegmentTrafficLevel.UNKNOWN,
            trafficColors = trafficColors
        )
    } else {
        busColors.routeTrackActive
    }

    // 跑在「上一站 → 本站」之间的车挂在上面的轨道段上（见上一个 item），本站只留停靠/即将到站的车；
    // 首站没有上一段可挂，保持原样挂在站行上，否则这辆车会凭空消失
    val stationBuses = busesByOrder[stop.order].orEmpty().filterNot { it.isInTransit && !isFirst }
    // 跑在「本站 → 下一站」之间的车，挂到下面的轨道段上，位置才能落在两站之间
    val transitBuses = if (isLast) {
        emptyList()
    } else {
        busesByOrder[stops[index + 1].order].orEmpty().filter { it.isInTransit }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        VerticalTimelineRow(
            stop = stop,
            isSelected = isSelected,
            isPassed = isPassed,
            isFirst = isFirst,
            isLast = isLast,
            topTrackColor = topTrackColor,
            bottomTrackColor = bottomTrackColor,
            // 查找停靠或正在接近本站的在途车辆：O(1) Map 查找
            stationBuses = stationBuses,
            selectedBusId = selectedBusId,
            hasTraffic = hasTraffic,
            onSelectStop = { onSelectStop(stop) },
            onSelectBus = onSelectBus
        )

        // 站点之间的轨道连接段：一条完整的线，在途车辆按进度落在段内，并画一个行进方向箭头
        if (!isLast) {
            VerticalTrackSegment(
                segmentColor = bottomTrackColor,
                transitBuses = transitBuses,
                selectedBusId = selectedBusId,
                hasTraffic = hasTraffic,
                onSelectBus = onSelectBus
            )
        }
    }
}

/**
 * 候车站高亮呼吸脉冲光晕子组件（仅在 isSelected == true 时实例化；窗口失焦/被 Sheet 覆盖时自动暂停动画，
 * 避免后台持续重绘主窗口触发跨窗口 11-pass Kawase 模糊风暴）。
 */
@Composable
private fun SelectedStationPulseHalo() {
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    val pulseScaleState = if (windowFocused) {
        val pulseTransition = rememberInfiniteTransition(label = "node_pulse")
        pulseTransition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_scale"
        )
    } else {
        null
    }

    Box(
        modifier = Modifier
            .size(22.dp)
            .graphicsLayer {
                val scale = pulseScaleState?.value ?: 1f
                scaleX = scale
                scaleY = scale
            }
            .background(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                shape = CircleShape
            )
    )
}

/**
 * 走向条站点节点（支持呼吸光晕高亮胶囊、条件停靠站空心描边、暂时不停靠站的警示描边）
 *
 * @param isConditionStop 条件停靠（响应式停靠 / 只上不下等），空心描边提示「可能要招呼一下」
 * @param isSuspended 暂时不停靠：换成警示色描边，和条件停靠区分开
 */
/**
 * `RRGGBB`（不带 `#`，数据层已经归一过）→ [Color]。解析不出来返回 null，调用方退回中性色。
 *
 * 两个数据源的线路色写法不一样（车来了 `"230,0,42"`、掌上公交 `"cc0000"`），
 * `normalizeMetroColor` 已经统一成 `RRGGBB` 了，这里只管转。
 */
internal fun metroColorOf(hex: String): Color? {
    if (hex.length != 6) return null
    val rgb = hex.toLongOrNull(16) ?: return null
    return Color(0xFF000000L or rgb)
}

/** 一个站最多画几条地铁线：上海人民广场见过 1/2/8 三条，再多就该点开这个站看了 */
internal const val MaxMetroTransfersShown = 4

/**
 * 地铁换乘徽章的配色：底色就是线路标志色，字按底色亮度选黑/白。
 *
 * 上游没给线路色时退回中性灰（`surfaceVariant`），和改造前的样式一致。
 */
@Composable
internal fun metroChipColors(transfer: MetroTransfer): Pair<Color, Color> {
    val brand = metroColorOf(transfer.colorHex)
    val background = brand ?: MaterialTheme.colorScheme.surfaceVariant
    val foreground = when {
        brand == null -> MaterialTheme.colorScheme.onSurfaceVariant
        // 亮底（比如 2 号线的黄绿、18 号线的金）配白字看不清
        background.luminance() > 0.55f -> Color(0xFF1A1A1A)
        else -> Color.White
    }
    return background to foreground
}

/**
 * 地铁换乘徽章（竖排走向条 / 站点面板用）：底色是线路标志色，里面直接写线路名。
 * 遇到过长线名或窄容器时保持单行并在徽章内滚动，不换行也不裁掉后半段。
 */
@Composable
internal fun MetroTransferChip(transfer: MetroTransfer, modifier: Modifier = Modifier) {
    val (background, foreground) = metroChipColors(transfer)
    Surface(
        shape = CouiShape(3.dp, 2.5f),
        color = background,
        modifier = modifier
    ) {
        Text(
            text = transfer.shortName,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.Medium,
            color = foreground,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .padding(horizontal = 4.dp, vertical = 1.dp)
                .overflowMarquee(velocity = 28.dp, spacing = 16.dp)
        )
    }
}

@Composable
internal fun StationNode(
    isSelected: Boolean,
    isPassed: Boolean,
    isConditionStop: Boolean = false,
    isSuspended: Boolean = false,
    onClick: () -> Unit = {}
) {
    val busColors = MaterialTheme.busColors

    Box(
        modifier = Modifier
            .size(24.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() }
            .tapThroughWhileScrolling { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            // 外层呼吸光晕（仅在选中时才创建并执行动画，避免 50+ 站点全部无休止运行动画时钟）
            SelectedStationPulseHalo()
            // 内层高亮核心胶囊
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape
                    )
                    .border(2.dp, Color.White, CircleShape)
            )
        } else if (isSuspended) {
            // 暂时不停靠：警示色空心节点（比条件停靠更醒目，和「响应」区分开）
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(MaterialTheme.colorScheme.surface, CircleShape)
                    .border(2.dp, MaterialTheme.extendedColors.warning, CircleShape)
            )
        } else if (isConditionStop) {
            // 条件启用站：醒目描边空心节点
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(MaterialTheme.colorScheme.surface, CircleShape)
                    .border(2.dp, busColors.conditionStopBorder, CircleShape)
            )
        } else {
            // 普通站：实心节点
            val dotColor = if (isPassed) busColors.busPassedGray else busColors.routeTrackActive
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(dotColor, CircleShape)
                    .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
            )
        }
    }
}

/**
 * 计算两个连续站点之间的轨道颜色：
 * 保证整段轨道在相邻 Station 之间颜色统一，不会在中间出现截断或突变
 */
/** 站间路况语义色：畅通=绿、缓行=橙、拥堵=红 */
data class TrafficColors(
    val smooth: Color,
    val slow: Color,
    val congested: Color,
)

@Composable
fun rememberTrafficColors(): TrafficColors = TrafficColors(
    smooth = TrackrTheme.colors.go,
    slow = TrackrTheme.colors.warn,
    congested = MaterialTheme.colorScheme.error,
)

/** 是否已获取到有效的站间路况拥挤度数据（排除仅有 [SegmentTrafficLevel.UNKNOWN] 的情况） */
internal fun Map<Int, SegmentTrafficLevel>.hasKnownTraffic(): Boolean =
    values.any { it != SegmentTrafficLevel.UNKNOWN }

/**
 * 走向条轨道上「车在这里」位置箭头的颜色：
 * - 获取到路途拥挤度数据时，未选中车辆改用 COUI 主题蓝（日间 `CouiColor.Day.BLUE` / 夜间 `CouiColor.Night.BLUE`），
 *   避免原本的绿色箭头与「畅通」绿色路况轨道撞色；
 * - 未获取到路况数据时保持原绿色，与默认蓝色轨道形成对比。
 */
internal fun resolveRailBusMarkerColor(
    isSelected: Boolean,
    hasTraffic: Boolean,
    isDark: Boolean,
    selectedAccentColor: Color,
    defaultTransitColor: Color,
): Color = when {
    isSelected -> selectedAccentColor
    hasTraffic -> if (isDark) CouiColor.Night.BLUE else CouiColor.Day.BLUE
    else -> defaultTransitColor
}

/** 走向条上车牌胶囊标签的底色与文字/图标色 */
internal data class RailBusChipColors(
    val container: Color,
    val content: Color,
)

/**
 * 走向条车标胶囊颜色，与轨道位置箭头（[resolveRailBusMarkerColor]）保持同一套色系：
 * - 获取到路途拥挤度数据时，未选中在途车标切换为 COUI 主题蓝浅底 + COUI 主题蓝字（已到站为 COUI 主题蓝实心底 + 白字），
 *   与下方/左侧的 COUI 主题蓝箭头视觉统一；选中跟随的车辆改用强调色实心底 + 白字突出区分。
 * - 未获取到路况数据时，维持原有绿色系与选中强调色浅底。
 */
internal fun resolveRailBusChipColors(
    isSelected: Boolean,
    isArrived: Boolean,
    hasTraffic: Boolean,
    isDark: Boolean,
    selectedAccentColor: Color,
    selectedControlAccentColor: Color,
    selectedOnAccentColor: Color,
    busColors: BusSemanticColors,
): RailBusChipColors {
    if (!hasTraffic) {
        return when {
            isSelected -> RailBusChipColors(
                container = selectedAccentColor.copy(alpha = 0.12f),
                content = selectedAccentColor,
            )
            isArrived -> RailBusChipColors(
                container = busColors.busArrivingAmber,
                content = Color.White,
            )
            else -> RailBusChipColors(
                container = busColors.busChipContainer,
                content = busColors.busChipContent,
            )
        }
    }
    val trafficBlue = if (isDark) CouiColor.Night.BLUE else CouiColor.Day.BLUE
    val trafficBlueOnSurface = if (isDark) CouiPresets.Dark.accentOnSurface else CouiColor.Day.BLUE
    return when {
        isSelected -> RailBusChipColors(
            container = selectedControlAccentColor,
            content = selectedOnAccentColor,
        )
        isArrived -> RailBusChipColors(
            container = trafficBlue,
            content = Color.White,
        )
        else -> RailBusChipColors(
            container = trafficBlue.copy(alpha = if (isDark) 0.22f else 0.12f),
            content = trafficBlueOnSurface,
        )
    }
}

internal fun getRouteSegmentColor(
    fromOrder: Int,
    toOrder: Int,
    currentSelectedOrder: Int,
    busColors: BusSemanticColors,
    trafficLevel: SegmentTrafficLevel = SegmentTrafficLevel.UNKNOWN,
    trafficColors: TrafficColors? = null,
): Color {
    // 有站间路况数据时，按路况给活跃段上色（畅通绿 / 缓行橙 / 拥堵红）；没有就保持品牌主色
    val trafficColor = when (trafficLevel) {
        SegmentTrafficLevel.SMOOTH -> trafficColors?.smooth
        SegmentTrafficLevel.SLOW -> trafficColors?.slow
        SegmentTrafficLevel.CONGESTED -> trafficColors?.congested
        SegmentTrafficLevel.UNKNOWN -> null
    }
    // 初始状态（选中第一站或默认全览），整条轨道均为连续的活跃段
    if (currentSelectedOrder <= 1) {
        return trafficColor ?: busColors.routeTrackActive
    }
    // 候车站之前的区间（发车站到候车站之间的路段）渲染为已过站灰色，候车站出发及后续乘车区间为活跃段
    return if (fromOrder < currentSelectedOrder) {
        busColors.busPassedGray
    } else {
        trafficColor ?: busColors.routeTrackActive
    }
}

/**
 * 绘制纵向时间轴单站行轨道连接线（消除浮点接缝，统一轨道宽度与连贯色）
 */
fun Modifier.drawVerticalTrackLine(
    isFirst: Boolean,
    isLast: Boolean,
    topTrackColor: Color,
    bottomTrackColor: Color,
    centerX: Dp = 14.dp,
    strokeWidth: Dp = 3.dp
): Modifier = this.drawBehind {
    val centerXPx = centerX.toPx()
    val centerY = size.height / 2f
    val overlap = 1.5f
    val strokeWidthPx = strokeWidth.toPx()

    if (!isFirst) {
        drawLine(
            color = topTrackColor,
            start = Offset(centerXPx, -overlap),
            end = Offset(centerXPx, centerY),
            strokeWidth = strokeWidthPx
        )
    }
    if (!isLast) {
        drawLine(
            color = bottomTrackColor,
            start = Offset(centerXPx, centerY),
            end = Offset(centerXPx, size.height + overlap),
            strokeWidth = strokeWidthPx
        )
    }
}

/**
 * 纵向时间轴单站行
 */
@Composable
private fun VerticalTimelineRow(
    stop: BusStop,
    isSelected: Boolean,
    isPassed: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    topTrackColor: Color,
    bottomTrackColor: Color,
    stationBuses: List<LiveBus>,
    selectedBusId: String?,
    hasTraffic: Boolean,
    onSelectStop: () -> Unit,
    onSelectBus: (LiveBus) -> Unit
) {
    val busColors = MaterialTheme.busColors
    val isDark = CouiTheme.isDark
    val couiScheme = CouiTheme.colorScheme
    // 选中站行 / 站名 / 「候车中」统一用首页线路名 LineBadge 同款 COUI 选中态
    val selectedColor = couiScheme.accentOnSurface
    val rowBg = if (isSelected) selectedColor.copy(alpha = 0.12f) else Color.Transparent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg, shape = MaterialTheme.shapes.small)
            .clickable { onSelectStop() }
            .padding(horizontal = 8.dp)
            .drawVerticalTrackLine(
                isFirst = isFirst,
                isLast = isLast,
                topTrackColor = topTrackColor,
                bottomTrackColor = bottomTrackColor,
                centerX = 40.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. 站序号
        Text(
            text = stop.order.toString().padStart(2, '0'),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = if (isSelected) selectedColor else busColors.busPassedGray,
            modifier = Modifier.width(26.dp)
        )

        // 2. 纵向轴线节点（单次测量，高度由整行撑开，轨道由 drawBehind 绘制）
        Box(
            modifier = Modifier.width(28.dp),
            contentAlignment = Alignment.Center
        ) {
            StationNode(
                isSelected = isSelected,
                isPassed = isPassed,
                isConditionStop = !stop.statusNote.isNullOrEmpty(),
                isSuspended = stop.isSuspended,
                onClick = onSelectStop
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        // 3. 站名与备注
        Column(
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 44.dp)
                .padding(vertical = 10.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stop.name,
                    fontSize = if (isSelected) 15.sp else 14.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        isSelected -> selectedColor
                        isPassed -> busColors.busPassedGray
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
                // 「候车中」：竖排里没有横排那种空间限制，站名旁边直接一个标签更好认
                if (isSelected) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = CouiShape(8.dp, 2.5f),
                        color = selectedColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = stringResource(LineRes.string.line_rail_waiting),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = selectedColor,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            // 状态附注（如“响应式停靠”）或地铁换乘：多条或长线名时自动折行，不挤出右侧
            if (!stop.statusNote.isNullOrEmpty() || stop.metroTransfers.isNotEmpty()) {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    if (!stop.statusNote.isNullOrEmpty()) {
                        Text(
                            text = stop.statusNote.orEmpty(),
                            fontSize = 11.sp,
                            fontWeight = if (stop.isSuspended) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (stop.isSuspended) {
                                MaterialTheme.extendedColors.warning
                            } else {
                                busColors.conditionStopBorder
                            }
                        )
                    }
                    stop.metroTransfers.take(MaxMetroTransfersShown).forEach { transfer ->
                        MetroTransferChip(transfer)
                    }
                }
            }
        }

        // 4. 到站车辆小标签
        stationBuses.forEach { bus ->
            val chipColors = resolveRailBusChipColors(
                isSelected = bus.busId == selectedBusId,
                isArrived = bus.isArrived,
                hasTraffic = hasTraffic,
                isDark = isDark,
                selectedAccentColor = couiScheme.accentOnSurface,
                selectedControlAccentColor = couiScheme.controlAccent,
                selectedOnAccentColor = couiScheme.onAccent,
                busColors = busColors,
            )
            Surface(
                shape = MaterialTheme.shapes.small,
                color = chipColors.container,
                onClick = { onSelectBus(bus) },
                modifier = Modifier.padding(start = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val chipContent = chipColors.content
                    if (bus.crowdLevel != com.trackr.core.model.BusCrowdLevel.UNKNOWN) {
                        BusCrowdDot(level = bus.crowdLevel, size = 5.dp)
                        Spacer(modifier = Modifier.width(3.dp))
                    }
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_bus),
                        contentDescription = stringResource(LineRes.string.line_rail_bus),
                        tint = chipContent,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    val shortPlate = remember(bus.plateOrFleetNo) { formatBusChipShortText(bus.plateOrFleetNo) }
                    Text(
                        text = if (bus.isArrived) stringResource(LineRes.string.line_arrived) else shortPlate,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = chipContent
                    )
                    if (bus.isAccessible) {
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = vectorResource(Res.drawable.ic_accessible),
                            contentDescription = "无障碍车辆",
                            tint = chipContent,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * 纵向时间轴站点之间的轨道连接段。
 *
 * 整段是一条连续的线，中间不再挖箭头缺口；有车跑在这一段时，车标按
 * [LiveBus.segmentProgress] 落在段内对应高度，轨道上再画一个向下的行进箭头标出准确位置。
 */
@Composable
private fun VerticalTrackSegment(
    segmentColor: Color,
    transitBuses: List<LiveBus>,
    selectedBusId: String?,
    hasTraffic: Boolean,
    onSelectBus: (LiveBus) -> Unit,
    modifier: Modifier = Modifier
) {
    val busColors = MaterialTheme.busColors
    val haloColor = MaterialTheme.colorScheme.background
    val isDark = CouiTheme.isDark
    val selectedAccent = CouiTheme.colorScheme.accentOnSurface
    // 主题色要在组合期读出来：drawBehind 的 lambda 不是 @Composable，里面读不了 MaterialTheme / CouiTheme
    val selectedMarkerColor = resolveRailBusMarkerColor(
        isSelected = true,
        hasTraffic = hasTraffic,
        isDark = isDark,
        selectedAccentColor = selectedAccent,
        defaultTransitColor = busColors.busChipContent,
    )
    val transitMarkerColor = resolveRailBusMarkerColor(
        isSelected = false,
        hasTraffic = hasTraffic,
        isDark = isDark,
        selectedAccentColor = selectedAccent,
        defaultTransitColor = busColors.busChipContent,
    )
    val height = if (transitBuses.isEmpty()) RailSegmentHeight else RailSegmentWithBusHeight

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .padding(horizontal = RailRowPadding),
        verticalAlignment = Alignment.Top
    ) {
        // 与站序号列严格对齐
        Spacer(modifier = Modifier.width(RailOrderColumnWidth))

        // 轨道段（宽度 28.dp，严格对齐上下站点的轨道中心）
        Box(
            modifier = Modifier
                .width(RailTrackColumnWidth)
                .fillMaxHeight()
                .drawBehind {
                    val centerX = size.width / 2f
                    // 上下各留 1.5px 重叠，和相邻站行/轨道段的线接上，不露缝
                    drawVerticalRailTrack(
                        x = centerX,
                        startY = -1.5f,
                        endY = size.height + 1.5f,
                        color = segmentColor
                    )
                    // 在途车辆：在线上的准确位置打一个向下的行程箭头
                    transitBuses.forEach { bus ->
                        drawRailBusMarker(
                            center = Offset(centerX, size.height * bus.segmentProgress.coerceIn(0f, 1f)),
                            direction = RailDirection.Down,
                            color = if (bus.busId == selectedBusId) selectedMarkerColor else transitMarkerColor,
                            haloColor = haloColor
                        )
                    }
                }
        )

        Spacer(modifier = Modifier.width(8.dp))

        // 车标：与站名同列，高度按进度落在段内
        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            transitBuses.forEach { bus ->
                key(bus.busId) {
                    RailTransitBusChip(
                        bus = bus,
                        progress = bus.segmentProgress,
                        segmentHeight = height,
                        isSelected = bus.busId == selectedBusId,
                        hasTraffic = hasTraffic,
                        onClick = { onSelectBus(bus) }
                    )
                }
            }
        }
    }
}

/**
 * 站间车标：车牌胶囊按进度落在轨道段里，和轨道上的箭头同一个高度。
 *
 * 停在站上的车仍然挂在站行上；只有真跑在两站之间的车才出现在这里，
 * 这样「车到哪了」是照着位置看的，不用去数它挂在哪个站名下。
 */
@Composable
private fun RailTransitBusChip(
    bus: LiveBus,
    progress: Float,
    segmentHeight: Dp,
    isSelected: Boolean,
    hasTraffic: Boolean,
    onClick: () -> Unit
) {
    val density = LocalDensity.current
    val busColors = MaterialTheme.busColors
    val isDark = CouiTheme.isDark
    val couiScheme = CouiTheme.colorScheme
    val chipColors = resolveRailBusChipColors(
        isSelected = isSelected,
        isArrived = false,
        hasTraffic = hasTraffic,
        isDark = isDark,
        selectedAccentColor = couiScheme.accentOnSurface,
        selectedControlAccentColor = couiScheme.controlAccent,
        selectedOnAccentColor = couiScheme.onAccent,
        busColors = busColors,
    )

    Surface(
        onClick = onClick,
        shape = CouiShape(9.dp, 2.5f),
        color = chipColors.container,
        contentColor = chipColors.content,
        modifier = Modifier
            .offset {
                val segmentPx = with(density) { segmentHeight.toPx() }
                val chipPx = with(density) { RailTransitChipHeight.toPx() }
                // 车标中心对齐轨道上的箭头，靠近两端时夹在段内，不越界压到站行
                val y = (segmentPx * progress.coerceIn(0f, 1f) - chipPx / 2f)
                    .coerceIn(0f, (segmentPx - chipPx).coerceAtLeast(0f))
                IntOffset(x = 0, y = y.roundToInt())
            }
            .height(RailTransitChipHeight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (bus.crowdLevel != com.trackr.core.model.BusCrowdLevel.UNKNOWN) {
                BusCrowdDot(level = bus.crowdLevel, size = 5.dp)
                Spacer(modifier = Modifier.width(3.dp))
            }
            Icon(
                imageVector = vectorResource(Res.drawable.ic_bus),
                contentDescription = stringResource(LineRes.string.line_rail_bus),
                modifier = Modifier.size(11.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = formatBusChipShortText(bus.plateOrFleetNo),
                fontSize = 10.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            if (bus.isAccessible) {
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_accessible),
                    contentDescription = "无障碍车辆",
                    modifier = Modifier.size(10.dp)
                )
            }
        }
    }
}
