package com.trackr.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.ScrollState
import android.os.Build
import com.itos.coui.effect.LocalCouiContourGlowEnabled
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.icon.Icon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.layout.Scaffold
import com.itos.coui.menu.CouiMenuDefaults
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.Menu
import com.itos.coui.menu.couiMenuAnchor
import com.itos.coui.menu.rememberCouiMenuAnchor
import com.itos.coui.radiobutton.RadioButton
import com.itos.coui.scroll.CouiOverscrollEffect
import com.itos.coui.scroll.couiVerticalScroll
import com.itos.coui.scroll.rememberCouiOverscrollEffect
import com.itos.coui.shape.CouiShape
import com.itos.coui.switch.Switch
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.text.rememberCouiTextStyle
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.CouiTopAppBarButtonDefaults
import com.itos.coui.topappbar.LargeTopAppBar
import com.itos.coui.topappbar.TopAppBarButton
import com.trackr.core.designsystem.coui.CouiMenuHost
import com.trackr.core.designsystem.coui.CouiRuntime

/**
 * COUI-Kit Demo 风格的页面骨架：COUI `Scaffold` + 固定标题顶栏（标题固定在返回按钮右侧，不随滚动变化）
 * + 圆形返回按钮 + COUI 惯性回弹滚动。
 *
 * 与 Demo 的 `DemoSettingsPage` 对齐：页面底色取 `CouiPageDefaults.themeColors().background`，
 * 正文以 [CouiPageDefaults.groupSpacing] 收尾，直接放入 COUI `Group` / `Item` / `Divider` 即可得到 Demo 的设置页版式。
 */
@Composable
fun TrackrPage(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    backDescription: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
    scrollState: ScrollState = rememberScrollState(),
    floatingAction: (@Composable () -> Unit)? = null,
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val dark = CouiTheme.isDark
    val colors = CouiPageDefaults.themeColors(dark)
    // 主机测试的本地图形后端没有真实刷新率，回弹效果退回普通滚动
    val robolectric = CouiRuntime.isRobolectric
    val overscroll: CouiOverscrollEffect? =
        if (robolectric) null else rememberCouiOverscrollEffect()
    Box(modifier = modifier.fillMaxSize()) {
        com.trackr.core.designsystem.coui.Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = colors.background,
            floatingActionButton = floatingAction,
            bottomBar = bottomBar,
            topBar = {
                com.trackr.core.designsystem.coui.TopAppBar(
                    title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, color = colors.title) },
                    navigationIcon = {
                        if (onBack != null) TrackrBackButton(onClick = onBack, contentDescription = backDescription)
                    },
                    actions = actions,
                    colors = com.trackr.core.designsystem.coui.TopAppBarDefaults.topAppBarColors(
                        containerColor = colors.background,
                        scrolledContainerColor = colors.background,
                        titleContentColor = colors.title,
                        navigationIconContentColor = colors.title,
                        actionIconContentColor = colors.title,
                    ),
                )
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .couiVerticalScroll(scrollState, overscrollEffect = overscroll)
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
                    .padding(bottom = CouiPageDefaults.groupSpacing),
                content = content,
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp),
            contentAlignment = Alignment.BottomCenter,
        ) { snackbarHost() }
    }
}

/**
 * COUI-Kit Demo 的顶栏圆形图标按钮（`DemoSettingsPage` 返回键 / 顶栏操作同款，直接照抄）：
 * API 34+ 且在 COUI 顶栏内时使用带浮动玻璃材质、轮廓光、跟手高光与阴影的 COUI `TopAppBarButton`；
 * 低版本 / 主机测试 / 非顶栏位置退回 Demo 的 48dp 圆形按压反馈按钮。
 */
