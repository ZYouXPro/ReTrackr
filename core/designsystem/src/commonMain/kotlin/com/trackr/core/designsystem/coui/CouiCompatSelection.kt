@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.trackr.core.designsystem.coui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import com.itos.coui.checkbox.Checkbox as CouiCheckbox
import com.itos.coui.checkbox.CouiCheckboxDefaults
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.switch.Switch as CouiSwitch
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiContentColor
import com.trackr.core.designsystem.component.rememberToggleHaptic

@Immutable
data class SwitchColors(
    val checkedThumbColor: Color = Color.Unspecified,
    val checkedTrackColor: Color = Color.Unspecified,
    val checkedBorderColor: Color = Color.Unspecified,
    val checkedIconColor: Color = Color.Unspecified,
    val uncheckedThumbColor: Color = Color.Unspecified,
    val uncheckedTrackColor: Color = Color.Unspecified,
    val uncheckedBorderColor: Color = Color.Unspecified,
    val uncheckedIconColor: Color = Color.Unspecified,
    val disabledCheckedThumbColor: Color = Color.Unspecified,
    val disabledCheckedTrackColor: Color = Color.Unspecified,
    val disabledCheckedBorderColor: Color = Color.Unspecified,
    val disabledCheckedIconColor: Color = Color.Unspecified,
    val disabledUncheckedThumbColor: Color = Color.Unspecified,
    val disabledUncheckedTrackColor: Color = Color.Unspecified,
    val disabledUncheckedBorderColor: Color = Color.Unspecified,
    val disabledUncheckedIconColor: Color = Color.Unspecified,
)

object SwitchDefaults {
    @Composable
    fun colors(
        checkedThumbColor: Color = Color.Unspecified,
        checkedTrackColor: Color = Color.Unspecified,
        checkedBorderColor: Color = Color.Unspecified,
        checkedIconColor: Color = Color.Unspecified,
        uncheckedThumbColor: Color = Color.Unspecified,
        uncheckedTrackColor: Color = Color.Unspecified,
        uncheckedBorderColor: Color = Color.Unspecified,
        uncheckedIconColor: Color = Color.Unspecified,
        disabledCheckedThumbColor: Color = Color.Unspecified,
        disabledCheckedTrackColor: Color = Color.Unspecified,
        disabledCheckedBorderColor: Color = Color.Unspecified,
        disabledCheckedIconColor: Color = Color.Unspecified,
        disabledUncheckedThumbColor: Color = Color.Unspecified,
        disabledUncheckedTrackColor: Color = Color.Unspecified,
        disabledUncheckedBorderColor: Color = Color.Unspecified,
        disabledUncheckedIconColor: Color = Color.Unspecified,
    ): SwitchColors = SwitchColors(
        checkedThumbColor = checkedThumbColor,
        checkedTrackColor = checkedTrackColor,
        checkedBorderColor = checkedBorderColor,
        checkedIconColor = checkedIconColor,
        uncheckedThumbColor = uncheckedThumbColor,
        uncheckedTrackColor = uncheckedTrackColor,
        uncheckedBorderColor = uncheckedBorderColor,
        uncheckedIconColor = uncheckedIconColor,
        disabledCheckedThumbColor = disabledCheckedThumbColor,
        disabledCheckedTrackColor = disabledCheckedTrackColor,
        disabledCheckedBorderColor = disabledCheckedBorderColor,
        disabledCheckedIconColor = disabledCheckedIconColor,
        disabledUncheckedThumbColor = disabledUncheckedThumbColor,
        disabledUncheckedTrackColor = disabledUncheckedTrackColor,
        disabledUncheckedBorderColor = disabledUncheckedBorderColor,
        disabledUncheckedIconColor = disabledUncheckedIconColor,
    )
}

/**
 * COUI 开关：外观完全交给 COUI `Switch`（胶囊轨道 + 按压形变 + 触感），
 * 保留 M3 的 `(checked, onCheckedChange, modifier, enabled, colors, interactionSource)` 调用形态。
 * 颜色覆盖参数仅保留签名，实际取色跟随 COUI 主题（`controlAccent`）。
 */
@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: SwitchColors = SwitchDefaults.colors(),
    interactionSource: MutableInteractionSource? = null,
    thumbContent: (@Composable () -> Unit)? = null,
) {
    // 所有开关统一切换触感：COUI-Kit 的 302 触感码（开、关都震）
    val toggleHaptic = rememberToggleHaptic()
    CouiSwitch(
        modifier = modifier,
        checked = checked,
        onCheckedChange = if (enabled) {
            onCheckedChange?.let { change ->
                { next ->
                    toggleHaptic(next)
                    change(next)
                }
            }
        } else null,
        dark = CouiTheme.isDark,
        enabled = enabled,
        interactionSource = interactionSource,
    )
}

