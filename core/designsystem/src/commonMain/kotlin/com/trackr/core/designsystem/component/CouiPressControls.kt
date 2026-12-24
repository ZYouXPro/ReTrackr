package com.trackr.core.designsystem.component

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.motion.couiPressMotion
import com.itos.coui.motion.couiTouchMotion
import com.itos.coui.motion.rememberCouiPressMotion
import com.itos.coui.motion.rememberCouiTouchMotion
import com.trackr.core.designsystem.coui.CouiRuntime
import com.trackr.core.designsystem.coui.tapThroughWhileScrolling

/**
 * 轻量按压缩放（只做缩放，不参与拖拽拉伸），给纯文字按钮等轻量控件用。
 */
@Composable
fun Modifier.couiPressScale(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.84f,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "couiPressScale",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * COUI-Kit 标准按压手势的小图标按钮：与 COUI `Button` / `TopAppBarButton` 同一套
 * `CouiTouchMotion` + `CouiPressMotion`——按下有回弹缩放，按住拖动会跟手拉出橡皮筋式拉伸，
 * 松手弹回原位；不画高光、材质或外圈蒙层，适合卡片行尾的收藏 / 编辑 / 删除等纯图标控件。
 * 图标 `contentDescription` 由 [content] 内的 Icon 自己声明。
 */
@Composable
fun CouiPressIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 40.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val robolectric = CouiRuntime.isRobolectric
    val motion = if (robolectric) null else rememberCouiTouchMotion(enabled)
    val press = if (robolectric) null else rememberCouiPressMotion()
    val motionModifier = if (robolectric || motion == null || press == null) {
        Modifier.couiPressScale(source, enabled, pressedScale = 0.84f)
    } else {
        Modifier
            .graphicsLayer {
                scaleX = motion.scaleX.value + press.scale.value - 1f
                scaleY = motion.scaleY.value + press.scale.value - 1f
                translationX = motion.translationX.value
                translationY = motion.translationY.value
            }
            .couiTouchMotion(motion, enabled, null)
            .couiPressMotion(press, enabled, false)
    }
    Box(
        modifier = modifier
            .size(size)
            .then(motionModifier)
            .clip(CircleShape)
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .tapThroughWhileScrolling(onClick = onClick, enabled = enabled),
        contentAlignment = Alignment.Center,
        content = content,
    )
}
