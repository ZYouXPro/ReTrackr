package com.trackr.ui.screens.me

import com.trackr.core.designsystem.coui.tapThroughWhileScrolling
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Footer
import com.itos.coui.layout.Group
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.trackr.core.designsystem.component.CouiPreference
import com.trackr.core.designsystem.component.CouiSwitchPreference
import com.trackr.core.designsystem.component.TrackrBottomActionBar
import com.trackr.core.designsystem.component.TrackrPage
import com.trackr.core.designsystem.component.TrackrTopBarActionButton
import com.trackr.core.designsystem.coui.AlertDialog
import com.trackr.core.designsystem.coui.Button
import com.trackr.core.designsystem.coui.Surface
import com.trackr.core.designsystem.coui.TextButton
import com.trackr.core.designsystem.coui.TimePicker
import com.trackr.core.designsystem.coui.rememberTimePickerState
import com.trackr.core.designsystem.resources.Res
import com.trackr.core.designsystem.resources.action_back
import com.trackr.core.designsystem.resources.action_cancel
import com.trackr.core.designsystem.resources.action_confirm
import com.trackr.core.designsystem.resources.action_delete
import com.trackr.core.designsystem.resources.action_save
import com.trackr.core.designsystem.resources.ic_delete
import com.trackr.core.designsystem.resources.ic_warning
import com.trackr.core.model.ScheduledReminder
import com.trackr.feature.me.resources.Res as MeRes
import com.trackr.feature.me.resources.me_reminder_after
import com.trackr.feature.me.resources.me_reminder_auto_end
import com.trackr.feature.me.resources.me_reminder_auto_end_desc
import com.trackr.feature.me.resources.me_reminder_auto_start
import com.trackr.feature.me.resources.me_reminder_auto_start_desc
import com.trackr.feature.me.resources.me_reminder_board_at
import com.trackr.feature.me.resources.me_reminder_change_time
import com.trackr.feature.me.resources.me_reminder_delete
import com.trackr.feature.me.resources.me_reminder_delete_body
import com.trackr.feature.me.resources.me_reminder_delete_title
import com.trackr.feature.me.resources.me_reminder_edit_title
import com.trackr.feature.me.resources.me_reminder_end_time
import com.trackr.feature.me.resources.me_reminder_end_time_same_hint
import com.trackr.feature.me.resources.me_reminder_go_settings
import com.trackr.feature.me.resources.me_reminder_gone
import com.trackr.feature.me.resources.me_reminder_gone_hint
import com.trackr.feature.me.resources.me_reminder_hint
import com.trackr.feature.me.resources.me_reminder_line
import com.trackr.feature.me.resources.me_reminder_loading
import com.trackr.feature.me.resources.me_reminder_no_alarm_permission
import com.trackr.feature.me.resources.me_reminder_repeat
import com.trackr.feature.me.resources.me_reminder_route
import com.trackr.feature.me.resources.me_reminder_set_end_time
import com.trackr.feature.me.resources.me_reminder_set_time
import com.trackr.feature.me.resources.me_reminder_this
import com.trackr.feature.me.resources.me_reminder_time_hint
import com.trackr.feature.me.resources.me_reminder_towards
import com.trackr.feature.me.resources.me_reminder_watch_at
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * 定时提醒编辑页（COUI Demo 设置页风格）：大标题折叠顶栏 + COUI `Group` 卡片 + 底部保存按钮。
 */
