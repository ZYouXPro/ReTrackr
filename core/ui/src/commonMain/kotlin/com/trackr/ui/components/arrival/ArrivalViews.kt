package com.trackr.ui.components.arrival

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import com.trackr.core.designsystem.coui.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.itos.coui.theme.CouiTheme
import com.trackr.core.designsystem.theme.TrackrTheme
import com.trackr.core.designsystem.theme.numeral
import com.trackr.core.domain.arrival.ArrivalDisplay
import com.trackr.core.domain.arrival.ArrivalTone

/**
 * 一条到站文字的扁平 UI 模型（重构计划 §4.1：只有 String / 枚举，编译器自动判稳定）。
 *
 * @param big 右侧大字（「4 分钟」「到站了」「下一班 07:20」）
 * @param small 大字下面的小字（「2 站」「从 白石洲 发车」）；空串不显示
 */
@Immutable
data class ArrivalUi(
    val big: String,
    val small: String,
    val tone: ArrivalTone
) {
    companion object {
        /** 由 [ArrivalDisplay] 转来 */
        fun of(display: ArrivalDisplay): ArrivalUi =
            ArrivalUi(big = display.headline, small = display.detail, tone = display.tone)
    }
}

/** 到站文字颜色：绿 = 快到 / 已到；正文色 = 在路上；灰 = 车都过了 / 没发车 / 加载；橙 = 末班已过 / 停运 */
@Composable
fun arrivalToneColor(tone: ArrivalTone): Color = when (tone) {
    ArrivalTone.Go -> TrackrTheme.colors.go
    ArrivalTone.Normal -> MaterialTheme.colorScheme.onSurface
    ArrivalTone.Mute -> MaterialTheme.colorScheme.onSurfaceVariant
    ArrivalTone.Warn -> TrackrTheme.colors.warn
}

/**
 * 行尾的到站文字：上面大字（按 [ArrivalTone] 上色），下面小字，右对齐。
 * 大字用 `numeral`（26sp Bold + 等宽数字 + 负字距）——Expressive 排版里数字是主角。
 */
@Composable
fun ArrivalTrailing(arrival: ArrivalUi, modifier: Modifier = Modifier) {
    Column(modifier = modifier.widthIn(max = 168.dp), horizontalAlignment = Alignment.End) {
        Text(
            text = arrival.big,
            style = MaterialTheme.typography.numeral,
            color = arrivalToneColor(arrival.tone),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End
        )
        if (arrival.small.isNotBlank()) {
            Text(
                text = arrival.small,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End
            )
        }
    }
}

/**
 * 线路号 / 站点名徽标（全 App 统一）：与 COUI 弹出式菜单「选中的选项」同款——
 * `CouiShape(28.dp)` 连续圆角、强调色 12% 透明度底 + 强调色文字（无描边、不依赖 Material 取色开关），
 * 在白色卡片上也能一眼认出名字。
 * 名字为空时不画空壳，免得只剩一个空白圆角块（issue #20）。
 */
@Composable
fun LineBadge(
    name: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    if (name.isBlank()) return
    val selectedColor = CouiTheme.colorScheme.accentOnSurface
    val containerColor = selectedColor.copy(alpha = 0.12f)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = containerColor,
            contentColor = selectedColor,
            modifier = modifier,
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.labelLarge,
                color = selectedColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .widthIn(min = 44.dp)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                textAlign = TextAlign.Center,
            )
        }
    } else {
        // 无点击态时直接用单层硬件胶囊 Text，省去 Surface + CompositionLocalProvider 嵌套及 Outline.Generic 折线裁剪
        Text(
            text = name,
            style = MaterialTheme.typography.labelLarge,
            color = selectedColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier
                .background(containerColor, CircleShape)
                .widthIn(min = 44.dp)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            textAlign = TextAlign.Center,
        )
    }
}
