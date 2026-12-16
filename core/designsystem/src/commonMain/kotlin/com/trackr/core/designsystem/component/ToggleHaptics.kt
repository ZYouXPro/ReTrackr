package com.trackr.core.designsystem.component

import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * 开关切换时的触感反馈：打开用 ToggleOn、关闭用 ToggleOff。
 *
 * 所有开关（[TrackrSwitch]、整行可点的 SwitchRow、提醒弹窗里的原生 Switch）都走这一处，
 * 保证「开 / 关」两种状态的手感一致，也不会出现某个开关漏掉震动。
 */
@Composable
fun rememberToggleHaptic(): (Boolean) -> Unit {
    val haptic = LocalHapticFeedback.current
    return remember(haptic) {
        { checked ->
            haptic.performHapticFeedback(
                if (checked) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
            )
        }
    }
}

/** 带触感反馈的原生 M3 Switch（滑块不带图标），给提醒列表 / 弹窗等沿用原生样式的地方用 */
@Composable
fun HapticSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val toggleHaptic = rememberToggleHaptic()
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange?.let { change ->
            { next ->
                toggleHaptic(next)
                change(next)
            }
        },
        modifier = modifier,
        enabled = enabled,
    )
}
