@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.trackr.core.designsystem.coui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.button.Button as CouiButton
import com.itos.coui.button.CouiButtonColors
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.theme.CouiTheme

/** 兼容层按钮配色：未指定（Unspecified）的角色由 COUI-Kit 按当前主题 / 按钮层级取默认值。 */
@Immutable
data class ButtonColors(
    val containerColor: Color = Color.Unspecified,
    val contentColor: Color = Color.Unspecified,
    val disabledContainerColor: Color = Color.Unspecified,
    val disabledContentColor: Color = Color.Unspecified,
)

@Immutable
data class IconButtonColors(
    val containerColor: Color = Color.Unspecified,
    val contentColor: Color = Color.Unspecified,
    val disabledContainerColor: Color = Color.Unspecified,
    val disabledContentColor: Color = Color.Unspecified,
)

/** COUI 按钮的投影由轮廓光 / 跟手光提供，这里保留参数只是为了兼容旧调用。 */
@Immutable
class ButtonElevation

object ButtonDefaults {
    /** COUI 按钮默认内边距（水平 12dp、垂直 4dp）。 */
    val ContentPadding: PaddingValues = CouiButtonDefaults.contentPadding

    @Composable
    fun buttonColors(
        containerColor: Color = Color.Unspecified,
        contentColor: Color = Color.Unspecified,
        disabledContainerColor: Color = Color.Unspecified,
        disabledContentColor: Color = Color.Unspecified,
    ): ButtonColors = ButtonColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)

    @Composable
    fun textButtonColors(
        containerColor: Color = Color.Unspecified,
        contentColor: Color = Color.Unspecified,
        disabledContainerColor: Color = Color.Unspecified,
        disabledContentColor: Color = Color.Unspecified,
    ): ButtonColors = ButtonColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)

    @Composable
    fun outlinedButtonColors(
        containerColor: Color = Color.Unspecified,
        contentColor: Color = Color.Unspecified,
        disabledContainerColor: Color = Color.Unspecified,
        disabledContentColor: Color = Color.Unspecified,
    ): ButtonColors = ButtonColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)

    @Composable
    fun filledTonalButtonColors(
        containerColor: Color = Color.Unspecified,
        contentColor: Color = Color.Unspecified,
        disabledContainerColor: Color = Color.Unspecified,
        disabledContentColor: Color = Color.Unspecified,
    ): ButtonColors = ButtonColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)

    @Composable
    fun buttonElevation(
        defaultElevation: Dp = 0.dp,
        pressedElevation: Dp = 0.dp,
        focusedElevation: Dp = 0.dp,
        hoveredElevation: Dp = 0.dp,
        disabledElevation: Dp = 0.dp,
    ): ButtonElevation = ButtonElevation()
}

object IconButtonDefaults {
    @Composable
    fun iconButtonColors(
        containerColor: Color = Color.Unspecified,
        contentColor: Color = Color.Unspecified,
        disabledContainerColor: Color = Color.Unspecified,
        disabledContentColor: Color = Color.Unspecified,
    ): IconButtonColors = IconButtonColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)

    @Composable
    fun filledTonalIconButtonColors(
        containerColor: Color = Color.Unspecified,
        contentColor: Color = Color.Unspecified,
        disabledContainerColor: Color = Color.Unspecified,
        disabledContentColor: Color = Color.Unspecified,
    ): IconButtonColors = IconButtonColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)
}

/** 把兼容配色映射成 COUI 按钮配色：只覆盖宿主显式指定的角色，其余交给 COUI 主题默认值。 */
@Composable
internal fun resolveCouiButtonColors(
    style: CouiButtonStyle,
    explicit: ButtonColors,
): CouiButtonColors {
    val dark = CouiTheme.isDark
    val base = when (style) {
        CouiButtonStyle.Primary -> CouiButtonDefaults.primaryColors(dark)
        CouiButtonStyle.Secondary -> CouiButtonDefaults.secondaryColors(dark)
        CouiButtonStyle.Transparent -> CouiButtonDefaults.transparentColors(dark)
    }
    if (!explicit.containerColor.isSpecified && !explicit.contentColor.isSpecified &&
        !explicit.disabledContainerColor.isSpecified && !explicit.disabledContentColor.isSpecified
    ) return base
    return base.copy(
        surface = explicit.containerColor.takeIf { it.isSpecified } ?: base.surface,
        content = explicit.contentColor.takeIf { it.isSpecified } ?: base.content,
        disabledSurface = explicit.disabledContainerColor.takeIf { it.isSpecified } ?: base.disabledSurface,
        disabledContent = explicit.disabledContentColor.takeIf { it.isSpecified } ?: base.disabledContent,
    )
}

