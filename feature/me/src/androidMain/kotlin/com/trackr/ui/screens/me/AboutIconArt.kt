package com.trackr.ui.screens.me

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorNode
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath

/**
 * 启动图标的一帧：三个被驱动的 group 的**绝对**变换（1024 画布坐标）。
 *
 * 为什么是绝对而不是增量：正放/倒放用的都是同一张矢量图（底态是全空），
 * 每帧把 busShift / coverShift / dotMove 的 translate 整个替换掉，
 * 所以 t=1 画出来一定等于图标终帧，t=0 一定等于空底板，和底态无关。
 */
internal class SplashFrame(
    private val busX: Float,
    private val dotX: Float,
    private val dotY: Float,
    private val dotScale: Float,
    private val coverX: Float,
) {
    fun overrideOf(name: String): GroupOverride? = when (name) {
        "busShift" -> GroupOverride(busX, 0f, null)
        "coverShift" -> GroupOverride(coverX, 0f, null)
        "dotMove" -> GroupOverride(dotX, dotY, dotScale)
        else -> null
    }

    companion object {
        /** t=0 是空底板，t=1 是图标终帧 */
        fun at(t: Float) = SplashFrame(
            busX = SplashKeyframes.at(SplashKeyframes.busX, t),
            dotX = SplashKeyframes.at(SplashKeyframes.dotX, t),
            dotY = SplashKeyframes.at(SplashKeyframes.dotY, t),
            dotScale = SplashKeyframes.at(SplashKeyframes.dotScale, t),
            coverX = SplashKeyframes.at(SplashKeyframes.coverX, t),
        )
    }
}

/** 底板占画布的比例，等于 `ic_splash_route` 外层 group 的 scale。 */
private const val PLATE_FRACTION = 0.54f

internal class GroupOverride(val dx: Float, val dy: Float, val scale: Float?)

/** 路径对象按节点缓存：`VectorPath` 的 pathData 每帧转一次 Path 太浪费。 */
internal class SplashPathCache {
    private val paths = HashMap<Any, Path>()

    fun pathOf(key: Any, data: List<PathNode>): Path = paths.getOrPut(key) { data.toPath() }
}

/**
 * 把 `ic_splash_route` 按进度画出来。
 *
 * 结构照抄 Compose 自己的 `VectorGroup` 渲染顺序（translate → rotate → scale → clip-path），
 * 只多一步：命中三个具名 group 时用本帧的绝对变换盖掉原来的。
 * 矢量图里没有描边，全是填充，所以 `drawNode` 的两条分支实际只会走填充那条。
 */
internal fun DrawScope.drawSplashIcon(image: ImageVector, t: Float, cache: SplashPathCache) {
    val frame = SplashFrame.at(t)
    // 两层变换，从里往外读：
    //   1) 在 **viewport 坐标**里把底板放大到铺满（底板只占 54%，这是启动遮罩的尺寸约定），
    //      枢轴必须是 viewport 中心，不能写 `center` —— 那一层还没映射到画布，
    //      写成画布中心只有画布正好 1024 时才碰巧对，换个尺寸图案就整体窜到右下角（踩过）。
    //   2) 把 viewport 等比映射到画布并居中。
    val k = minOf(size.width / image.viewportWidth, size.height / image.viewportHeight)
    val zoom = 1f / PLATE_FRACTION
    val viewportCenter = Offset(image.viewportWidth / 2f, image.viewportHeight / 2f)
    withTransform({
        translate(
            (size.width - image.viewportWidth * k) / 2f,
            (size.height - image.viewportHeight * k) / 2f,
        )
        scale(scaleX = k, scaleY = k, pivot = Offset.Zero)
        scale(scaleX = zoom, scaleY = zoom, pivot = viewportCenter)
    }) {
        drawGroup(image.root, frame, cache)
    }
}

private fun DrawScope.drawGroup(group: VectorGroup, frame: SplashFrame, cache: SplashPathCache) {
    val override = frame.overrideOf(group.name)
    val pivot = Offset(group.pivotX, group.pivotY)
    withTransform({
        translate(override?.dx ?: group.translationX, override?.dy ?: group.translationY)
        rotate(group.rotation, pivot)
        scale(override?.scale ?: group.scaleX, override?.scale ?: group.scaleY, pivot)
    }) {
        if (group.clipPathData.isEmpty()) {
            group.forEach { drawNode(it, frame, cache) }
        } else {
            clipPath(cache.pathOf(group, group.clipPathData)) {
                group.forEach { drawNode(it, frame, cache) }
            }
        }
    }
}

private fun DrawScope.drawNode(node: VectorNode, frame: SplashFrame, cache: SplashPathCache) {
    when (node) {
        is VectorGroup -> drawGroup(node, frame, cache)
        is VectorPath -> {
            val path = cache.pathOf(node, node.pathData)
            node.fill?.let { drawPath(path, it, alpha = node.fillAlpha) }
            node.stroke?.let {
                drawPath(
                    path = path,
                    brush = it,
                    alpha = node.strokeAlpha,
                    style = Stroke(
                        width = node.strokeLineWidth,
                        cap = node.strokeLineCap,
                        join = node.strokeLineJoin,
                    ),
                )
            }
        }
    }
}
