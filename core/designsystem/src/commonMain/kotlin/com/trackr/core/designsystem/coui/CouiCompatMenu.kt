@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.trackr.core.designsystem.coui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.itos.coui.shape.CouiShape
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiContentColor
import com.trackr.core.designsystem.theme.TrackrShape
import kotlin.math.roundToInt

private val MenuSingleItemShape = CouiShape(20.dp, 3f)
private val MenuDefaultItemShape = CouiShape(18.dp, 3f)

/** 菜单项形状：首尾大圆角、中间小圆角，选中态使用同一形状。 */
@Immutable
data class MenuItemShape(
    val shape: Shape,
    val selectedShape: Shape,
    val pressedShape: Shape = selectedShape,
)

/** 菜单项配色：未指定项走 COUI 主题默认值。 */
@Immutable
data class MenuItemColors(
    val textColor: Color = Color.Unspecified,
    val leadingIconColor: Color = Color.Unspecified,
    val trailingIconColor: Color = Color.Unspecified,
    val containerColor: Color = Color.Unspecified,
    val disabledTextColor: Color = Color.Unspecified,
    val disabledLeadingIconColor: Color = Color.Unspecified,
    val disabledTrailingIconColor: Color = Color.Unspecified,
    val disabledContainerColor: Color = Color.Unspecified,
    val selectedContainerColor: Color = Color.Unspecified,
    val selectedTextColor: Color = Color.Unspecified,
    val selectedLeadingIconColor: Color = Color.Unspecified,
    val selectedTrailingIconColor: Color = Color.Unspecified,
)

object MenuDefaults {
    val LeadingIconSize: Dp = 24.dp
    val DropdownMenuSelectableItemContentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
    val DropdownMenuItemContentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 0.dp)

    fun groupShape(index: Int, count: Int): Shape = TrackrShape.card

    fun itemShape(index: Int, count: Int): MenuItemShape {
        if (count <= 1) {
            return MenuItemShape(shape = MenuSingleItemShape, selectedShape = MenuSingleItemShape)
        }
        val top = if (index == 0) 20.dp else 10.dp
        val bottom = if (index == count - 1) 20.dp else 10.dp
        val shape = RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
        return MenuItemShape(shape = shape, selectedShape = shape)
    }

    @Composable
    fun itemColors(
        textColor: Color = Color.Unspecified,
        leadingIconColor: Color = Color.Unspecified,
        trailingIconColor: Color = Color.Unspecified,
        containerColor: Color = Color.Unspecified,
        disabledTextColor: Color = Color.Unspecified,
        disabledLeadingIconColor: Color = Color.Unspecified,
        disabledTrailingIconColor: Color = Color.Unspecified,
        disabledContainerColor: Color = Color.Unspecified,
    ): MenuItemColors = MenuItemColors(
        textColor = textColor,
        leadingIconColor = leadingIconColor,
        trailingIconColor = trailingIconColor,
        containerColor = containerColor,
        disabledTextColor = disabledTextColor,
        disabledLeadingIconColor = disabledLeadingIconColor,
        disabledTrailingIconColor = disabledTrailingIconColor,
        disabledContainerColor = disabledContainerColor,
    )

    @Composable
    fun selectableItemColors(
        selectedContainerColor: Color = Color.Unspecified,
        selectedTextColor: Color = Color.Unspecified,
        selectedLeadingIconColor: Color = Color.Unspecified,
        selectedTrailingIconColor: Color = Color.Unspecified,
        containerColor: Color = Color.Unspecified,
        textColor: Color = Color.Unspecified,
        leadingIconColor: Color = Color.Unspecified,
        trailingIconColor: Color = Color.Unspecified,
        disabledSelectedContainerColor: Color = Color.Unspecified,
        disabledContainerColor: Color = Color.Unspecified,
        disabledTextColor: Color = Color.Unspecified,
        disabledLeadingIconColor: Color = Color.Unspecified,
        disabledTrailingIconColor: Color = Color.Unspecified,
    ): MenuItemColors = MenuItemColors(
        textColor = textColor,
        leadingIconColor = leadingIconColor,
        trailingIconColor = trailingIconColor,
        containerColor = containerColor,
        disabledTextColor = disabledTextColor,
        disabledLeadingIconColor = disabledLeadingIconColor,
        disabledTrailingIconColor = disabledTrailingIconColor,
        disabledContainerColor = disabledContainerColor,
        selectedContainerColor = selectedContainerColor,
        selectedTextColor = selectedTextColor,
        selectedLeadingIconColor = selectedLeadingIconColor,
        selectedTrailingIconColor = selectedTrailingIconColor,
    )
}

