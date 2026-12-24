package com.trackr.core.designsystem.component

import androidx.compose.runtime.Composable

/**
 * 旧版 M3 菜单的圆角压缩包装。菜单改用 COUI-Kit 的 [com.itos.coui.menu.Menu] 后由组件自己管理
 * squircle 形状与窗口材质，这里保留为空实现兼容旧调用点。
 */
@Composable
fun TrackrMenuTheme(content: @Composable () -> Unit) {
    content()
}
