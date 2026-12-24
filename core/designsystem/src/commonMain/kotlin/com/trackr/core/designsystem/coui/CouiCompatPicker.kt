package com.trackr.core.designsystem.coui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.itos.coui.picker.WheelPicker

/** COUI 时间选择状态：保留 M3 `rememberTimePickerState` 的调用形态与 `hour` / `minute` 字段。 */
@Stable
class TimePickerState internal constructor(
    initialHour: Int,
    initialMinute: Int,
    val is24Hour: Boolean,
) {
    var hour: Int by mutableIntStateOf(initialHour.coerceIn(0, 23))
    var minute: Int by mutableIntStateOf(initialMinute.coerceIn(0, 59))
}

@Composable
fun rememberTimePickerState(
    initialHour: Int = 0,
    initialMinute: Int = 0,
    is24Hour: Boolean = true,
): TimePickerState {
    val state = remember { TimePickerState(initialHour, initialMinute, is24Hour) }
    state.hour = initialHour.coerceIn(0, 23)
    state.minute = initialMinute.coerceIn(0, 59)
    return state
}

/**
 * COUI 时间选择器：两个 COUI `WheelPicker`（时 / 分）并排，替换 M3 表盘式 `TimePicker`。
 */
@Composable
fun TimePicker(
    state: TimePickerState,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WheelPicker(
            modifier = Modifier.weight(1f),
            value = if (state.is24Hour) state.hour else (state.hour % 12).let { if (it == 0) 12 else it },
            onValueChange = { picked ->
                state.hour = if (state.is24Hour) picked else {
                    val base = picked % 12
                    if (state.hour >= 12) base + 12 else base
                }
            },
            valueRange = if (state.is24Hour) 0..23 else 1..12,
            label = "时",
            formatter = { it.toString().padStart(2, '0') },
        )
        WheelPicker(
            modifier = Modifier.weight(1f),
            value = state.minute,
            onValueChange = { state.minute = it },
            valueRange = 0..59,
            label = "分",
            formatter = { it.toString().padStart(2, '0') },
        )
    }
}
