package com.trackr.ui.components

import com.itos.coui.theme.CouiTheme
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.trackr.core.designsystem.coui.AlertDialog
import com.trackr.core.designsystem.coui.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import com.trackr.core.designsystem.coui.Surface
import com.trackr.core.designsystem.coui.Switch
import androidx.compose.material3.Text
import com.trackr.core.designsystem.coui.TextButton
import com.trackr.core.designsystem.coui.TimePicker
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.trackr.core.designsystem.component.rememberToggleHaptic
import com.trackr.core.designsystem.resources.Res
import com.trackr.core.designsystem.resources.action_cancel
import com.trackr.core.model.ScheduledReminder
import com.trackr.ui.components.arrival.LineBadge
import com.trackr.core.ui.resources.Res as UiRes
import com.trackr.core.ui.resources.ui_reminder_auto_track
import com.trackr.core.ui.resources.ui_reminder_auto_track_desc
import com.trackr.core.ui.resources.ui_reminder_end_time_desc
import com.trackr.core.ui.resources.ui_reminder_end_time_label
import com.trackr.core.ui.resources.ui_reminder_end_time_toggle
import com.trackr.core.ui.resources.ui_reminder_everyday
import com.trackr.core.ui.resources.ui_reminder_once
import com.trackr.core.ui.resources.ui_reminder_save
import com.trackr.core.ui.resources.ui_reminder_title
import com.trackr.core.ui.resources.ui_reminder_workdays
import org.jetbrains.compose.resources.stringResource

private val ReminderCardShape = RoundedCornerShape(16.dp)

internal object ScheduledReminderDialogTags {
    const val START_HOUR_WHEEL = "reminder_start_hour_wheel"
    const val START_MINUTE_WHEEL = "reminder_start_minute_wheel"
    const val END_HOUR_WHEEL = "reminder_end_hour_wheel"
    const val END_MINUTE_WHEEL = "reminder_end_minute_wheel"
}

/** 新建定时提醒弹窗里的线路/站点展示信息 */
data class ReminderDialogTarget(
    val badge: String,
    val direction: String = "",
    val stopName: String = "",
    val stopAction: String = "上车"
)

/** 单线路定时提醒弹窗（线路详情页用） */
@Composable
fun ScheduledReminderDialog(
    lineName: String,
    endStopName: String,
    targetStopName: String,
    initialReminder: ScheduledReminder? = null,
    supportsAutoStart: Boolean = true,
    onDismissRequest: () -> Unit,
    onConfirm: (hour: Int, minute: Int, daysOfWeek: Set<Int>, autoStartTracking: Boolean, endHour: Int?, endMinute: Int?) -> Unit
) {
    ScheduledReminderDialog(
        target = ReminderDialogTarget(
            badge = lineName,
            direction = endStopName.takeIf { it.isNotBlank() }?.let { "开往 $it" }.orEmpty(),
            stopName = targetStopName,
            stopAction = "上车"
        ),
        initialReminder = initialReminder,
        supportsAutoStart = supportsAutoStart,
        onDismissRequest = onDismissRequest,
        onConfirm = onConfirm
    )
}

