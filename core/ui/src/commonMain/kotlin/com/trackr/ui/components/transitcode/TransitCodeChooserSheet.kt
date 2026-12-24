package com.trackr.ui.components.transitcode

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.menu.CouiMenuDefaults
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.Menu as CouiMenu
import com.itos.coui.sheet.CouiSheetButton
import com.itos.coui.theme.CouiTheme
import com.trackr.core.designsystem.component.TrackrBottomSheet
import com.trackr.core.designsystem.coui.Checkbox
import com.trackr.core.designsystem.coui.CouiRuntime
import com.trackr.core.designsystem.coui.DropdownMenu
import com.trackr.core.designsystem.coui.DropdownMenuItem
import com.trackr.core.designsystem.coui.Surface
import com.trackr.core.designsystem.coui.rememberSheetDismissThen
import com.trackr.core.designsystem.resources.Res
import com.trackr.core.designsystem.resources.ic_qr_code
import com.trackr.core.designsystem.resources.more_actions
import com.trackr.core.designsystem.theme.TrackrTheme
import com.trackr.core.model.TransitCodeProvider
import com.trackr.core.ui.resources.Res as UiRes
import com.trackr.core.ui.resources.ui_code_chooser_title
import com.trackr.core.ui.resources.ui_code_menu_alipay
import com.trackr.core.ui.resources.ui_code_menu_default_provider
import com.trackr.core.ui.resources.ui_code_menu_show_button
import com.trackr.core.ui.resources.ui_code_menu_unionpay
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

private sealed interface TransitCodeMoreMenuAction {
    data object ToggleShowButton : TransitCodeMoreMenuAction
    data object DefaultProviderGroup : TransitCodeMoreMenuAction
    data class SelectDefaultProvider(val provider: TransitCodeProvider) : TransitCodeMoreMenuAction
}

/**
 * 乘车码选择面板右上角 More 按钮 + COUI 原厂二级菜单：
 * 1. 「显示乘车码按钮」勾选开关（点击直接切换，保留菜单展开便于观察状态变化）；
 * 2. 「默认乘车码」二级子菜单，展开后提供「支付宝」「云闪付」两个选项。
 */
@Composable
fun rememberTransitCodeSheetMoreButton(
    showTransitCodeButton: Boolean,
    onShowTransitCodeButtonChange: (Boolean) -> Unit,
    preferredTransitCodeProvider: TransitCodeProvider,
    onPreferredTransitCodeProviderChange: (TransitCodeProvider) -> Unit,
): CouiSheetButton {
    var menuExpanded by remember { mutableStateOf(false) }
    val moreDescription = stringResource(Res.string.more_actions)
    return CouiSheetButton(
        onClick = { menuExpanded = true },
        icon = {
            CouiIcon(
                modifier = Modifier.size(24.dp),
                imageVector = CouiIcons.Outlined.More,
                contentDescription = moreDescription,
            )
        },
        popupContent = {
            TransitCodeSheetMoreMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                showTransitCodeButton = showTransitCodeButton,
                onShowTransitCodeButtonChange = onShowTransitCodeButtonChange,
                preferredTransitCodeProvider = preferredTransitCodeProvider,
                onPreferredTransitCodeProviderChange = onPreferredTransitCodeProviderChange,
            )
        },
    )
}

