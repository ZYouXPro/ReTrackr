package com.trackr.ui.screens.linedetail.components

import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.basicMarquee
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 单行文字装不下时原地慢慢滚。
 *
 * 线路页里有几处「可能很长的单行文字」：候车站胶囊、顶上的「始发 → 终点」方向行、走向条上的地铁换乘牌。
 * 打省略号或直接裁切会把后面的字吃掉，所以统一改成滚动：先停一下让人看清开头，滚到底停一下再从头来。
 * 文字装得下时 `basicMarquee` 自己不滚，外观和普通单行文字一样。
 * 窗口失焦（弹出 Sheet / Dialog）时停止滚动，避免后台重绘宿主窗口触发跨窗口模糊重算。
 */
@Composable
fun Modifier.overflowMarquee(
    velocity: Dp = 36.dp,
    spacing: Dp = 24.dp,
): Modifier {
    val focused = LocalWindowInfo.current.isWindowFocused
    return basicMarquee(
        iterations = if (focused) Int.MAX_VALUE else 0,
        initialDelayMillis = 900,
        repeatDelayMillis = 1400,
        velocity = velocity,
        // 滚回开头时隔一小段，别让尾巴和开头挤在一起像两段文字
        spacing = MarqueeSpacing(spacing)
    )
}
