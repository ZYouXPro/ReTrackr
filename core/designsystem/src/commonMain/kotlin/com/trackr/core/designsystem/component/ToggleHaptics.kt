package com.trackr.core.designsystem.component

import com.trackr.core.designsystem.coui.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView

/**
 * COUI-Kit 的 `CouiHapticFeedback.Switch`：触感码 302，由当前 ROM 直接消费。
 * 和 COUI-Kit demo 的开关（`DemoSwitchPreference` / `Switch`）用的是同一个系统常量，不自己合成波形。
 */
private const val COUI_SWITCH_HAPTIC = 302

/**
 * 开关切换时的触感反馈：开、关都震。
 *
 * 完全按 COUI-Kit 的 `performCouiHapticFeedback` 来：只在 view 已挂到窗口时调
 * `performHapticFeedback(302)`，**不做 Compose ToggleOn / ToggleOff 回退**——
 * 回退的 21 / 22 在 ColorOS 上是另一套震感，和 302 叠在一起还会变成两下，震感就跑了。
 * 是否允许触感由系统总开关控制（和 COUI-Kit 一样）。
 */
@Composable
fun rememberToggleHaptic(): (Boolean) -> Unit {
    val view = LocalView.current
    return remember(view) {
        { _ ->
            if (view.isAttachedToWindow) {
                view.performHapticFeedback(COUI_SWITCH_HAPTIC)
            }
        }
    }
}

/**
 * 带 302 触感反馈的 COUI 开关，给提醒列表 / 弹窗等地方沿用。
 * 触感由 [Switch] 兼容层统一处理（内部包 [rememberToggleHaptic]），这里不再重复触发。
 */
@Composable
fun HapticSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
    )
}