@Composable
fun CouiTopBarIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = CouiTheme.colorScheme.onSurface,
    inCouiTopBar: Boolean = true,
) {
    val dark = CouiTheme.isDark
    val resolvedTint = if (enabled) tint else tint.copy(alpha = 0.38f)
    if (inCouiTopBar && Build.VERSION.SDK_INT >= 34 && !CouiRuntime.isRobolectric) {
        val density = LocalDensity.current.density
        val contour = LocalCouiContourGlowEnabled.current
        TopAppBarButton(
            modifier = modifier,
            onClick = onClick,
            enabled = enabled,
            style = CouiTopAppBarButtonDefaults.style(dark).copy(
                contentColor = resolvedTint,
                textStyle = rememberCouiTextStyle(CouiTextKind.TopBar),
                cursorColor = CouiTheme.colorScheme.accent,
                material = { CouiTopAppBarButtonDefaults.systemMaterial(dark, it) },
                shadow = { CouiTopAppBarButtonDefaults.shadow(dark, it, density, contour, alphaScale = 1f) },
            ),
            themeTint = CouiTheme.materialTintFor(dark),
        ) {
            Icon(
                modifier = Modifier.size(24.dp),
                imageVector = icon,
                contentDescription = contentDescription,
                tint = resolvedTint,
            )
        }
    } else {
        val source = remember { MutableInteractionSource() }
        Box(
            modifier = modifier
                .size(48.dp)
                .clip(CouiShape(24.dp, 2f))
                .couiButtonFeedback(dark, source, enabled)
                .clickable(source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
                .semantics { if (contentDescription != null) this.contentDescription = contentDescription },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                modifier = Modifier.size(24.dp),
                imageVector = icon,
                contentDescription = null,
                tint = resolvedTint,
            )
        }
    }
}

/** COUI-Kit Demo 的返回按钮：COUI `TopAppBarButton` + 圆形返回图标（低版本退回同形态按压按钮）。 */
@Composable
fun TrackrBackButton(
    onClick: () -> Unit,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = CouiTheme.colorScheme.onSurface,
    inCouiTopBar: Boolean = true,
) {
    CouiTopBarIconButton(
        icon = CouiIcons.Filled.Back,
        contentDescription = contentDescription,
        onClick = onClick,
        modifier = modifier,
        tint = tint,
        inCouiTopBar = inCouiTopBar,
    )
}

/** COUI 顶栏圆形操作按钮（Demo 顶栏 actions 使用的同款，带高光 / 跟手 / 玻璃材质）。 */
@Composable
fun TrackrTopBarActionButton(
    onClick: () -> Unit,
    contentDescription: String?,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = CouiTheme.colorScheme.onSurface,
    inCouiTopBar: Boolean = true,
) {
    CouiTopBarIconButton(
        icon = icon,
        contentDescription = contentDescription,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        tint = tint,
        inCouiTopBar = inCouiTopBar,
    )
}

/**
 * COUI Demo 设置行：标题 + 可选摘要 + 可选右侧值 + 跳转箭头。
 * 对应 Demo 的 `DemoPreference`，放在 COUI `Group` 内并用 `Divider()` 分隔。
 */