@Composable
fun ReminderEditScreen(
    state: ReminderEditUiState,
    onEvent: (ReminderEditEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    var showEndTimePicker by rememberSaveable { mutableStateOf(false) }
    val draft = state.draft
    val pageColors = CouiPageDefaults.themeColors()

    TrackrPage(
        title = stringResource(MeRes.string.me_reminder_edit_title),
        modifier = modifier,
        onBack = { onEvent(ReminderEditEvent.Back) },
        backDescription = stringResource(Res.string.action_back),
        actions = {
            if (draft != null) {
                TrackrTopBarActionButton(
                    onClick = { onEvent(ReminderEditEvent.AskDelete) },
                    contentDescription = stringResource(MeRes.string.me_reminder_delete),
                    icon = vectorResource(Res.drawable.ic_delete),
                    modifier = Modifier.testTag("btn_delete_reminder"),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        },
        bottomBar = {
            if (draft != null) {
                TrackrBottomActionBar {
                    Button(
                        onClick = { onEvent(ReminderEditEvent.Save) },
                        enabled = state.changed && !state.saving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_save_reminder")
                    ) {
                        Text(stringResource(Res.string.action_save))
                    }
                }
            }
        },
        snackbarHost = { MeMessageHost(state.userMessages) { onEvent(ReminderEditEvent.MessageShown(it)) } },
    ) {
        if (draft == null) {
            MissingReminder(
                loading = !state.missing,
                onBack = { onEvent(ReminderEditEvent.Back) },
            )
            return@TrackrPage
        }

        Group {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showTimePicker = true }
                    .testTag("card_reminder_time")
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = draft.formatTime(),
                        style = MaterialTheme.typography.displayMedium,
                        color = CouiTheme.colorScheme.onSurface
                    )
                    CouiText(
                        text = stringResource(MeRes.string.me_reminder_time_hint, shortRepeatText(draft.daysOfWeek)),
                        kind = CouiTextKind.ItemSummary,
                        color = pageColors.summary,
                        textAlign = TextAlign.Start,
                    )
                }
                CouiText(
                    text = stringResource(MeRes.string.me_reminder_change_time),
                    kind = CouiTextKind.ItemValue,
                    color = pageColors.accent,
                    maxLines = 1,
                )
            }
        }

        Group(title = stringResource(MeRes.string.me_reminder_repeat)) {
            RepeatPresetRow(
                days = draft.daysOfWeek,
                onSelect = { onEvent(ReminderEditEvent.SetDays(it)) },
                onToggleDay = { onEvent(ReminderEditEvent.ToggleDay(it)) }
            )
        }

        Group(title = stringResource(MeRes.string.me_reminder_after)) {
            if (!state.supportsAutoStart) {
                CouiText(
                    text = "到点发送通知，打开乐追后可开始追踪",
                    kind = CouiTextKind.ItemSummary,
                    color = pageColors.summary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    textAlign = TextAlign.Start,
                )
            }
            if (state.supportsAutoStart) {
                CouiSwitchPreference(
                    title = stringResource(MeRes.string.me_reminder_auto_start),
                    summary = stringResource(MeRes.string.me_reminder_auto_start_desc),
                    checked = draft.autoStartLiveTracking,
                    onCheckedChange = { onEvent(ReminderEditEvent.SetAutoStart(it)) },
                )

                if (draft.autoStartLiveTracking) {
                    val endTimeOn = draft.endHour != null && draft.endMinute != null
                    Divider()
                    CouiSwitchPreference(
                        title = stringResource(MeRes.string.me_reminder_auto_end),
                        summary = stringResource(MeRes.string.me_reminder_auto_end_desc),
                        checked = endTimeOn,
                        onCheckedChange = { onEvent(ReminderEditEvent.SetEndTimeEnabled(it)) },
                        modifier = Modifier.testTag("switch_reminder_end_time"),
                    )

                    if (endTimeOn) {
                        val formattedEnd = draft.formatEndTime().orEmpty()
                        Divider()
                        CouiPreference(
                            title = stringResource(MeRes.string.me_reminder_end_time),
                            summary = if (!draft.hasEndTime) {
                                stringResource(MeRes.string.me_reminder_end_time_same_hint)
                            } else null,
                            value = formattedEnd,
                            valueColor = pageColors.accent,
                            onClick = { showEndTimePicker = true },
                            showChevron = false,
                            modifier = Modifier.testTag("row_reminder_end_time"),
                        )
                    }
                }

                if (state.showExactAlarmHint) {
                    Divider()
                    ExactAlarmHint(onOpenSettings = { onEvent(ReminderEditEvent.OpenExactAlarmSettings) })
                }
            }
        }

        val lineSummary = buildString {
            if (draft.isRouteReminder) {
                if (draft.endStopName.isNotBlank() && !draft.lineName.contains(draft.endStopName)) {
                    append(draft.endStopName)
                }
                if (draft.targetStopName.isNotBlank()) {
                    if (isNotEmpty()) append("\n")
                    append(stringResource(MeRes.string.me_reminder_watch_at, draft.targetStopName))
                }
            } else {
                append(stringResource(MeRes.string.me_reminder_towards, draft.endStopName))
                append("\n")
                append(stringResource(MeRes.string.me_reminder_board_at, draft.targetStopName, draft.targetOrder))
            }
        }
        Group(title = stringResource(MeRes.string.me_reminder_this)) {
            CouiPreference(
                title = draft.lineName,
                summary = lineSummary,
                value = stringResource(
                    if (draft.isRouteReminder) MeRes.string.me_reminder_route else MeRes.string.me_reminder_line
                ),
                valueColor = pageColors.accent,
                onClick = { onEvent(ReminderEditEvent.OpenLine) },
            )
        }

        Footer(
            text = stringResource(MeRes.string.me_reminder_hint),
            color = pageColors.summary,
        )
    }

    if (showTimePicker && draft != null) {
        TimePickerDialog(
            title = stringResource(MeRes.string.me_reminder_set_time),
            initialHour = draft.hour,
            initialMinute = draft.minute,
            onConfirm = { hour, minute ->
                onEvent(ReminderEditEvent.SetTime(hour, minute))
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }

    if (showEndTimePicker && draft != null) {
        TimePickerDialog(
            title = stringResource(MeRes.string.me_reminder_set_end_time),
            initialHour = draft.endHour ?: ((draft.hour + 1) % 24),
            initialMinute = draft.endMinute ?: draft.minute,
            onConfirm = { hour, minute ->
                onEvent(ReminderEditEvent.SetEndTime(hour, minute))
                showEndTimePicker = false
            },
            onDismiss = { showEndTimePicker = false }
        )
    }

    if (state.confirmingDelete) {
        AlertDialog(
            onDismissRequest = { onEvent(ReminderEditEvent.CancelDelete) },
            title = { Text(stringResource(MeRes.string.me_reminder_delete_title)) },
            text = { Text(if (draft != null) stringResource(MeRes.string.me_reminder_delete_body, reminderSummary(draft)) else "") },
            destructiveConfirm = true,
            confirmButton = {
                TextButton(onClick = { onEvent(ReminderEditEvent.ConfirmDelete) }) {
                    Text(stringResource(Res.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(ReminderEditEvent.CancelDelete) }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            }
        )
    }
}

/** 提醒已经被删掉（比如在别处删了）时的兜底 */
@Composable
private fun MissingReminder(
    loading: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pageColors = CouiPageDefaults.themeColors()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CouiText(
            text = if (loading) stringResource(MeRes.string.me_reminder_loading) else stringResource(MeRes.string.me_reminder_gone),
            kind = CouiTextKind.ItemTitle,
            color = pageColors.title,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        CouiText(
            text = if (loading) "" else stringResource(MeRes.string.me_reminder_gone_hint),
            kind = CouiTextKind.ItemSummary,
            color = pageColors.summary,
            textAlign = TextAlign.Center,
        )
        if (!loading) {
            Spacer(modifier = Modifier.height(16.dp))
            TextButton(onClick = onBack) { Text(stringResource(Res.string.action_back)) }
        }
    }
}

/** 重复日：上面四个常用预设，下面七个星期几 */
@Composable
private fun RepeatPresetRow(
    days: Set<Int>,
    onSelect: (Set<Int>) -> Unit,
    onToggleDay: (Int) -> Unit
) {
    val presets = listOf(
        "仅一次" to emptySet(),
        "工作日" to setOf(1, 2, 3, 4, 5),
        "每天" to (1..7).toSet(),
        "周末" to setOf(6, 7)
    )
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            presets.forEach { (label, value) ->
                Pill(
                    label = label,
                    selected = days == value,
                    onClick = { onSelect(value) }
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..7).forEach { day ->
                DayToggle(
                    label = DAY_NAMES.getValue(day),
                    selected = day in days,
                    onClick = { onToggleDay(day) }
                )
            }
        }
    }
}

private val DAY_NAMES = mapOf(1 to "一", 2 to "二", 3 to "三", 4 to "四", 5 to "五", 6 to "六", 7 to "日")

@Composable
private fun Pill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = CouiShape(999.dp, 2f),
        color = if (selected) {
            CouiTheme.colorScheme.accent
        } else {
            CouiTheme.colorScheme.container
        },
        modifier = Modifier.clickable(onClick = onClick).tapThroughWhileScrolling(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) {
                CouiTheme.colorScheme.onAccent
            } else {
                CouiTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun DayToggle(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (selected) {
            CouiTheme.colorScheme.accent
        } else {
            CouiTheme.colorScheme.container
        },
        modifier = Modifier
            .size(38.dp)
            .clickable(onClick = onClick)
            .tapThroughWhileScrolling(onClick = onClick)
    ) {
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) {
                    CouiTheme.colorScheme.onAccent
                } else {
                    CouiTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
private fun ExactAlarmHint(onOpenSettings: () -> Unit) {
    val pageColors = CouiPageDefaults.themeColors()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = vectorResource(Res.drawable.ic_warning),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            CouiText(
                text = stringResource(MeRes.string.me_reminder_no_alarm_permission),
                kind = CouiTextKind.ItemSummary,
                color = pageColors.summary,
                textAlign = TextAlign.Start,
            )
            TextButton(
                onClick = onOpenSettings,
                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
                modifier = Modifier.testTag("btn_exact_alarm_settings")
            ) {
                Text(stringResource(MeRes.string.me_reminder_go_settings), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun TimePickerDialog(
    title: String,
    initialHour: Int,
    initialMinute: Int,
    onConfirm: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val pickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = true
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { TimePicker(state = pickerState) },
        confirmButton = {
            TextButton(onClick = { onConfirm(pickerState.hour, pickerState.minute) }) {
                Text(stringResource(Res.string.action_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) }
        }
    )
}
