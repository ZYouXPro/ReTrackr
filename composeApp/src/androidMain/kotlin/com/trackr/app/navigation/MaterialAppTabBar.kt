package com.trackr.app.navigation

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import com.itos.coui.effect.CouiFloatingRenderer
import com.itos.coui.floatingactionbutton.CouiFabColor
import com.itos.coui.floatingactionbutton.CouiFabDefaults
import com.itos.coui.navigation.CouiNavigationBarAction
import com.itos.coui.navigation.CouiNavigationBarDefaults
import com.itos.coui.navigation.CouiNavigationItem
import com.itos.coui.navigation.NavigationBar
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.theme.CouiTheme
import com.trackr.app.bottomTabIcon
import com.trackr.app.bottomTabLabel
import com.trackr.core.designsystem.theme.LocalUseMaterialColors
import com.trackr.core.navigation.ScreenKey

/**
 * 底栏（COUI-Kit）：`NavigationBar` —— COUI 的胶囊浮动底栏（滑动跟手、选中项高亮胶囊、玻璃材质），
 * 贴在页面底部自动处理系统导航栏安全区。API 34 以下退回同色系胶囊底栏（保留同样的 Tab 语义）。
 *
 * 页签文字始终渲染（只显示选中项的图标 + 全部标题），无障碍和自动化测试都靠它定位。
 */
internal class MaterialAppTabBar : AppTabBar {
    override val collapsesOnScroll = true
    override val initialContentHeight = 80.dp

    @Composable
    override fun Content(
        tabs: List<ScreenKey>,
        selected: ScreenKey,
        onSelect: (ScreenKey) -> Unit,
        modifier: Modifier,
        leftAction: AppTabBarAction?,
        rightAction: AppTabBarAction?,
    ) {
        val selectedIndex = tabs.indexOf(selected).coerceAtLeast(0)
        val renderer = remember {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                runCatching { CouiFloatingRenderer() }.getOrNull()
            } else {
                null
            }
        }
        Box(modifier = modifier.fillMaxWidth()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && renderer != null) {
                CouiTabBar(
                    items = tabs.map { CouiNavigationItem(bottomTabLabel(it), bottomTabIcon(it)) },
                    selectedIndex = selectedIndex,
                    renderer = renderer,
                    leftAction = leftAction,
                    rightAction = rightAction,
                    onSelect = { index -> onSelect(tabs[index]) },
                )
            } else {
                CouiTabBarFallback(
                    tabs = tabs,
                    selected = selected,
                    onSelect = onSelect,
                    leftAction = leftAction,
                    rightAction = rightAction,
                )
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
@Composable
private fun CouiTabBar(
    items: List<CouiNavigationItem>,
    selectedIndex: Int,
    renderer: CouiFloatingRenderer,
    leftAction: AppTabBarAction?,
    rightAction: AppTabBarAction?,
    onSelect: (Int) -> Unit,
) {
    val dark = CouiTheme.isDark
    // 左侧动作（如首页搜索融球）：省略 style，默认使用 COUI 原厂透明玻璃无色融球样式
    // （与中间胶囊同材质、无彩色填底，日间黑 / 夜间白图标）。
    val left = leftAction?.let {
        CouiNavigationBarAction(
            icon = it.icon,
            contentDescription = it.contentDescription,
            onClick = it.onClick,
            visible = it.visible,
        )
    }
    // 与 COUI-Kit Demo 底栏右侧动作一致：彩色圆形浮动按钮。
    // 原生配色用 Notes 预设色；开启「使用 Material 主题配色」（自定义取色）后跟随主题取色。
    val materialColors = LocalUseMaterialColors.current
    val right = rightAction?.let {
        CouiNavigationBarAction(
            icon = it.icon,
            contentDescription = it.contentDescription,
            onClick = it.onClick,
            // 始终保留该配置对象，仅切换 visible：COUI 才会播放融入 / 融出底栏的融合动画
            visible = it.visible,
            style = CouiNavigationBarDefaults.coloredActionStyle(
                containerColor = if (materialColors) {
                    Color.Unspecified
                } else {
                    CouiFabDefaults.containerColor(CouiFabColor.Notes, dark)
                },
                dark = dark,
            ),
        )
    }
    NavigationBar(
        items = items,
        selectedIndex = selectedIndex,
        renderer = renderer,
        leftAction = left,
        rightAction = right,
        dark = dark,
        onSelection = onSelect,
    )
}

/** API 34 以下 / 没有背景源时的 COUI 风格底栏：胶囊底 + 选中强调色，保持 Role.Tab 语义。 */
@Composable
private fun CouiTabBarFallback(
    tabs: List<ScreenKey>,
    selected: ScreenKey,
    onSelect: (ScreenKey) -> Unit,
    leftAction: AppTabBarAction?,
    rightAction: AppTabBarAction?,
) {
    val dark = CouiTheme.isDark
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(CouiTheme.colorScheme.container)
            .navigationBarsPadding()
            .height(64.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leftAction != null) {
                AnimatedVisibility(
                    visible = leftAction.visible,
                    enter = fadeIn() + scaleIn(initialScale = 0.4f),
                    exit = fadeOut() + scaleOut(targetScale = 0.4f),
                ) {
                    Box(
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .size(48.dp)
                            .clip(CouiCapsuleShape)
                            .background(CouiTheme.colorScheme.surface)
                            .clickable(role = Role.Button, onClick = leftAction.onClick)
                            .semantics { contentDescription = leftAction.contentDescription },
                        contentAlignment = Alignment.Center,
                    ) {
                        TabIcon(
                            icon = leftAction.icon,
                            tint = if (dark) Color.White else Color.Black,
                        )
                    }
                }
            }
            tabs.forEach { key ->
                val isSelected = key == selected
                val source = remember { MutableInteractionSource() }
                val tint = if (isSelected) CouiTheme.colorScheme.accent else MaterialTheme.colorScheme.onSurfaceVariant
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                        .clip(CouiCapsuleShape)
                        .selectable(
                            selected = isSelected,
                            interactionSource = source,
                            indication = null,
                            role = Role.Tab,
                            onClick = { onSelect(key) },
                        )
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TabIcon(icon = bottomTabIcon(key), tint = tint)
                    Text(
                        text = bottomTabLabel(key),
                        style = MaterialTheme.typography.labelMedium,
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (rightAction != null) {
                val dark = CouiTheme.isDark
                val materialColors = LocalUseMaterialColors.current
                val fabContainer = if (materialColors) {
                    CouiTheme.colorScheme.controlAccent
                } else {
                    CouiFabDefaults.containerColor(CouiFabColor.Notes, dark)
                }
                // 低版本没有 COUI 的融合动画：用缩放 + 淡入淡出模拟按钮从底栏融出 / 融入
                AnimatedVisibility(
                    visible = rightAction.visible,
                    enter = fadeIn() + scaleIn(initialScale = 0.4f),
                    exit = fadeOut() + scaleOut(targetScale = 0.4f),
                ) {
                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(48.dp)
                            .clip(CouiCapsuleShape)
                            .background(fabContainer)
                            .clickable(role = Role.Button, onClick = rightAction.onClick)
                            .semantics { contentDescription = rightAction.contentDescription },
                        contentAlignment = Alignment.Center,
                    ) {
                        TabIcon(icon = rightAction.icon, tint = CouiFabDefaults.contentColor)
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIcon(icon: ImageVector, tint: androidx.compose.ui.graphics.Color) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(24.dp),
    )
}