@Composable
private fun resolveCouiButtonColors(
    style: CouiButtonStyle,
    explicit: IconButtonColors,
): CouiButtonColors = resolveCouiButtonColors(
    style,
    ButtonColors(
        explicit.containerColor,
        explicit.contentColor,
        explicit.disabledContainerColor,
        explicit.disabledContentColor,
    ),
)

/** 弹窗操作按钮解析结果：COUI 按钮层级与配色。 */
internal data class DialogRoleButtonSpec(
    val style: CouiButtonStyle,
    val colors: CouiButtonColors,
)

/**
 * 解析弹窗操作按钮样式与配色：
 * - [DialogActionRole.Destructive]：对齐 COUI-Kit 原厂 `Dialog.kt`，使用中性次按钮底 + 警示红字（禁用态 0.38 透明），不叠主题蓝底；
 * - [DialogActionRole.Primary]：若调用方显式指定了文字色但未指定底色（例如传入错误红），自动退回中性次按钮底防混色，否则使用主题强调色填底白字；
 * - [DialogActionRole.Secondary]：中性次按钮底。
 */
internal fun resolveDialogRoleButtonSpec(
    role: DialogActionRole,
    primaryBase: CouiButtonColors,
    secondaryBase: CouiButtonColors,
    destructiveColor: Color,
    explicit: ButtonColors = ButtonColors(),
): DialogRoleButtonSpec {
    return when (role) {
        DialogActionRole.Destructive -> {
            val content = explicit.contentColor.takeIf { it.isSpecified } ?: destructiveColor
            val disabledContent = explicit.disabledContentColor.takeIf { it.isSpecified } ?: content.copy(alpha = 0.38f)
            DialogRoleButtonSpec(
                style = CouiButtonStyle.Secondary,
                colors = secondaryBase.copy(
                    surface = explicit.containerColor.takeIf { it.isSpecified } ?: secondaryBase.surface,
                    content = content,
                    disabledSurface = explicit.disabledContainerColor.takeIf { it.isSpecified } ?: secondaryBase.disabledSurface,
                    disabledContent = disabledContent,
                ),
            )
        }

        DialogActionRole.Primary -> {
            if (explicit.contentColor.isSpecified && !explicit.containerColor.isSpecified) {
                val content = explicit.contentColor
                val disabledContent = explicit.disabledContentColor.takeIf { it.isSpecified } ?: content.copy(alpha = 0.38f)
                DialogRoleButtonSpec(
                    style = CouiButtonStyle.Secondary,
                    colors = secondaryBase.copy(
                        content = content,
                        disabledSurface = explicit.disabledContainerColor.takeIf { it.isSpecified } ?: secondaryBase.disabledSurface,
                        disabledContent = disabledContent,
                    ),
                )
            } else {
                DialogRoleButtonSpec(
                    style = CouiButtonStyle.Primary,
                    colors = primaryBase.copy(
                        surface = explicit.containerColor.takeIf { it.isSpecified } ?: primaryBase.surface,
                        content = explicit.contentColor.takeIf { it.isSpecified } ?: primaryBase.content,
                        disabledSurface = explicit.disabledContainerColor.takeIf { it.isSpecified } ?: primaryBase.disabledSurface,
                        disabledContent = explicit.disabledContentColor.takeIf { it.isSpecified } ?: primaryBase.disabledContent,
                    ),
                )
            }
        }

        DialogActionRole.Secondary -> DialogRoleButtonSpec(
            style = CouiButtonStyle.Secondary,
            colors = secondaryBase.copy(
                surface = explicit.containerColor.takeIf { it.isSpecified } ?: secondaryBase.surface,
                content = explicit.contentColor.takeIf { it.isSpecified } ?: secondaryBase.content,
                disabledSurface = explicit.disabledContainerColor.takeIf { it.isSpecified } ?: secondaryBase.disabledSurface,
                disabledContent = explicit.disabledContentColor.takeIf { it.isSpecified } ?: secondaryBase.disabledContent,
            ),
        )
    }
}