/** 通用定时提醒弹窗（单线路、路线、一起等收藏共用） */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScheduledReminderDialog(
    target: ReminderDialogTarget,
    initialReminder: ScheduledReminder? = null,
    supportsAutoStart: Boolean = true,
    onDismissRequest: () -> Unit,
    onConfirm: (hour: Int, minute: Int, daysOfWeek: Set<Int>, autoStartTracking: Boolean, endHour: Int?, endMinute: Int?) -> Unit
) {
    val initialHour = initialReminder?.hour ?: 8
    val initialMinute = initialReminder?.minute ?: 0
    var hour by remember { mutableIntStateOf(initialHour) }
    var minute by remember { mutableIntStateOf(initialMinute) }

    var selectedDays by remember {
        mutableStateOf(initialReminder?.daysOfWeek ?: setOf(1, 2, 3, 4, 5))
    }
    var autoStartTracking by remember {
        mutableStateOf(initialReminder?.autoStartLiveTracking ?: false)
    }
    var endTimeEnabled by remember {
        mutableStateOf(initialReminder?.hasEndTime == true)
    }
    var endHour by remember {
        mutableIntStateOf(initialReminder?.endHour ?: ((initialHour + 1) % 24))
    }
    var endMinute by remember {
        mutableIntStateOf(initialReminder?.endMinute ?: initialMinute)
    }
    val toggleHaptic = rememberToggleHaptic()

    val dayLabels = listOf(
        1 to "一",
        2 to "二",
        3 to "三",
        4 to "四",
        5 to "五",
        6 to "六",
        7 to "日"
    )

    val presets = listOf(
        stringResource(UiRes.string.ui_reminder_once) to emptySet(),
        stringResource(UiRes.string.ui_reminder_workdays) to setOf(1, 2, 3, 4, 5),
        stringResource(UiRes.string.ui_reminder_everyday) to setOf(1, 2, 3, 4, 5, 6, 7),
        "周末" to setOf(6, 7)
    )

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(text = stringResource(UiRes.string.ui_reminder_title))
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 线路与站点信息卡片
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = ReminderCardShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LineBadge(
                                name = target.badge,
                                modifier = Modifier.widthIn(max = 180.dp)
                            )
                            if (target.direction.isNotBlank()) {
                                Text(
                                    text = target.direction,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                        }

                        if (target.stopName.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = target.stopName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (target.stopAction.isNotBlank()) {
                                    Text(
                                        text = target.stopAction,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 直接上下滑动切换时 / 分（COUI 滚轮），无需先点击再弹出二级弹窗
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = ReminderCardShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TimePicker(
                        hour = hour,
                        minute = minute,
                        onTimeChange = { nextHour, nextMinute ->
                            hour = nextHour
                            minute = nextMinute
                        },
                        hourModifier = Modifier.testTag(ScheduledReminderDialogTags.START_HOUR_WHEEL),
                        minuteModifier = Modifier.testTag(ScheduledReminderDialogTags.START_MINUTE_WHEEL),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 星期多选（圆形水波纹，等距铺满）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    dayLabels.forEach { (day, label) ->
                        val isSelected = selectedDays.contains(day)
                        Surface(
                            onClick = {
                                selectedDays = if (isSelected) {
                                    selectedDays - day
                                } else {
                                    selectedDays + day
                                }
                            },
                            shape = CircleShape,
                            color = if (isSelected) {
                                CouiTheme.colorScheme.accentOnSurface.copy(alpha = 0.12f)
                            } else {
                                CouiTheme.colorScheme.container
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) {
                                        CouiTheme.colorScheme.accentOnSurface
                                    } else {
                                        CouiTheme.colorScheme.onSurfaceVariant
                                    },
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 常用周期胶囊
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { (label, days) ->
                        val selected = selectedDays == days
                        Surface(
                            onClick = { selectedDays = days },
                            shape = CircleShape,
                            color = if (selected) {
                                CouiTheme.colorScheme.accentOnSurface.copy(alpha = 0.12f)
                            } else {
                                CouiTheme.colorScheme.container
                            }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) {
                                    CouiTheme.colorScheme.accentOnSurface
                                } else {
                                    CouiTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 仅通知提醒：打开 App 后才开始追踪。
                if (!supportsAutoStart) Text("到点发送通知，打开追客后可开始追踪")
                if (supportsAutoStart) Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = ReminderCardShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val next = !autoStartTracking
                                    toggleHaptic(next)
                                    autoStartTracking = next
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(UiRes.string.ui_reminder_auto_track),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = stringResource(UiRes.string.ui_reminder_auto_track_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = autoStartTracking,
                                onCheckedChange = { autoStartTracking = it }
                            )
                        }

                        if (autoStartTracking) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val next = !endTimeEnabled
                                        if (next && !endTimeEnabled) {
                                            endHour = (hour + 1) % 24
                                            endMinute = minute
                                        }
                                        toggleHaptic(next)
                                        endTimeEnabled = next
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(UiRes.string.ui_reminder_end_time_toggle),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = stringResource(UiRes.string.ui_reminder_end_time_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Switch(
                                    checked = endTimeEnabled,
                                    onCheckedChange = { next ->
                                        if (next && !endTimeEnabled) {
                                            endHour = (hour + 1) % 24
                                            endMinute = minute
                                        }
                                        endTimeEnabled = next
                                    }
                                )
                            }

                            if (endTimeEnabled) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp, bottom = 4.dp)
                                ) {
                                    Text(
                                        text = stringResource(UiRes.string.ui_reminder_end_time_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    )
                                    TimePicker(
                                        hour = endHour,
                                        minute = endMinute,
                                        onTimeChange = { nextHour, nextMinute ->
                                            endHour = nextHour
                                            endMinute = nextMinute
                                        },
                                        wheelHeight = 114.dp,
                                        textSize = 15.dp,
                                        focusTextSize = 21.dp,
                                        hourLabel = "结束时",
                                        minuteLabel = "结束分",
                                        hourModifier = Modifier.testTag(ScheduledReminderDialogTags.END_HOUR_WHEEL),
                                        minuteModifier = Modifier.testTag(ScheduledReminderDialogTags.END_MINUTE_WHEEL),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val autoStart = autoStartTracking && supportsAutoStart
                    val finalEndHour = if (autoStart && endTimeEnabled) endHour else null
                    val finalEndMinute = if (autoStart && endTimeEnabled) endMinute else null
                    onConfirm(
                        hour,
                        minute,
                        selectedDays,
                        autoStart,
                        finalEndHour,
                        finalEndMinute
                    )
                }
            ) {
                Text(stringResource(UiRes.string.ui_reminder_save), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(Res.string.action_cancel))
            }
        }
    )
}