@Composable
fun CouiPreference(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    value: String? = null,
    valueColor: Color = Color.Unspecified,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    showChevron: Boolean = onClick != null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val dark = CouiTheme.isDark
    val colors = CouiPageDefaults.themeColors(dark)
    Item(
        modifier = modifier,
        icon = icon,
        onClick = onClick,
        enabled = enabled,
        title = {
            CouiText(
                text = title,
                kind = CouiTextKind.ItemTitle,
                color = if (enabled) colors.title else colors.disabled,
                textAlign = TextAlign.Start,
            )
        },
        summary = summary?.takeIf { it.isNotEmpty() }?.let { text ->
            @Composable {
                CouiText(
                    text = text,
                    kind = CouiTextKind.ItemSummary,
                    color = if (enabled) colors.summary else colors.disabled,
                    textAlign = TextAlign.Start,
                )
            }
        },
        trailing = {
            if (trailing != null) {
                trailing()
            } else {
                if (!value.isNullOrEmpty()) {
                    CouiText(
                        modifier = Modifier.widthIn(max = 162.dp).padding(start = 16.dp),
                        text = value,
                        kind = CouiTextKind.ItemValue,
                        color = when {
                            !enabled -> colors.disabled
                            valueColor.isSpecified -> valueColor
                            else -> colors.summary
                        },
                        textAlign = TextAlign.End,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (showChevron) {
                    Icon(
                        modifier = Modifier.padding(start = 4.dp).size(width = 12.dp, height = 24.dp),
                        imageVector = CouiIcons.Filled.Next,
                        contentDescription = null,
                        tint = Color(if (dark) 0x4DFFFFFF else 0x42000000),
                    )
                }
            }
        },
    )
}

/**
 * COUI Demo 开关行：整行负责点击与 `Role.Switch` 语义，滑块拖动提交给同一回调。
 * 对应 Demo 的 `DemoSwitchPreference`。
 */
@Composable
fun CouiSwitchPreference(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
) {
    val dark = CouiTheme.isDark
    val colors = CouiPageDefaults.themeColors(dark)
    val source = remember { MutableInteractionSource() }
    // 整行可点 / 直接拖开关都走同一套 COUI 302 触感
    val toggleHaptic = rememberToggleHaptic()
    Item(
        modifier = modifier
            .couiButtonFeedback(dark, source, enabled, list = true)
            .toggleable(checked, source, null, enabled, Role.Switch) { next ->
                toggleHaptic(next)
                onCheckedChange(next)
            },
        icon = icon,
        enabled = enabled,
        title = {
            CouiText(
                text = title,
                kind = CouiTextKind.ItemTitle,
                color = if (enabled) colors.title else colors.disabled,
                textAlign = TextAlign.Start,
            )
        },
        summary = summary?.takeIf { it.isNotEmpty() }?.let { text ->
            @Composable {
                CouiText(
                    text = text,
                    kind = CouiTextKind.ItemSummary,
                    color = if (enabled) colors.summary else colors.disabled,
                    textAlign = TextAlign.Start,
                )
            }
        },
        trailing = {
            Switch(
                modifier = Modifier.padding(start = 16.dp),
                checked = checked,
                onCheckedChange = null,
                dark = dark,
                enabled = enabled,
                interactionSource = source,
                onDragCheckedChange = { next ->
                    toggleHaptic(next)
                    onCheckedChange(next)
                },
            )
        },
    )
}

/** COUI Demo 单选行：整行承担 `Role.RadioButton` 语义，右侧 COUI 单选圈。 */
@Composable
fun CouiSelectPreference(
    title: String,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
) {
    val dark = CouiTheme.isDark
    val colors = CouiPageDefaults.themeColors(dark)
    val source = remember { MutableInteractionSource() }
    Item(
        modifier = modifier
            .couiButtonFeedback(dark, source, enabled, list = true)
            .selectable(selected, source, null, enabled, Role.RadioButton, onSelect),
        icon = icon,
        enabled = enabled,
        title = {
            CouiText(
                text = title,
                kind = CouiTextKind.ItemTitle,
                color = if (enabled) colors.title else colors.disabled,
                textAlign = TextAlign.Start,
            )
        },
        summary = summary?.takeIf { it.isNotEmpty() }?.let { text ->
            @Composable {
                CouiText(
                    text = text,
                    kind = CouiTextKind.ItemSummary,
                    color = if (enabled) colors.summary else colors.disabled,
                    textAlign = TextAlign.Start,
                )
            }
        },
        trailing = {
            RadioButton(
                modifier = Modifier.padding(start = 16.dp).size(24.dp),
                selected = selected,
                enabled = enabled,
            )
        },
    )
}

/**
 * COUI Demo 选项行：点击弹出 COUI `Menu`（贴着触点弹出，当前项选中），选中即写回。
 * 对应 Demo 的 `DemoPopupPreference`。
 */
@Composable
fun <T> CouiPopupPreference(
    title: String,
    value: String,
    options: List<T>,
    selected: T,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
    headerText: String? = null,
) {
    val dark = CouiTheme.isDark
    val colors = CouiPageDefaults.themeColors(dark)
    val source = remember { MutableInteractionSource() }
    val anchor = rememberCouiMenuAnchor()
    var expanded by remember { mutableStateOf(false) }
    val items = remember(options, selected, expanded) {
        options.map { option ->
            CouiMenuItem(
                value = option,
                text = optionLabel(option),
                selected = option == selected,
            )
        }
    }
    Box(modifier) {
        Item(
            modifier = Modifier
                .couiMenuAnchor(anchor)
                .couiButtonFeedback(dark, source, enabled, list = true, hoverLocked = expanded)
                .clickable(source, null, enabled, role = Role.Button) { anchor.open { expanded = true } },
            icon = icon,
            enabled = enabled,
            title = {
                CouiText(
                    text = title,
                    kind = CouiTextKind.ItemTitle,
                    color = if (enabled) colors.title else colors.disabled,
                    textAlign = TextAlign.Start,
                )
            },
            summary = summary?.takeIf { it.isNotEmpty() }?.let { text ->
                @Composable {
                    CouiText(
                        text = text,
                        kind = CouiTextKind.ItemSummary,
                        color = if (enabled) colors.summary else colors.disabled,
                        textAlign = TextAlign.Start,
                    )
                }
            },
            trailing = {
                if (value.isNotEmpty()) {
                    CouiText(
                        modifier = Modifier.padding(start = 16.dp),
                        text = value,
                        kind = CouiTextKind.ItemValue,
                        color = if (enabled) colors.summary else colors.disabled,
                        textAlign = TextAlign.End,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    modifier = Modifier.padding(start = 4.dp).size(width = 14.dp, height = 24.dp),
                    imageVector = CouiIcons.Outlined.Popup,
                    contentDescription = null,
                    tint = Color(if (dark) 0x4DFFFFFF else 0x42000000),
                )
            },
        )
        CouiMenuHost(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            items = items,
            onItemClick = { item ->
                expanded = false
                if (item.value != selected) onSelect(item.value)
            },
            anchor = anchor,
            headerText = headerText,
        )
    }
}

/** 组内条目之间的 COUI 细分隔线（带默认缩进）。 */
@Composable
fun CouiGroupDivider() {
    Divider()
}

/** 与 Demo 一致的设置分组：直接使用 COUI `Group`（卡片 24dp 平滑圆角 + 组标题 + 组间距）。 */
@Composable
fun CouiGroup(
    title: String? = null,
    footer: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Group(
        modifier = modifier,
        title = title,
        footer = footer,
        colors = CouiPageDefaults.themeColors(),
        content = content,
    )
}

/** 供需要「一组卡片」外观但内容不是设置行的页面复用：COUI 分组卡片容器（无标题）。 */
@Composable
fun CouiCardGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Group(modifier = modifier, colors = CouiPageDefaults.themeColors(), content = content)
}

/** COUI 风格的小胶囊标签（替代 M3 的 StatusPill / CountPill 配色逻辑）。 */
@Composable
fun CouiPill(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = CouiTheme.colorScheme.container,
    contentColor: Color = CouiTheme.colorScheme.onSurfaceVariant,
    textKind: CouiTextKind = CouiTextKind.GroupTitle,
) {
    Box(
        modifier = modifier
            .clip(CouiShape(999.dp, 2f))
            .background(containerColor)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        CouiText(
            text = text,
            kind = textKind,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** COUI 顶栏右侧的文本操作按钮（例如「编辑」「全部」）。 */
@Composable
fun CouiTopBarTextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val dark = CouiTheme.isDark
    val source = remember { MutableInteractionSource() }
    val colors = CouiPageDefaults.themeColors(dark)
    Box(
        modifier = modifier
            .clip(CouiShape(999.dp, 2f))
            .couiButtonFeedback(dark, source, enabled)
            .clickable(source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        CouiText(
            text = text,
            kind = CouiTextKind.ItemValue,
            color = if (enabled) colors.accent else colors.disabled,
            maxLines = 1,
        )
    }
}