/**
 * 弹窗操作按钮（COUI-Kit Demo 确认弹窗同款）：
 * 等宽填满 `weight(1f)` 的槽位，最小高 44dp：
 * - 确定（Primary）= 主题强调色填底白字；
 * - 危险确认（Destructive）= 中性半透明底 + COUI 警示红字；
 * - 取消（Secondary）= 中性半透明底。
 */
@Composable
private fun DialogRoleButton(
    role: DialogActionRole,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    explicitColors: ButtonColors,
    content: @Composable RowScope.() -> Unit,
) {
    val dark = CouiTheme.isDark
    val spec = resolveDialogRoleButtonSpec(
        role = role,
        primaryBase = CouiButtonDefaults.primaryColors(dark),
        secondaryBase = CouiButtonDefaults.secondaryColors(dark),
        destructiveColor = CouiDialogDefaults.colors(dark).destructive,
        explicit = explicitColors,
    )
    val effectiveContentColor = if (enabled) spec.colors.content else spec.colors.disabledContent
    CouiButton(
        modifier = modifier.fillMaxWidth().heightIn(min = CouiDialogDefaults.buttonHeight),
        onClick = onClick,
        enabled = enabled,
        style = spec.style,
        colors = spec.colors,
        contentPadding = PaddingValues(
            horizontal = CouiDialogDefaults.buttonHorizontalPadding,
            vertical = 4.dp,
        ),
    ) {
        CompositionLocalProvider(LocalContentColor provides effectiveContentColor) {
            content()
        }
    }
}

/**
 * COUI 胶囊主按钮。沿用 M3 `Button(onClick, modifier, enabled, shape, colors, elevation, border, contentPadding, interactionSource) { content }`
 * 的调用形态，实际外观完全由 COUI-Kit 绘制（平滑胶囊、按压形变、轮廓光 / 跟手光）。
 */
@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
    colors: ButtonColors = ButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = CouiButtonDefaults.contentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val dialogRole = LocalDialogActionRole.current
    if (dialogRole != null) {
        DialogRoleButton(dialogRole, onClick, modifier, enabled, colors, content)
        return
    }
    val couiColors = resolveCouiButtonColors(CouiButtonStyle.Primary, colors)
    val effectiveModifier = if (border != null) modifier.border(border, CouiCapsuleShape) else modifier
    CouiButton(
        modifier = effectiveModifier,
        onClick = onClick,
        enabled = enabled,
        style = CouiButtonStyle.Primary,
        colors = couiColors,
        contentPadding = contentPadding,
        content = content,
    )
}

/** COUI 透明胶囊按钮（原 TextButton）。 */
@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
    colors: ButtonColors = ButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = CouiButtonDefaults.contentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val dialogRole = LocalDialogActionRole.current
    if (dialogRole != null) {
        DialogRoleButton(dialogRole, onClick, modifier, enabled, colors, content)
        return
    }
    val couiColors = resolveCouiButtonColors(CouiButtonStyle.Transparent, colors)
    val effectiveModifier = if (border != null) modifier.border(border, CouiCapsuleShape) else modifier
    CouiButton(
        modifier = effectiveModifier,
        onClick = onClick,
        enabled = enabled,
        style = CouiButtonStyle.Transparent,
        colors = couiColors,
        contentPadding = contentPadding,
        content = content,
    )
}

