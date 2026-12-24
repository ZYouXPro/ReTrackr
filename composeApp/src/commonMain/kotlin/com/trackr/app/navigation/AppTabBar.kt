package com.trackr.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.trackr.core.navigation.ScreenKey

/**
 * 底栏左右两侧的圆形浮动操作按钮（Demo 底栏 `leftAction` / `rightAction` 同款位置）。
 *
 * 当前页签没有该按钮时不要传 null，而是保留同一个配置对象并只把 [visible] 设为 false——
 * COUI `NavigationBar` 才会播放它融入底栏 / 从底栏融出的融合动画。
 */
internal data class AppTabBarAction(
    val icon: ImageVector,
    val contentDescription: String,
    val onClick: () -> Unit,
    val visible: Boolean = true,
)

/** 平台注入的底栏。选择状态由 Navigator 持有，原生控件只上报点击。 */
internal interface AppTabBar {
    val collapsesOnScroll: Boolean
    val initialContentHeight: Dp

    @Composable
    fun Content(
        tabs: List<ScreenKey>,
        selected: ScreenKey,
        onSelect: (ScreenKey) -> Unit,
        modifier: Modifier,
        leftAction: AppTabBarAction? = null,
        rightAction: AppTabBarAction? = null,
    )
}
