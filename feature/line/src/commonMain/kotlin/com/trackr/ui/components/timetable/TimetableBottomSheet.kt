package com.trackr.ui.components.timetable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.theme.CouiTheme
import com.trackr.core.designsystem.component.TrackrBottomSheet
import com.trackr.core.designsystem.coui.Surface
import com.trackr.core.designsystem.resources.Res
import com.trackr.core.designsystem.resources.ic_clock
import com.trackr.core.model.BusLineDirection
import com.trackr.core.model.LineTimetable
import com.trackr.feature.line.resources.Res as LineRes
import com.trackr.feature.line.resources.line_timetable_interval_minutes
import com.trackr.feature.line.resources.line_timetable_intervals
import com.trackr.feature.line.resources.line_timetable_next
import com.trackr.feature.line.resources.line_timetable_planned
import com.trackr.feature.line.resources.line_timetable_predicted
import com.trackr.feature.line.resources.line_timetable_terminals
import com.trackr.feature.line.resources.line_timetable_title
import com.trackr.feature.line.resources.line_timetable_today_count
import com.trackr.feature.line.resources.line_timetable_yesterday
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

private val TimetableNextBannerShape = RoundedCornerShape(20.dp)
private val TimetableChipShape = RoundedCornerShape(10.dp)

/**
 * 发车时刻表 BottomSheet 弹窗（COUI-Kit Demo 的 sheet 面板风格：顶部居中标题 + 左上关闭 / 右上完成）。
 * 配色统一取 COUI 主题强调色（与页面底部的「追踪这班车」主按钮同源），使用 Material 取色时一起跟随。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TimetableBottomSheet(
    timetable: LineTimetable,
    line: BusLineDirection?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = CouiTheme.colorScheme
    val accent = scheme.controlAccent
    val titleText = stringResource(LineRes.string.line_timetable_title, line?.name ?: timetable.lineName)
    TrackrBottomSheet(
        onDismissRequest = onDismiss,
        title = titleText,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = stringResource(LineRes.string.line_timetable_terminals, line?.startStop ?: "", line?.endStop ?: ""),
                fontSize = 12.sp,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 下一班发车提示
            if (!timetable.nextDeparture.isNullOrEmpty()) {
                Surface(
                    shape = TimetableNextBannerShape,
                    color = accent.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.ic_clock),
                            contentDescription = null,
                            tint = accent
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(LineRes.string.line_timetable_next, timetable.nextDeparture.toString(), timetable.nextDepartureSource ?: stringResource(LineRes.string.line_timetable_predicted)),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // 发车分块间隔（如高峰 8 分钟，平峰 15 分钟）
            if (timetable.segments.isNotEmpty()) {
                Text(
                    text = stringResource(LineRes.string.line_timetable_intervals),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                timetable.segments.forEach { seg ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${seg.fromTime} – ${seg.toTime}", fontSize = 13.sp, color = scheme.onSurface)
                        Text(
                            text = if (seg.intervalTips.isNotEmpty()) seg.intervalTips else if (seg.intervalMinutes > 0) stringResource(LineRes.string.line_timetable_interval_minutes, seg.intervalMinutes) else stringResource(LineRes.string.line_timetable_planned),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = accent
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // 今日计划班次
            if (timetable.todayDepartures.isNotEmpty()) {
                Text(
                    text = stringResource(LineRes.string.line_timetable_today_count, timetable.todayDepartures.size),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    timetable.todayDepartures.forEach { time ->
                        Text(
                            text = time,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = scheme.onSurface,
                            modifier = Modifier
                                .background(scheme.container, TimetableChipShape)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // 昨日实际班次回落
            if (timetable.yesterdayDepartures.isNotEmpty() && timetable.todayDepartures.isEmpty()) {
                Text(
                    text = stringResource(LineRes.string.line_timetable_yesterday),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    timetable.yesterdayDepartures.forEach { time ->
                        Text(
                            text = time,
                            fontSize = 12.sp,
                            color = scheme.onSurface,
                            modifier = Modifier
                                .background(scheme.container, TimetableChipShape)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            if (timetable.depDesc.isNotEmpty()) {
                Text(
                    text = timetable.depDesc,
                    fontSize = 11.sp,
                    color = scheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
