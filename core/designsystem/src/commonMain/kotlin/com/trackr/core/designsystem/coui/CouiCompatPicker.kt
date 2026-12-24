package com.trackr.core.designsystem.coui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.itos.coui.picker.CouiPickerDefaults
import com.itos.coui.picker.WheelPicker
import com.itos.coui.picker.couiPickerSelectionLines
import com.itos.coui.theme.CouiTheme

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
): TimePickerState = remember(initialHour, initialMinute, is24Hour) {
    TimePickerState(initialHour, initialMinute, is24Hour)
}

/**
 * COUI 滚轮时间选择器（对齐 ColorOS 17 时钟 / COUI-Kit Demo）：
 * 双列 `WheelPicker`（时 / 分）+ 居中冒号 + COUI 选择带分隔线，支持直接上下滑动、轻点步进与触感反馈；
 * 双列使用同步最新值引用，双指同时拨动时与分不会互相覆盖。
 */
@Composable
fun TimePicker(
    hour: Int,
    minute: Int,
    onTimeChange: (hour: Int, minute: Int) -> Unit,
    modifier: Modifier = Modifier,
    is24Hour: Boolean = true,
    wheelHeight: Dp = CouiPickerDefaults.height,
    textSize: Dp = 18.dp,
    focusTextSize: Dp = 26.dp,
    hourLabel: String = "时",
    minuteLabel: String = "分",
    hourModifier: Modifier = Modifier,
    minuteModifier: Modifier = Modifier,
) {
    val safeHour = hour.coerceIn(0, 23)
    val safeMinute = minute.coerceIn(0, 59)
    val latestHour = remember { intArrayOf(safeHour) }
    val latestMinute = remember { intArrayOf(safeMinute) }
    SideEffect {
        latestHour[0] = safeHour
        latestMinute[0] = safeMinute
    }
    val density = LocalDensity.current
    // 与 WheelPicker 一致使用 dp 换算字号，避免系统大字体下冒号与滚轮数字错位
    val colonFontSize = with(density) { (focusTextSize.value * 0.92f).dp.toSp() }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .couiPickerSelectionLines(CouiTheme.colorScheme.outlineVariant)
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WheelPicker(
                modifier = hourModifier
                    .weight(1f)
                    .height(wheelHeight),
                value = if (is24Hour) safeHour else (safeHour % 12).let { if (it == 0) 12 else it },
                onValueChange = { picked ->
                    val nextHour = if (is24Hour) picked else {
                        val base = picked % 12
                        if (latestHour[0] >= 12) base + 12 else base
                    }
                    latestHour[0] = nextHour
                    onTimeChange(nextHour, latestMinute[0])
                },
                valueRange = if (is24Hour) 0..23 else 1..12,
                label = hourLabel,
                textSize = textSize,
                focusTextSize = focusTextSize,
                clockTypeface = true,
                formatter = { it.toString().padStart(2, '0') },
                visualWidth = 68.dp,
                visualAlignment = Alignment.End,
            )
            BasicText(
                text = ":",
                modifier = Modifier
                    .width(20.dp)
                    .padding(bottom = 2.dp),
                style = TextStyle(
                    fontSize = colonFontSize,
                    fontWeight = FontWeight.Medium,
                    color = CouiTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                ),
            )
            WheelPicker(
                modifier = minuteModifier
                    .weight(1f)
                    .height(wheelHeight),
                value = safeMinute,
                onValueChange = { picked ->
                    latestMinute[0] = picked
                    onTimeChange(latestHour[0], picked)
                },
                valueRange = 0..59,
                label = minuteLabel,
                textSize = textSize,
                focusTextSize = focusTextSize,
                clockTypeface = true,
                repeatIntervalMillis = 100,
                formatter = { it.toString().padStart(2, '0') },
                visualWidth = 68.dp,
                visualAlignment = Alignment.Start,
            )
        }
    }
}

/**
 * COUI 时间选择器状态重载：保留 M3 `TimePicker(state)` 的调用形态。
 */
@Composable
fun TimePicker(
    state: TimePickerState,
    modifier: Modifier = Modifier,
) {
    TimePicker(
        hour = state.hour,
        minute = state.minute,
        onTimeChange = { h, m ->
            state.hour = h
            state.minute = m
        },
        modifier = modifier,
        is24Hour = state.is24Hour,
    )
}
