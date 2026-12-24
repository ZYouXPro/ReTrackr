package com.trackr.core.designsystem.coui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.itos.coui.menu.CouiMenuAnchor
import com.itos.coui.menu.CouiMenuDefaults
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.Menu
import com.itos.coui.theme.CouiTheme

/**
 * COUI 菜单统一入口（对齐 Demo 默认风格）：
 * - 真机 / 模拟器：COUI `Menu`（Fast Kawase 模糊材质 + 轮廓光 + 跟手高光，样式取 `CouiMenuDefaults.style`）；
 * - 主机测试（Robolectric）：本地图形后端跑不了菜单投影着色器，退回同色系兼容菜单并保留每项 testTag。
 */
@Composable
fun <T> CouiMenuHost(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<CouiMenuItem<T>>,
    onItemClick: (CouiMenuItem<T>) -> Unit,
    modifier: Modifier = Modifier,
    anchor: CouiMenuAnchor? = null,
    headerText: String? = null,
    itemModifier: (CouiMenuItem<T>) -> Modifier = { Modifier },
) {
    if (CouiRuntime.isRobolectric) {
        DropdownMenu(expanded = expanded, onDismissRequest = onDismissRequest, modifier = modifier) {
            items.forEach { item ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = item.text,
                            color = if (item.selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    },
                    onClick = { onItemClick(item) },
                    enabled = item.enabled,
                    modifier = itemModifier(item),
                )
            }
        }
    } else {
        Menu(
            modifier = modifier,
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            items = items,
            onItemClick = onItemClick,
            style = CouiMenuDefaults.style(CouiTheme.isDark),
            anchor = anchor,
            headerText = headerText,
        )
    }
}