@Composable
private fun TransitCodeSheetMoreMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    showTransitCodeButton: Boolean,
    onShowTransitCodeButtonChange: (Boolean) -> Unit,
    preferredTransitCodeProvider: TransitCodeProvider,
    onPreferredTransitCodeProviderChange: (TransitCodeProvider) -> Unit,
) {
    // 对齐 COUI-Kit Demo `HalfSheetMoreMenu`：首次点击才装配菜单，之后保留以播完退场动画
    var opened by remember { mutableStateOf(expanded) }
    if (!opened) {
        if (!expanded) return
        SideEffect { opened = true }
    }
    val showButtonLabel = stringResource(UiRes.string.ui_code_menu_show_button)
    val defaultProviderLabel = stringResource(UiRes.string.ui_code_menu_default_provider)
    val alipayLabel = stringResource(UiRes.string.ui_code_menu_alipay)
    val unionPayLabel = stringResource(UiRes.string.ui_code_menu_unionpay)

    if (CouiRuntime.isRobolectric) {
        var subMenuOpen by remember(expanded) { mutableStateOf(false) }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = {
                subMenuOpen = false
                onDismissRequest()
            },
        ) {
            if (!subMenuOpen) {
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = showTransitCodeButton,
                                onCheckedChange = null,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = showButtonLabel)
                        }
                    },
                    onClick = { onShowTransitCodeButtonChange(!showTransitCodeButton) },
                )
                DropdownMenuItem(
                    text = { Text(text = defaultProviderLabel) },
                    onClick = { subMenuOpen = true },
                )
            } else {
                DropdownMenuItem(
                    text = { Text(text = alipayLabel) },
                    onClick = {
                        subMenuOpen = false
                        onDismissRequest()
                        onPreferredTransitCodeProviderChange(TransitCodeProvider.ALIPAY)
                    },
                )
                DropdownMenuItem(
                    text = { Text(text = unionPayLabel) },
                    onClick = {
                        subMenuOpen = false
                        onDismissRequest()
                        onPreferredTransitCodeProviderChange(TransitCodeProvider.UNIONPAY)
                    },
                )
            }
        }
        return
    }

    val dark = CouiTheme.isDark
    CouiMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        offset = DpOffset(0.dp, 4.dp),
        style = CouiMenuDefaults.style(dark),
        showSelectionCheckmark = true,
        items = listOf(
            CouiMenuItem(
                value = TransitCodeMoreMenuAction.ToggleShowButton,
                text = showButtonLabel,
                checked = showTransitCodeButton,
            ),
            CouiMenuItem(
                value = TransitCodeMoreMenuAction.DefaultProviderGroup,
                text = defaultProviderLabel,
                children = listOf(
                    CouiMenuItem(
                        value = TransitCodeMoreMenuAction.SelectDefaultProvider(TransitCodeProvider.ALIPAY),
                        text = alipayLabel,
                        selected = preferredTransitCodeProvider == TransitCodeProvider.ALIPAY,
                    ),
                    CouiMenuItem(
                        value = TransitCodeMoreMenuAction.SelectDefaultProvider(TransitCodeProvider.UNIONPAY),
                        text = unionPayLabel,
                        selected = preferredTransitCodeProvider == TransitCodeProvider.UNIONPAY,
                    ),
                ),
            ),
        ),
        onItemClick = { item ->
            when (val action = item.value) {
                TransitCodeMoreMenuAction.ToggleShowButton -> {
                    onShowTransitCodeButtonChange(!showTransitCodeButton)
                }
                TransitCodeMoreMenuAction.DefaultProviderGroup -> Unit
                is TransitCodeMoreMenuAction.SelectDefaultProvider -> {
                    onDismissRequest()
                    onPreferredTransitCodeProviderChange(action.provider)
                }
            }
        },
    )
}

/**
 * 乘车码平台选择（「我的」里选了「每次询问」时才弹，v3）。
 * 右上角 More 菜单可快速开关「显示乘车码按钮」或设定默认乘车码。
 *
 * @param onSelect 选了哪个平台、要不要记成默认（固定传 false，默认渠道统一在右上角 More 子菜单设定）
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransitCodeChooserSheet(
    onDismiss: () -> Unit,
    onSelect: (provider: TransitCodeProvider, saveAsDefault: Boolean) -> Unit,
    showTransitCodeButton: Boolean = true,
    onShowTransitCodeButtonChange: (Boolean) -> Unit = {},
    preferredTransitCodeProvider: TransitCodeProvider = TransitCodeProvider.ASK_ALWAYS,
    onPreferredTransitCodeProviderChange: (TransitCodeProvider) -> Unit = {},
) {
    val dimens = TrackrTheme.dimens
    val moreButton = rememberTransitCodeSheetMoreButton(
        showTransitCodeButton = showTransitCodeButton,
        onShowTransitCodeButtonChange = onShowTransitCodeButtonChange,
        preferredTransitCodeProvider = preferredTransitCodeProvider,
        onPreferredTransitCodeProviderChange = onPreferredTransitCodeProviderChange,
    )

    TrackrBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(UiRes.string.ui_code_chooser_title),
        trailingButton = moreButton,
    ) {
        // 必须在面板内容里取，才能拿到面板提供的退场动画入口
        val dismissThen = rememberSheetDismissThen()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = dimens.spaceXl)
                .padding(top = dimens.spaceS, bottom = dimens.spaceXl)
        ) {
            ProviderRow(
                label = TransitCodeProvider.ALIPAY.displayName,
                brand = ALIPAY_BLUE,
                onClick = { dismissThen { onSelect(TransitCodeProvider.ALIPAY, false) } }
            )
            Spacer(modifier = Modifier.height(dimens.spaceM))
            ProviderRow(
                label = TransitCodeProvider.UNIONPAY.displayName,
                brand = UNIONPAY_RED,
                onClick = { dismissThen { onSelect(TransitCodeProvider.UNIONPAY, false) } }
            )
        }
    }
}

@Composable
private fun ProviderRow(label: String, brand: Color, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = brand.copy(alpha = 0.08f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = TrackrTheme.dimens.cardPadding, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = MaterialTheme.shapes.small, color = brand, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_qr_code),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.padding(7.dp)
                )
            }
            Spacer(modifier = Modifier.width(TrackrTheme.dimens.spaceM))
            Text(text = label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

/** 支付宝、云闪付的品牌色（只用在选择弹层的图标底色上） */
private val ALIPAY_BLUE = Color(0xFF1677FF)
private val UNIONPAY_RED = Color(0xFFE60012)
