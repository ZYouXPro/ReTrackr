package com.trackr.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.trackr.core.designsystem.coui.Surface
import com.trackr.core.designsystem.theme.TrackrShape
import com.trackr.core.designsystem.theme.TrackrTheme

/**
 * 分组卡片（COUI 版）：沿用 COUI `Group` 的连续曲率卡片形态（24dp 平滑圆角、16dp 水平边距、
 * 卡片底色取 `CouiTheme.colorScheme.card`）。保留旧的 [SegmentedGroup] 调用形态，但间距改为 COUI 组间距。
 */
val SegmentedOuterRadius = 24.dp
val SegmentedInnerRadius = 24.dp
val SegmentedGap = 12.dp

/** COUI 分组卡片圆角：整组统一 24dp 连续曲率。 */
fun segmentedShape(index: Int, count: Int): Shape = CouiShape(24.dp, 3f)

/** 当前卡片形状，由 [SegmentedGroup] 提供。 */
val LocalSegmentedShape = compositionLocalOf<Shape> { CouiShape(24.dp, 3f) }

/**
 * 把**画出来的内容**裁进给定形状，包括 `clickable` / `toggleable` 画的按压水波纹。
 * 只用绘制阶段裁切，命中测试保持原样。
 */
fun Modifier.clipContentTo(shape: Shape): Modifier = this.drawWithCache {
    val outlinePath = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
    onDrawWithContent {
        clipPath(outlinePath) { this@onDrawWithContent.drawContent() }
    }
}

/** [SegmentedGroup] 的作用域：每调用一次 [item] 就是组内一张卡。 */
class SegmentedGroupScope {
    val items = mutableListOf<@Composable () -> Unit>()

    /**
     * @param visible 传 false 时这张卡不参与布局（也不占缝隙），
     *   用于「开关打开才有这一项」的场景，避免留下一条空白卡。
     */
    fun item(visible: Boolean = true, content: @Composable () -> Unit) {
        if (visible) items.add(content)
    }
}

/**
 * 一组 COUI 卡片：卡片之间 12dp 间距，每张卡片 24dp 连续曲率圆角。
 */
@Composable
fun SegmentedGroup(
    modifier: Modifier = Modifier,
    content: SegmentedGroupScope.() -> Unit,
) {
    val items = SegmentedGroupScope().apply(content).items
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(SegmentedGap)) {
        items.forEachIndexed { index, item ->
            CompositionLocalProvider(LocalSegmentedShape provides segmentedShape(index, items.size)) {
                item()
            }
        }
    }
}

/**
 * 组内的一张卡：COUI 卡片底色 + 24dp 连续曲率圆角。
 */
@Composable
fun SegmentedCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = CouiTheme.colorScheme.card,
    contentColor: Color = CouiTheme.colorScheme.onSurface,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = LocalSegmentedShape.current
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = containerColor,
            contentColor = contentColor,
        ) {
            Column(content = content)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            contentColor = contentColor,
        ) {
            Column(content = content)
        }
    }
}

/**
 * 开关（COUI）：胶囊轨道 + 按压形变 + 触感，选中态走 COUI 强调色。
 * 保留 `(checked, onCheckedChange, modifier, enabled)` 的调用方式。
 */
@Composable
fun TrackrSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    // 兼容层 Switch 已内置 302 触感；整行可点的调用方传 onCheckedChange = null，由行自己触发
    com.trackr.core.designsystem.coui.Switch(
        modifier = modifier,
        checked = checked,
        onCheckedChange = if (enabled) onCheckedChange else null,
        enabled = enabled,
    )
}

/**
 * 顶栏圆形图标按钮（COUI Demo 同款）：API 34+ 且在顶栏内走 COUI `TopAppBarButton`
 * （浮动玻璃材质 + 轮廓高光 + 跟手反馈）；其余环境退回 48dp 圆形按压反馈按钮。
 */
@Composable
fun TopBarIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentColor: Color = CouiTheme.colorScheme.onSurface,
    inCouiTopBar: Boolean = true,
) {
    CouiTopBarIconButton(
        icon = icon,
        contentDescription = contentDescription,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        tint = contentColor,
        inCouiTopBar = inCouiTopBar,
    )
}

/**
 * 小胶囊按钮：区块标题右侧的「编辑」「默认顺序 ▾」这类轻量操作（COUI 次级胶囊按钮）。
 */
@Composable
fun TrackrPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = CouiTheme.colorScheme.container,
    contentColor: Color = CouiTheme.colorScheme.accent,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = TrackrShape.pill,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(
                start = if (leading == null) 12.dp else 10.dp,
                end = if (trailing == null) 12.dp else 8.dp,
                top = 6.dp,
                bottom = 6.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (leading == null) 2.dp else 4.dp),
        ) {
            leading?.invoke()
            CouiText(
                text = text,
                kind = CouiTextKind.ItemValue,
                color = contentColor,
                maxLines = 1,
            )
            trailing?.invoke()
        }
    }
}