private class CouiDropdownPositionProvider(
    private val offset: DpOffset,
    private val density: Float,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val gap = (4f * density).roundToInt()
        val dx = (offset.x.value * density).roundToInt()
        val dy = (offset.y.value * density).roundToInt()
        val preferredX = anchorBounds.left + dx
        val maxX = (windowSize.width - popupContentSize.width).coerceAtLeast(0)
        val x = preferredX.coerceIn(0, maxX)
        val below = anchorBounds.bottom + gap + dy
        val above = anchorBounds.top - gap - popupContentSize.height + dy
        val y = if (below + popupContentSize.height <= windowSize.height) {
            below.coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0))
        } else {
            above.coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0))
        }
        return IntOffset(x, y)
    }
}

/**
 * COUI 菜单弹层：不画底，只负责定位与窗口；底色交给 [DropdownMenuGroup]，
 * 保留 M3 新版 `DropdownMenuPopup` 的调用形态。
 */
@Composable
fun DropdownMenuPopup(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 0.dp),
    scrollState: androidx.compose.foundation.ScrollState = rememberScrollState(),
    properties: PopupProperties = PopupProperties(focusable = true),
    shape: Shape = TrackrShape.card,
    containerColor: Color = Color.Unspecified,
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 8.dp,
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!expanded) return
    val density = LocalDensity.current.density
    val positionProvider = remember(offset, density) { CouiDropdownPositionProvider(offset, density) }
    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismissRequest,
        properties = properties,
    ) {
        Column(modifier = modifier) {
            content()
        }
    }
}

/** COUI 菜单容器：连续曲率大圆角 + COUI 菜单底色 + 柔和投影。 */
@Composable
fun DropdownMenuGroup(
    shapes: Shape = TrackrShape.card,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = CouiTheme.colorScheme
    Column(
        modifier = modifier
            .shadow(10.dp, shapes, clip = false)
            .clip(shapes)
            .background(scheme.menuSurface, shapes)
            .padding(vertical = 6.dp, horizontal = 6.dp),
    ) {
        content()
    }
}

