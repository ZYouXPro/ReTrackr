package com.trackr.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.trackr.core.designsystem.coui.Surface
import com.trackr.core.designsystem.coui.tapThroughWhileScrolling
import com.trackr.core.designsystem.theme.TrackrTheme
import com.trackr.core.designsystem.theme.eta

/**
 * COUI 卡片：与 COUI-Kit Demo 的 `Group` 卡片同一形态——24dp 连续曲率圆角、卡片底色取
 * `CouiTheme.colorScheme.card`（浅色纯白 / 深色半透明提亮），不投硬阴影，可点时带 COUI 按压反馈。
 *
 * @param cornerRadius 静止圆角，默认 24dp（COUI Group 卡片）
 * @param pressedCornerRadius 保留旧参数，COUI 风格不做按压变形
 */
@Composable
fun ExpressiveCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = CouiTheme.colorScheme.card,
    contentColor: Color = Color.Unspecified,
    cornerRadius: Dp = 24.dp,
    pressedCornerRadius: Dp = 24.dp,
    shape: Shape? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cardShape = shape ?: CouiShape(cornerRadius, 3f)
    val resolvedContainer = if (containerColor.isSpecified) containerColor else CouiTheme.colorScheme.card
    val resolvedContent = contentColor.takeIf { it.isSpecified } ?: CouiTheme.colorScheme.onSurface
    val interactionSource = remember { MutableInteractionSource() }
    if (onClick != null) {
        Surface(
            modifier = modifier
                .couiButtonFeedback(CouiTheme.isDark, interactionSource, true, list = true)
                .clickable(interactionSource, indication = null, role = Role.Button, onClick = onClick)
                .tapThroughWhileScrolling(onClick = onClick),
            shape = cardShape,
            color = resolvedContainer,
            contentColor = resolvedContent,
        ) {
            Column(content = content)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = cardShape,
            color = resolvedContainer,
            contentColor = resolvedContent,
        ) {
            Column(content = content)
        }
    }
}

/**
 * 区块标题：COUI 分组标题排版（12sp Medium、次要文字色），对应 Demo 里 `Group` 卡片上方的 `GroupTitle`。
 */
@Composable
fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    count: String? = null,
    trailing: @Composable (RowScope.() -> Unit)? = null,
) {
    Row(
        modifier = modifier.padding(start = 8.dp, end = 0.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CouiText(
            text = title,
            kind = CouiTextKind.GroupTitle,
            color = CouiTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Start,
        )
        if (!count.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            CountPill(count)
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    content = trailing,
                )
            }
        }
    }
}

/** 数量小胶囊：COUI 容器底 + 次要文字色。 */
@Composable
fun CountPill(count: String, modifier: Modifier = Modifier) {
    CouiPill(
        text = count,
        modifier = modifier,
        containerColor = CouiTheme.colorScheme.container,
        contentColor = CouiTheme.colorScheme.onSurfaceVariant,
    )
}

/** 状态胶囊：COUI 胶囊形状 + 指定容器/内容色。 */
@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    CouiPill(
        text = text,
        modifier = modifier,
        containerColor = containerColor,
        contentColor = contentColor,
        textKind = CouiTextKind.ItemSummary,
    )
}

/** 带底色的图标容器：COUI 容器色块 + 强调色图标。 */
@Composable
fun TonalIconBox(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    containerColor: Color = CouiTheme.colorScheme.container,
    contentColor: Color = CouiTheme.colorScheme.accent,
    size: Dp = 40.dp,
    shape: Shape = CouiShape(size / 3),
    contentDescription: String? = null,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(containerColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = contentColor,
            modifier = Modifier.size(size * 0.5f),
        )
    }
}

/**
 * Hero 数字：把「2 分钟」拆成 52sp 的「2」+ 16sp 的「分钟」，基线对齐。
 * 「到站了」「下一班 07:20」这类不是「数字 + 单位」的文案整体按 [fallbackStyle] 排，不拆。
 */
@Composable
fun HeroNumeral(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    numberStyle: TextStyle = MaterialTheme.typography.eta,
    unitStyle: TextStyle = MaterialTheme.typography.titleMedium,
    fallbackStyle: TextStyle = MaterialTheme.typography.headlineMedium,
) {
    val split = splitNumeral(text)
    if (split == null) {
        Text(
            text = text,
            style = fallbackStyle,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier,
        )
    } else {
        Row(modifier = modifier, verticalAlignment = Alignment.Bottom) {
            Text(
                text = split.first,
                style = numberStyle,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = split.second,
                style = unitStyle,
                color = color,
                modifier = Modifier.padding(bottom = 8.dp),
                maxLines = 1,
            )
        }
    }
}

/**
 * 「2 分钟」→ ("2", "分钟")；「12 分钟」→ ("12", "分钟")。
 * 只在前半是纯数字、后半不超过 4 个字时拆，其余（「到站了」「下一班 07:20」）不拆。
 */
internal fun splitNumeral(text: String): Pair<String, String>? {
    val index = text.indexOf(' ')
    if (index <= 0 || index == text.lastIndex) return null
    val number = text.substring(0, index)
    val unit = text.substring(index + 1)
    if (number.length > 4 || !number.all { it.isDigit() || it == '.' }) return null
    if (unit.length > 4 || unit.any { it.isWhitespace() }) return null
    return number to unit
}

/** 小标题行（带色块图标 + 标题 + 副标题）：设置页、关于页的入口行样式。 */
@Composable
fun IconTitleBlock(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    containerColor: Color = CouiTheme.colorScheme.container,
    contentColor: Color = CouiTheme.colorScheme.accent,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        TonalIconBox(icon = icon, containerColor = containerColor, contentColor = contentColor)
        Spacer(Modifier.width(TrackrTheme.dimens.spaceM))
        Column(verticalArrangement = Arrangement.Center) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = LocalContentColor.current)
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = CouiTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** 供自定义内容沿用卡片内边距，避免每处手写 18dp。 */
@Composable
fun CardContent(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.padding(TrackrTheme.dimens.cardPadding), content = content)
}
