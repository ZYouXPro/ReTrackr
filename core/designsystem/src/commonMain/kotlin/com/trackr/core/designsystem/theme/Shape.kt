package com.trackr.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape

/**
 * COUI（ColorOS 17）圆角阶梯：组件形状改用连续曲率 squircle（[CouiShape]），胶囊用 [CouiCapsuleShape]。
 * 仍通过 `MaterialTheme.shapes` 暴露，自绘组件与仍读 shapes 的代码无缝跟随 COUI 的几何语言。
 */
internal val StandardShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/**
 * 组件级形状：线路号徽标、卡片、Hero 卡、底部弹层。全部使用 COUI 的连续曲率轮廓。
 */
object TrackrShape {
    /** 胶囊：按钮、chip、排序开关、到站状态（COUI 胶囊轮廓）。 */
    val pill: Shape = CouiCapsuleShape

    /** 线路号徽标：小圆角 squircle。 */
    val badge: Shape = CouiShape(10.dp)

    /** 区块卡片（收藏、附近站）：COUI 24dp squircle。 */
    val card: Shape = CouiShape(24.dp, 3f)

    /** Hero 卡（追踪中、最先到）：28dp squircle。 */
    val hero: Shape = CouiShape(28.dp, 3f)

    /** 卡片按压反馈改由 COUI 跟手光提供，形状保持静止值。 */
    val cardPressed: Shape = card

    /** Hero 卡按压反馈同上。 */
    val heroPressed: Shape = hero

    /** 底部弹层：COUI 面板大圆角。 */
    val sheet: Shape = CouiShape(32.dp, 3f)

    /**
     * ColorOS 17 默认桌面图标 G2 圆角参数（提取自系统桌面 17.6.4 UXIconConfigUtils / UxIconLoaderUtil）：
     * 150 基准坐标系下默认圆角 mDefaultCornerG2 = 53.5714f（56dp 图标对应 20dp），平滑权重 mCornerSmoothWeightG2 = 3.0f。
     */
    const val COLOROS17_ICON_G2_CORNER_RATIO: Float = 53.5714f / 150f
    const val COLOROS17_ICON_G2_CORNER_WEIGHT: Float = 3.0f

    /** 按展示尺寸生成与 ColorOS 17 默认桌面图标一致的 G2 连续曲率轮廓。 */
    fun appIconFor(size: Dp): Shape = CouiShape(
        radius = size * COLOROS17_ICON_G2_CORNER_RATIO,
        cornerWeight = COLOROS17_ICON_G2_CORNER_WEIGHT,
    )

    /**
     * 应用图标方块（保留旧常量兼容引用与单元测试；关于页优先使用 [appIconFor] 对齐 ColorOS 17 G2 参数）。
     */
    val appIcon: Shape = SquircleShape.Icon
}

/** COUI 菜单圆角（28dp squircle）。 */
object MenuShape {
    /** 菜单容器 */
    val container: Shape = CouiShape(28.dp)

    /** 选中项 */
    val item: Shape = CouiShape(24.dp)

    /** 未选中项 */
    val itemInactive: Shape = CouiShape(24.dp)
}