/** COUI 下拉菜单（普通项）：保留 M3 `DropdownMenu(expanded, onDismissRequest, …) { items }` 写法。 */
@Composable
fun DropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 0.dp),
    scrollState: androidx.compose.foundation.ScrollState = rememberScrollState(),
    properties: PopupProperties = PopupProperties(focusable = true),
    shape: Shape = TrackrShape.card,
    containerColor: Color = Color.Unspecified,
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 8.dp,
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!expanded) return
    val density = LocalDensity.current.density
    val positionProvider = remember(offset, density) { CouiDropdownPositionProvider(offset, density) }
    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismissRequest,
        properties = properties,
    ) {
        val scheme = CouiTheme.colorScheme
        val container = containerColor.takeIf { it.isSpecified } ?: scheme.menuSurface
        Column(
            modifier = modifier
                .shadow(shadowElevation, shape, clip = false)
                .clip(shape)
                .background(container, shape)
                .then(if (border != null) Modifier.border(border, shape) else Modifier)
                .verticalScroll(scrollState)
                .padding(vertical = 6.dp, horizontal = 6.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun MenuItemContent(
    modifier: Modifier,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean,
    colors: MenuItemColors,
    shape: Shape,
    contentPadding: PaddingValues,
    interactionSource: MutableInteractionSource?,
    leadingIcon: (@Composable () -> Unit)?,
    trailingIcon: (@Composable () -> Unit)?,
    text: @Composable () -> Unit,
) {
    val scheme = CouiTheme.colorScheme
    // 选中项对齐 COUI「选中的弹出式菜单选项」：强调色 12% 底 + 强调色文字（不再用 MD3 secondaryContainer）
    val selectedContainer = scheme.accentOnSurface.copy(alpha = 0.12f)
    val container = when {
        !enabled -> colors.disabledContainerColor.takeIf { it.isSpecified } ?: Color.Transparent
        selected -> colors.selectedContainerColor.takeIf { it.isSpecified } ?: selectedContainer
        else -> colors.containerColor.takeIf { it.isSpecified } ?: Color.Transparent
    }
    val textColor = when {
        !enabled -> colors.disabledTextColor.takeIf { it.isSpecified } ?: scheme.onSurfaceVariant
        selected -> colors.selectedTextColor.takeIf { it.isSpecified }
            ?: colors.textColor.takeIf { it.isSpecified }
            ?: scheme.accentOnSurface
        else -> colors.textColor.takeIf { it.isSpecified } ?: scheme.onSurface
    }
    val iconColor = when {
        !enabled -> colors.disabledLeadingIconColor.takeIf { it.isSpecified } ?: scheme.onSurfaceVariant
        selected -> colors.selectedLeadingIconColor.takeIf { it.isSpecified } ?: textColor
        else -> colors.leadingIconColor.takeIf { it.isSpecified } ?: textColor
    }
    val trailingColor = when {
        !enabled -> colors.disabledTrailingIconColor.takeIf { it.isSpecified } ?: scheme.onSurfaceVariant
        selected -> colors.selectedTrailingIconColor.takeIf { it.isSpecified } ?: textColor
        else -> colors.trailingIconColor.takeIf { it.isSpecified } ?: textColor
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .padding(horizontal = 2.dp, vertical = 1.dp)
            .clip(shape)
            .background(container, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .tapThroughWhileScrolling(onClick = onClick, enabled = enabled)
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (leadingIcon != null) {
            CompositionLocalProvider(
                LocalContentColor provides iconColor,
                LocalCouiContentColor provides iconColor,
            ) { leadingIcon() }
        }
        Box(modifier = Modifier.weight(1f)) {
            CompositionLocalProvider(
                LocalContentColor provides textColor,
                LocalCouiContentColor provides textColor,
            ) { text() }
        }
        if (trailingIcon != null) {
            CompositionLocalProvider(
                LocalContentColor provides trailingColor,
                LocalCouiContentColor provides trailingColor,
            ) { trailingIcon() }
        }
    }
}

/** COUI 菜单项（普通点击项）。 */
@Composable
fun DropdownMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    colors: MenuItemColors = MenuDefaults.itemColors(),
    contentPadding: PaddingValues = MenuDefaults.DropdownMenuItemContentPadding,
    interactionSource: MutableInteractionSource? = null,
) {
    MenuItemContent(
        modifier = modifier,
        selected = false,
        onClick = onClick,
        enabled = enabled,
        colors = colors,
        shape = MenuDefaultItemShape,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        text = text,
    )
}

/** COUI 可选菜单项：选中项胶囊底 + 图标，保留 `shapes` / `colors` 调用形态。 */
@Composable
fun SelectableDropdownMenuItem(
    selected: Boolean,
    onClick: () -> Unit,
    text: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    selectedLeadingIcon: (@Composable () -> Unit)? = null,
    selectedTrailingIcon: (@Composable () -> Unit)? = null,
    shapes: MenuItemShape? = null,
    colors: MenuItemColors = MenuDefaults.selectableItemColors(),
    enabled: Boolean = true,
    contentPadding: PaddingValues = MenuDefaults.DropdownMenuSelectableItemContentPadding,
    interactionSource: MutableInteractionSource? = null,
) {
    val shape = if (selected) shapes?.selectedShape ?: MenuDefaultItemShape else shapes?.shape ?: MenuDefaultItemShape
    MenuItemContent(
        modifier = modifier,
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        colors = colors,
        shape = shape,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        leadingIcon = if (selected) selectedLeadingIcon ?: leadingIcon else leadingIcon,
        trailingIcon = if (selected) selectedTrailingIcon ?: trailingIcon else trailingIcon,
        text = text,
    )
}