/** COUI 次按钮（原 OutlinedButton，改为 COUI 的轻填充胶囊）。 */
@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
    colors: ButtonColors = ButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = CouiButtonDefaults.contentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val dialogRole = LocalDialogActionRole.current
    if (dialogRole != null) {
        DialogRoleButton(dialogRole, onClick, modifier, enabled, colors, content)
        return
    }
    val couiColors = resolveCouiButtonColors(CouiButtonStyle.Secondary, colors)
    val effectiveModifier = if (border != null) modifier.border(border, CouiCapsuleShape) else modifier
    CouiButton(
        modifier = effectiveModifier,
        onClick = onClick,
        enabled = enabled,
        style = CouiButtonStyle.Secondary,
        colors = couiColors,
        contentPadding = contentPadding,
        content = content,
    )
}

/** COUI 次按钮（原 FilledTonalButton）。 */
@Composable
fun FilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
    colors: ButtonColors = ButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = CouiButtonDefaults.contentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val dialogRole = LocalDialogActionRole.current
    if (dialogRole != null) {
        DialogRoleButton(dialogRole, onClick, modifier, enabled, colors, content)
        return
    }
    val couiColors = resolveCouiButtonColors(CouiButtonStyle.Secondary, colors)
    val effectiveModifier = if (border != null) modifier.border(border, CouiCapsuleShape) else modifier
    CouiButton(
        modifier = effectiveModifier,
        onClick = onClick,
        enabled = enabled,
        style = CouiButtonStyle.Secondary,
        colors = couiColors,
        contentPadding = contentPadding,
        content = content,
    )
}

/** 圆形 COUI 按钮（原 IconButton）。有容器色走 Secondary 填充胶囊，否则走 Transparent。 */
@Composable
fun IconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CouiCapsuleShape,
    colors: IconButtonColors = IconButtonColors(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    val style = if (colors.containerColor.isSpecified) CouiButtonStyle.Secondary else CouiButtonStyle.Transparent
    CouiButton(
        modifier = modifier,
        onClick = onClick,
        enabled = enabled,
        style = style,
        colors = resolveCouiButtonColors(style, colors),
        contentPadding = PaddingValues(0.dp),
    ) { content() }
}

@Composable
fun FilledTonalIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CouiCapsuleShape,
    colors: IconButtonColors = IconButtonColors(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    CouiButton(
        modifier = modifier,
        onClick = onClick,
        enabled = enabled,
        style = CouiButtonStyle.Secondary,
        colors = resolveCouiButtonColors(CouiButtonStyle.Secondary, colors),
        contentPadding = PaddingValues(0.dp),
    ) { content() }
}

/** COUI 扩展胶囊悬浮按钮（原 ExtendedFloatingActionButton）：收起时只留图标，展开时图标 + 文字。 */
@Composable
fun ExtendedFloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = true,
    icon: @Composable () -> Unit = {},
    text: @Composable () -> Unit = {},
    shape: Shape = CouiCapsuleShape,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    elevation: ButtonElevation? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
) {
    val couiColors = resolveCouiButtonColors(
        CouiButtonStyle.Primary,
        ButtonColors(containerColor = containerColor, contentColor = contentColor),
    )
    CouiButton(
        modifier = modifier,
        onClick = onClick,
        style = CouiButtonStyle.Primary,
        colors = couiColors,
        contentPadding = contentPadding,
    ) {
        icon()
        if (expanded) {
            Spacer(Modifier.width(8.dp))
            text()
        }
    }
}

/** COUI 圆形悬浮按钮（原 FloatingActionButton）。 */
@Composable
fun FloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = CouiCapsuleShape,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    elevation: ButtonElevation? = null,
    content: @Composable () -> Unit,
) {
    val couiColors = resolveCouiButtonColors(
        CouiButtonStyle.Primary,
        ButtonColors(containerColor = containerColor, contentColor = contentColor),
    )
    CouiButton(
        modifier = modifier,
        onClick = onClick,
        style = CouiButtonStyle.Primary,
        colors = couiColors,
        contentPadding = PaddingValues(0.dp),
    ) { content() }
}

object FloatingActionButtonDefaults {
    fun elevation(
        defaultElevation: Dp = 0.dp,
        pressedElevation: Dp = 0.dp,
        focusedElevation: Dp = 0.dp,
        hoveredElevation: Dp = 0.dp,
        loweredElevation: Dp = 0.dp,
    ): ButtonElevation = ButtonElevation()
}
