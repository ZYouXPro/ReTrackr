@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.trackr.core.designsystem.coui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiContentColor
import com.trackr.core.designsystem.theme.TrackrShape

/**
 * COUI-Kit 版本的 `Surface`：保留 M3 的调用形态（shape / color / contentColor / border / onClick），
 * 绘制走连续曲率裁剪 + 内容色向下传递，供页面里的卡片、色块、可点击容器继续使用。
 */
@Composable
fun Surface(
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    color: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = contentColorFor(color),
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    border: BorderStroke? = null,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .then(if (shadowElevation > 0.dp) Modifier.shadow(shadowElevation, shape, clip = false) else Modifier)
            .clip(shape)
            .background(color, shape)
            .then(if (border != null) Modifier.border(border, shape) else Modifier),
        propagateMinConstraints = true,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides contentColor,
            LocalCouiContentColor provides contentColor,
        ) { content() }
    }
}

/** 可点击的 COUI `Surface`（原 M3 的 `Surface(onClick = …)`）。 */
@Composable
fun Surface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
    color: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = contentColorFor(color),
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .then(if (shadowElevation > 0.dp) Modifier.shadow(shadowElevation, shape, clip = false) else Modifier)
            .clip(shape)
            .background(color, shape)
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
            // 按压加深蒙层（COUI 列表项同款），点城市名等可点卡片时能看到明显的按下反馈
            .couiButtonFeedback(CouiTheme.isDark, source, enabled)
            .clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick)
            // 惯性滚动中第一下点击被滚动容器消费时补发点击，避免要点两次
            .tapThroughWhileScrolling(onClick = onClick, enabled = enabled),
        propagateMinConstraints = true,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides contentColor,
            LocalCouiContentColor provides contentColor,
        ) { content() }
    }
}

/** 卡片配色：未指定的角色交给 COUI 主题（卡片底色取 `CouiColorScheme.card`，即应用 `surfaceBright`）。 */
@Immutable
data class CardColors(
    val containerColor: Color = Color.Unspecified,
    val contentColor: Color = Color.Unspecified,
    val disabledContainerColor: Color = Color.Unspecified,
    val disabledContentColor: Color = Color.Unspecified,
)

/** COUI 卡片使用连续曲率 + 材质，不投硬阴影；保留类型只为兼容旧调用。 */
@Immutable
class CardElevation

object CardDefaults {
    val shape: Shape
        @Composable get() = TrackrShape.card

    @Composable
    fun cardColors(
        containerColor: Color = Color.Unspecified,
        contentColor: Color = Color.Unspecified,
        disabledContainerColor: Color = Color.Unspecified,
        disabledContentColor: Color = Color.Unspecified,
    ): CardColors = CardColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)

    @Composable
    fun filledCardColors(
        containerColor: Color = Color.Unspecified,
        contentColor: Color = Color.Unspecified,
        disabledContainerColor: Color = Color.Unspecified,
        disabledContentColor: Color = Color.Unspecified,
    ): CardColors = cardColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)

    @Composable
    fun elevatedCardColors(
        containerColor: Color = Color.Unspecified,
        contentColor: Color = Color.Unspecified,
        disabledContainerColor: Color = Color.Unspecified,
        disabledContentColor: Color = Color.Unspecified,
    ): CardColors = cardColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)

    @Composable
    fun outlinedCardColors(
        containerColor: Color = Color.Unspecified,
        contentColor: Color = Color.Unspecified,
        disabledContainerColor: Color = Color.Unspecified,
        disabledContentColor: Color = Color.Unspecified,
    ): CardColors = cardColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)

    @Composable
    fun cardElevation(
        defaultElevation: Dp = 0.dp,
        pressedElevation: Dp = 0.dp,
        focusedElevation: Dp = 0.dp,
        hoveredElevation: Dp = 0.dp,
        draggedElevation: Dp = 0.dp,
        disabledElevation: Dp = 0.dp,
    ): CardElevation = CardElevation()

    @Composable
    fun filledCardElevation(
        defaultElevation: Dp = 0.dp,
        pressedElevation: Dp = 0.dp,
        focusedElevation: Dp = 0.dp,
        hoveredElevation: Dp = 0.dp,
        draggedElevation: Dp = 0.dp,
        disabledElevation: Dp = 0.dp,
    ): CardElevation = CardElevation()

    @Composable
    fun elevatedCardElevation(
        defaultElevation: Dp = 0.dp,
        pressedElevation: Dp = 0.dp,
        focusedElevation: Dp = 0.dp,
        hoveredElevation: Dp = 0.dp,
        draggedElevation: Dp = 0.dp,
        disabledElevation: Dp = 0.dp,
    ): CardElevation = CardElevation()

    @Composable
    fun outlinedCardElevation(
        defaultElevation: Dp = 0.dp,
        pressedElevation: Dp = 0.dp,
        focusedElevation: Dp = 0.dp,
        hoveredElevation: Dp = 0.dp,
        draggedElevation: Dp = 0.dp,
        disabledElevation: Dp = 0.dp,
    ): CardElevation = CardElevation()
}

@Composable
private fun resolveCardColors(colors: CardColors, enabled: Boolean): Pair<Color, Color> {
    val defaultContainer = CouiTheme.colorScheme.card
    val defaultContent = CouiTheme.colorScheme.onSurface
    val container = if (enabled) {
        colors.containerColor.takeIf { it.isSpecified } ?: defaultContainer
    } else {
        colors.disabledContainerColor.takeIf { it.isSpecified } ?: defaultContainer
    }
    val content = if (enabled) {
        colors.contentColor.takeIf { it.isSpecified } ?: contentColorFor(container).takeIf { it.isSpecified } ?: defaultContent
    } else {
        colors.disabledContentColor.takeIf { it.isSpecified } ?: defaultContent.copy(alpha = 0.38f)
    }
    return container to content
}

/** COUI 卡片：24dp 连续曲率、卡片底色跟随 COUI 主题；可点击时整卡可点。 */
@Composable
fun Card(
    modifier: Modifier = Modifier,
    shape: Shape = CardDefaults.shape,
    colors: CardColors = CardDefaults.cardColors(),
    elevation: CardElevation = CardDefaults.cardElevation(),
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val (container, contentColor) = resolveCardColors(colors, enabled = true)
    Surface(
        modifier = modifier,
        shape = shape,
        color = container,
        contentColor = contentColor,
        border = border,
    ) {
        Column(content = content)
    }
}

@Composable
fun Card(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CardDefaults.shape,
    colors: CardColors = CardDefaults.cardColors(),
    elevation: CardElevation = CardDefaults.cardElevation(),
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val (container, contentColor) = resolveCardColors(colors, enabled = enabled)
    Surface(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        color = container,
        contentColor = contentColor,
        border = border,
        interactionSource = interactionSource,
    ) {
        Column(content = content)
    }
}

/** COUI 分隔线：1dp 轨道、`outlineVariant` 细线。 */
@Composable
fun HorizontalDivider(
    modifier: Modifier = Modifier,
    thickness: Dp = 1.dp,
    color: Color = MaterialTheme.colorScheme.outlineVariant,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(thickness)
            .background(color)
    )
}

/** 保留给旧代码读取圆角矩形的形状。 */
internal val DefaultRectangleShape: Shape = RectangleShape

/** 保留给旧代码构造圆角形状。 */
internal fun defaultRoundedShape(radius: Dp): Shape = RoundedCornerShape(radius)
