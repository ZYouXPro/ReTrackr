package com.trackr.ui.components.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.trackr.core.designsystem.coui.DropdownMenuGroup
import com.trackr.core.designsystem.coui.DropdownMenuItem
import com.trackr.core.designsystem.coui.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import com.itos.coui.theme.CouiTheme
import com.trackr.core.designsystem.coui.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.trackr.core.designsystem.component.TrackrMenuTheme
import com.trackr.ui.icons.TrackrIcons

/**
 * 单选下拉菜单，「我的」里那些下拉行和线路列表的「排序方式」共用这一份。
 *
 * 样式完全照「我的」原来的下拉：
 * - [DropdownMenuPopup] 本身不画底，容器交给 [DropdownMenuGroup]（16dp 圆角 + 内边距）；
 * - 选项圆角走 `MenuDefaults.itemShape(index, count)`：首尾 12、中间 4；
 * - 选中项强调色 12% 底 + 强调色文字 + 左侧勾（与首页线路名 LineBadge 同款 COUI 选中态），
 *   未选中项留同宽的勾位，文字左沿对齐。
 *
 * 圆角压回 M3 默认靠 [TrackrMenuTheme]——我们的形状阶梯整体放大过一档，直接套会圆一大圈。
 *
 * 选项用普通 [DropdownMenuItem] 而不是 `SelectableDropdownMenuItem`：后者的
 * `modifier` 在 Robolectric 里挂 testTag 后点不动（排序菜单的点击用例依赖它）。
 * 容器、形状、内边距、取色都按 Selectable 的口径手写，所以两边看起来一致。
 *
 * @param itemModifier 每个选项的附加修饰（测试标签之类），按选项值给
 */
@Composable
fun <T> TrackrSelectMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    itemModifier: (T) -> Modifier = { Modifier },
) {
    TrackrMenuTheme {
        DropdownMenuPopup(expanded = expanded, onDismissRequest = onDismissRequest) {
            DropdownMenuGroup(
                shapes = MenuDefaults.groupShape(index = 0, count = 1),
                modifier = modifier.verticalScroll(rememberScrollState()),
            ) {
                options.forEachIndexed { index, option ->
                    val isSelected = option == selected
                    val itemShape = MenuDefaults.itemShape(index = index, count = options.size)
                    DropdownMenuItem(
                        onClick = {
                            onDismissRequest()
                            if (!isSelected) onSelect(option)
                        },
                        text = { Text(text = label(option)) },
                        // 勾位始终占住（未选中放等宽空白），文字左沿才会对齐
                        leadingIcon = {
                            if (isSelected) {
                                Icon(
                                    imageVector = TrackrIcons.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                                )
                            } else {
                                Spacer(Modifier.size(MenuDefaults.LeadingIconSize))
                            }
                        },
                        colors = MenuDefaults.itemColors(
                            textColor = if (isSelected) {
                                CouiTheme.colorScheme.accentOnSurface
                            } else {
                                CouiTheme.colorScheme.onSurface
                            },
                            leadingIconColor = CouiTheme.colorScheme.accentOnSurface,
                        ),
                        contentPadding = MenuDefaults.DropdownMenuSelectableItemContentPadding,
                        modifier = itemModifier(option).background(
                            color = if (isSelected) {
                                CouiTheme.colorScheme.accentOnSurface.copy(alpha = 0.12f)
                            } else {
                                Color.Transparent
                            },
                            shape = itemShape.selectedShape,
                        ),
                    )
                }
            }
        }
    }
}
