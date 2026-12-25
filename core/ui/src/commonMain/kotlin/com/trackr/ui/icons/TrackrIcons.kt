package com.trackr.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * commonMain 通用图标（遵循 COUI-Kit 图标建议，统一采用 Lucide Icons v1.96.0 24×24 2dp 圆头描边体系）。
 */
object TrackrIcons {
    /** 返回箭头（Lucide arrow-left） */
    val Back: ImageVector by lazy {
        lucideIcon(
            name = "Back",
            paths = listOf(
                "m12 19-7-7 7-7",
                "M19 12H5",
            ),
        )
    }
    /** 关闭（Lucide x） */
    val Close: ImageVector by lazy {
        lucideIcon(
            name = "Close",
            paths = listOf(
                "M18 6 6 18",
                "m6 6 12 12",
            ),
        )
    }
    /** 勾选（Lucide check） */
    val Check: ImageVector by lazy { lucideIcon("Check", listOf("M20 6 9 17l-5-5")) }
    /** 未收藏星标（Lucide star） */
    val Star: ImageVector by lazy { lucideIcon("Star", listOf("M11.525 2.295a.53.53 0 0 1 .95 0l2.31 4.679a2.12 2.12 0 0 0 1.595 1.16l5.166.756a.53.53 0 0 1 .294.904l-3.736 3.638a2.12 2.12 0 0 0-.611 1.878l.882 5.14a.53.53 0 0 1-.771.56l-4.618-2.428a2.12 2.12 0 0 0-1.973 0L6.396 21.01a.53.53 0 0 1-.77-.56l.881-5.139a2.12 2.12 0 0 0-.611-1.879L2.16 9.795a.53.53 0 0 1 .294-.906l5.165-.755a2.12 2.12 0 0 0 1.597-1.16z")) }
    /** 已收藏实心星标（Lucide star） */
    val StarFilled: ImageVector by lazy { lucideIcon("StarFilled", listOf("M11.525 2.295a.53.53 0 0 1 .95 0l2.31 4.679a2.12 2.12 0 0 0 1.595 1.16l5.166.756a.53.53 0 0 1 .294.904l-3.736 3.638a2.12 2.12 0 0 0-.611 1.878l.882 5.14a.53.53 0 0 1-.771.56l-4.618-2.428a2.12 2.12 0 0 0-1.973 0L6.396 21.01a.53.53 0 0 1-.77-.56l.881-5.139a2.12 2.12 0 0 0-.611-1.879L2.16 9.795a.53.53 0 0 1 .294-.906l5.165-.755a2.12 2.12 0 0 0 1.597-1.16z"), filled = true) }
    /** 开始追踪（Lucide play） */
    val Play: ImageVector by lazy { lucideIcon("Play", listOf("M5 5a2 2 0 0 1 3.008-1.728l11.997 6.998a2 2 0 0 1 .003 3.458l-12 7A2 2 0 0 1 5 19z"), filled = true) }
    /** 乘车码（Lucide qr-code） */
    val Qr: ImageVector by lazy {
        lucideIcon(
            name = "Qr",
            paths = listOf(
                "M 4 3 h 3 a 1 1 0 0 1 1 1 v 3 a 1 1 0 0 1 -1 1 h -3 a 1 1 0 0 1 -1 -1 v -3 a 1 1 0 0 1 1 -1 z",
                "M 17 3 h 3 a 1 1 0 0 1 1 1 v 3 a 1 1 0 0 1 -1 1 h -3 a 1 1 0 0 1 -1 -1 v -3 a 1 1 0 0 1 1 -1 z",
                "M 4 16 h 3 a 1 1 0 0 1 1 1 v 3 a 1 1 0 0 1 -1 1 h -3 a 1 1 0 0 1 -1 -1 v -3 a 1 1 0 0 1 1 -1 z",
                "M21 16h-3a2 2 0 0 0-2 2v3",
                "M21 21v.01",
                "M12 7v3a2 2 0 0 1-2 2H7",
                "M3 12h.01",
                "M12 3h.01",
                "M12 16v.01",
                "M16 12h1",
                "M21 12v.01",
                "M12 21v-1",
            ),
        )
    }
    /** 加号（Lucide plus） */
    val Plus: ImageVector by lazy {
        lucideIcon(
            name = "Plus",
            paths = listOf(
                "M5 12h14",
                "M12 5v14",
            ),
        )
    }
    /** 地图导航（Lucide navigation） */
    val Navigation: ImageVector by lazy { lucideIcon("Navigation", listOf("M10.03 15.76a3 3 0 0 0-1.8-1.8l-5.71-2.08a1 1 0 0 1 .1-1.8l17-7a1 1 0 0 1 1.3 1.3l-7 17a1 1 0 0 1-1.86-.04z")) }
    /** 向右箭头（Lucide chevron-right） */
    val ChevronRight: ImageVector by lazy { lucideIcon("ChevronRight", listOf("m9 18 6-6-6-6")) }
    /** 换向（Lucide arrow-left-right） */
    val Swap: ImageVector by lazy {
        lucideIcon(
            name = "Swap",
            paths = listOf(
                "M8 3 4 7l4 4",
                "M4 7h16",
                "m16 21 4-4-4-4",
                "M20 17H4",
            ),
        )
    }

    private fun lucideIcon(
        name: String,
        paths: List<String>,
        filled: Boolean = false,
    ): ImageVector {
        val builder = ImageVector.Builder(
            name = "TrackrIcons.$name",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        )
        val brush = SolidColor(Color.Black)
        paths.forEach { d ->
            builder.addPath(
                pathData = addPathNodes(d),
                fill = if (filled) brush else null,
                stroke = brush,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return builder.build()
    }
}
