package com.trackr.core.designsystem.component

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.chip.ChipTabRow
import com.itos.coui.chip.CouiChipTabItem
import com.itos.coui.theme.CouiTheme
import com.trackr.core.designsystem.coui.CouiRuntime
import com.trackr.core.designsystem.coui.FilterChip

/** COUI `ChipTabRow` 的 key 不可为 null，这里用一个哨兵值表示「全部 / 不选」这类 null 键。 */
private const val NullChipKey = "__trackr_chip_null__"

/** 分类胶囊项：key 为选中值，tag 用于测试与自动化定位（低版本回退时保留）。 */
data class TrackrChipTabItem(
    val key: Any?,
    val label: String,
    val tag: String? = null,
    val leadingIcon: (@Composable () -> Unit)? = null,
)

/**
 * COUI-Kit Demo 默认风格的分类 ChipTab 行（Demo `ChipTabSample` 同款 `ChipTabRow`）：
 * - API 34+ 且非主机测试：COUI `ChipTabRow`（浮动玻璃材质、轮廓光、按压形变、边缘渐隐与横向惯性物理动画）；
 *   `provideBackdrop = true` 时自己录制不透明页面底色作为采样源（必须与胶囊是兄弟节点，避免自采样），
 *   在 COUI BottomSheet 内则传 `provideBackdrop = false`，由面板自动提供底图；
 * - 低版本 / 主机测试：退回 COUI 胶囊筛选块（同色系，并保留每项 testTag）。
 */
@Composable
fun TrackrChipTabRow(
    items: List<TrackrChipTabItem>,
    selectedKey: Any?,
    onSelect: (Any?) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    provideBackdrop: Boolean = true,
    backdropColor: Color = CouiTheme.colorScheme.background,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp),
) {
    val dark = CouiTheme.isDark
    if (Build.VERSION.SDK_INT >= 34 && !CouiRuntime.isRobolectric) {
        val chipItems = remember(items) {
            items.map { item ->
                CouiChipTabItem(key = item.key ?: NullChipKey, label = item.label, icon = item.leadingIcon)
            }
        }
        // ChipTabRow 要求选中项必须属于列表：选中值失效时退回「全部/不选」项或第一项，避免抛异常
        val safeSelectedKey = if (items.any { it.key == selectedKey }) {
            selectedKey
        } else {
            items.firstOrNull { it.key == null }?.key ?: items.firstOrNull()?.key
        }
        val normalizedSelected = safeSelectedKey ?: NullChipKey
        val onSelected: (Any) -> Unit = remember(onSelect) {
            { key -> onSelect(if (key == NullChipKey) null else key) }
        }
        if (provideBackdrop) {
            val backdrop = rememberCouiBackdrop()
            Box(modifier.fillMaxWidth()) {
                // 背景采样源：不透明页面底色，必须与胶囊是兄弟节点
                Box(
                    Modifier
                        .matchParentSize()
                        .couiBackdrop(backdrop)
                        .background(backdropColor)
                )
                ChipTabRow(
                    modifier = Modifier.fillMaxWidth(),
                    items = chipItems,
                    selectedKey = normalizedSelected,
                    onSelectedKeyChange = onSelected,
                    backdrop = backdrop,
                    dark = dark,
                    enabled = enabled,
                    itemSpacing = 8.dp,
                )
            }
        } else {
            // 在 COUI BottomSheet 等已提供背景源的容器内：省略 backdrop，自动读取容器底图
            ChipTabRow(
                modifier = modifier.fillMaxWidth(),
                items = chipItems,
                selectedKey = normalizedSelected,
                onSelectedKeyChange = onSelected,
                dark = dark,
                enabled = enabled,
                itemSpacing = 8.dp,
            )
        }
    } else {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(contentPadding),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                FilterChip(
                    selected = item.key == selectedKey,
                    onClick = { if (item.key != selectedKey) onSelect(item.key) },
                    label = { Text(item.label) },
                    leadingIcon = item.leadingIcon,
                    enabled = enabled,
                    modifier = if (item.tag != null) Modifier.testTag(item.tag) else Modifier,
                )
            }
        }
    }
}