@Immutable
data class CheckboxColors(
    val checkedColor: Color = Color.Unspecified,
    val uncheckedColor: Color = Color.Unspecified,
    val checkmarkColor: Color = Color.Unspecified,
    val disabledCheckedColor: Color = Color.Unspecified,
    val disabledUncheckedColor: Color = Color.Unspecified,
    val disabledIndeterminateColor: Color = Color.Unspecified,
)

object CheckboxDefaults {
    @Composable
    fun colors(
        checkedColor: Color = Color.Unspecified,
        uncheckedColor: Color = Color.Unspecified,
        checkmarkColor: Color = Color.Unspecified,
        disabledCheckedColor: Color = Color.Unspecified,
        disabledUncheckedColor: Color = Color.Unspecified,
        disabledIndeterminateColor: Color = Color.Unspecified,
    ): CheckboxColors = CheckboxColors(
        checkedColor = checkedColor,
        uncheckedColor = uncheckedColor,
        checkmarkColor = checkmarkColor,
        disabledCheckedColor = disabledCheckedColor,
        disabledUncheckedColor = disabledUncheckedColor,
        disabledIndeterminateColor = disabledIndeterminateColor,
    )
}

/** COUI 复选框：COUI 负责绘制，交互与 `Role.Checkbox` 语义由兼容层补上（COUI 组件本身纯绘制）。 */
@Composable
fun Checkbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: CheckboxColors = CheckboxDefaults.colors(),
    interactionSource: MutableInteractionSource? = null,
) {
    val interactive = enabled && onCheckedChange != null
    val dark = CouiTheme.isDark
    val source = interactionSource ?: remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .couiButtonFeedback(dark, source, interactive)
            .triStateToggleable(
                state = ToggleableState(checked),
                interactionSource = source,
                indication = null,
                enabled = interactive,
                role = Role.Checkbox,
                onClick = { onCheckedChange?.invoke(!checked) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        // 与 Demo 的 DemoCheckboxPreference 一致：24dp 绘制 + COUI 默认圆角与描边形状
        CouiCheckbox(
            modifier = Modifier.size(24.dp),
            checked = checked,
            enabled = enabled,
            shape = CouiCheckboxDefaults.shape,
            borderShape = CouiCheckboxDefaults.borderShape,
        )
    }
}

@Immutable
data class SelectableChipColors(
    val containerColor: Color = Color.Unspecified,
    val labelColor: Color = Color.Unspecified,
    val leadingIconColor: Color = Color.Unspecified,
    val trailingIconColor: Color = Color.Unspecified,
    val disabledContainerColor: Color = Color.Unspecified,
    val disabledLabelColor: Color = Color.Unspecified,
    val disabledLeadingIconColor: Color = Color.Unspecified,
    val disabledTrailingIconColor: Color = Color.Unspecified,
    val selectedContainerColor: Color = Color.Unspecified,
    val disabledSelectedContainerColor: Color = Color.Unspecified,
    val selectedLabelColor: Color = Color.Unspecified,
    val selectedLeadingIconColor: Color = Color.Unspecified,
    val selectedTrailingIconColor: Color = Color.Unspecified,
)

@Immutable
class ChipElevation

object FilterChipDefaults {
    val shape: Shape = CouiCapsuleShape

    @Composable
    fun filterChipColors(
        containerColor: Color = Color.Unspecified,
        labelColor: Color = Color.Unspecified,
        leadingIconColor: Color = Color.Unspecified,
        trailingIconColor: Color = Color.Unspecified,
        disabledContainerColor: Color = Color.Unspecified,
        disabledLabelColor: Color = Color.Unspecified,
        disabledLeadingIconColor: Color = Color.Unspecified,
        disabledTrailingIconColor: Color = Color.Unspecified,
        selectedContainerColor: Color = Color.Unspecified,
        disabledSelectedContainerColor: Color = Color.Unspecified,
        selectedLabelColor: Color = Color.Unspecified,
        selectedLeadingIconColor: Color = Color.Unspecified,
        selectedTrailingIconColor: Color = Color.Unspecified,
    ): SelectableChipColors = SelectableChipColors(
        containerColor = containerColor,
        labelColor = labelColor,
        leadingIconColor = leadingIconColor,
        trailingIconColor = trailingIconColor,
        disabledContainerColor = disabledContainerColor,
        disabledLabelColor = disabledLabelColor,
        disabledLeadingIconColor = disabledLeadingIconColor,
        disabledTrailingIconColor = disabledTrailingIconColor,
        selectedContainerColor = selectedContainerColor,
        disabledSelectedContainerColor = disabledSelectedContainerColor,
        selectedLabelColor = selectedLabelColor,
        selectedLeadingIconColor = selectedLeadingIconColor,
        selectedTrailingIconColor = selectedTrailingIconColor,
    )

    @Composable
    fun filterChipElevation(
        elevation: androidx.compose.ui.unit.Dp = 0.dp,
        pressedElevation: androidx.compose.ui.unit.Dp = 0.dp,
        focusedElevation: androidx.compose.ui.unit.Dp = 0.dp,
        hoveredElevation: androidx.compose.ui.unit.Dp = 0.dp,
        draggedElevation: androidx.compose.ui.unit.Dp = 0.dp,
        disabledElevation: androidx.compose.ui.unit.Dp = 0.dp,
    ): ChipElevation = ChipElevation()
}

object InputChipDefaults {
    val shape: Shape = CouiCapsuleShape

    @Composable
    fun inputChipColors(
        containerColor: Color = Color.Unspecified,
        labelColor: Color = Color.Unspecified,
        leadingIconColor: Color = Color.Unspecified,
        trailingIconColor: Color = Color.Unspecified,
        disabledContainerColor: Color = Color.Unspecified,
        disabledLabelColor: Color = Color.Unspecified,
        disabledLeadingIconColor: Color = Color.Unspecified,
        disabledTrailingIconColor: Color = Color.Unspecified,
        selectedContainerColor: Color = Color.Unspecified,
        disabledSelectedContainerColor: Color = Color.Unspecified,
        selectedLabelColor: Color = Color.Unspecified,
        selectedLeadingIconColor: Color = Color.Unspecified,
        selectedTrailingIconColor: Color = Color.Unspecified,
    ): SelectableChipColors = FilterChipDefaults.filterChipColors(
        containerColor = containerColor,
        labelColor = labelColor,
        leadingIconColor = leadingIconColor,
        trailingIconColor = trailingIconColor,
        disabledContainerColor = disabledContainerColor,
        disabledLabelColor = disabledLabelColor,
        disabledLeadingIconColor = disabledLeadingIconColor,
        disabledTrailingIconColor = disabledTrailingIconColor,
        selectedContainerColor = selectedContainerColor,
        disabledSelectedContainerColor = disabledSelectedContainerColor,
        selectedLabelColor = selectedLabelColor,
        selectedLeadingIconColor = selectedLeadingIconColor,
        selectedTrailingIconColor = selectedTrailingIconColor,
    )

    @Composable
    fun inputChipElevation(
        elevation: androidx.compose.ui.unit.Dp = 0.dp,
        pressedElevation: androidx.compose.ui.unit.Dp = 0.dp,
    ): ChipElevation = ChipElevation()
}

@Composable
private fun CouiSelectableChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    shape: Shape = CouiCapsuleShape,
    colors: SelectableChipColors = SelectableChipColors(),
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    val scheme = CouiTheme.colorScheme
    // 选中态对齐 COUI「选中的弹出式菜单选项」：强调色 12% 底 + 强调色文字（不再用 MD3 secondaryContainer）
    val selectedContainer = scheme.accentOnSurface.copy(alpha = 0.12f)
    val container = when {
        !enabled -> if (selected) colors.disabledSelectedContainerColor else colors.disabledContainerColor
        selected -> colors.selectedContainerColor.takeIf { it.isSpecified } ?: selectedContainer
        else -> colors.containerColor.takeIf { it.isSpecified } ?: scheme.container
    }.takeIf { it.isSpecified } ?: scheme.container
    val content = when {
        !enabled -> if (selected) colors.disabledLabelColor else colors.disabledLabelColor
        selected -> colors.selectedLabelColor.takeIf { it.isSpecified } ?: scheme.accentOnSurface
        else -> colors.labelColor.takeIf { it.isSpecified } ?: scheme.onSurface
    }.takeIf { it.isSpecified } ?: scheme.onSurface
    val effectiveBorder = border ?: if (!selected) {
        BorderStroke(1.dp, scheme.outlineVariant)
    } else {
        null
    }
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = 36.dp)
            .clip(shape)
            .background(container, shape)
            .then(if (effectiveBorder != null) Modifier.border(effectiveBorder, shape) else Modifier)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Checkbox,
                onClick = onClick,
            )
            .tapThroughWhileScrolling(onClick = onClick, enabled = enabled)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        CompositionLocalProvider(
            LocalContentColor provides content,
            LocalCouiContentColor provides content,
        ) {
            if (leadingIcon != null) leadingIcon()
            label()
            if (trailingIcon != null) trailingIcon()
        }
    }
}

/** COUI 胶囊筛选块（原 `FilterChip`）：连续曲率胶囊、选中强调容器色、未选中细描边。 */
@Composable
fun FilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    shape: Shape = FilterChipDefaults.shape,
    colors: SelectableChipColors = FilterChipDefaults.filterChipColors(),
    elevation: ChipElevation? = null,
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    CouiSelectableChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        shape = shape,
        colors = colors,
        border = border,
        interactionSource = interactionSource,
    )
}

/** COUI 胶囊输入块（原 `InputChip`）。 */
@Composable
fun InputChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    avatar: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    shape: Shape = InputChipDefaults.shape,
    colors: SelectableChipColors = InputChipDefaults.inputChipColors(),
    elevation: ChipElevation? = null,
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    CouiSelectableChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon ?: avatar,
        trailingIcon = trailingIcon,
        shape = shape,
        colors = colors,
        border = border,
        interactionSource = interactionSource,
    )
}
