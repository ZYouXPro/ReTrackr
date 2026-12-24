package com.trackr.core.designsystem.coui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.layout.Scaffold as CouiScaffold
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.rememberCouiTextStyle
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiContentColor
import com.itos.coui.theme.LocalCouiTextStyle
import com.itos.coui.topappbar.CouiTopAppBarDefaults
import com.itos.coui.topappbar.CouiTopAppBarScrollBehavior
import com.itos.coui.topappbar.LargeTopAppBar as CouiLargeTopAppBar
import com.itos.coui.topappbar.TopAppBar as CouiTopAppBar

/**
 * COUI-Kit 版本的 `Scaffold`：保留原 Material 3 调用方式（含 `snackbarHost`、`contentWindowInsets`），
 * 内部交给 COUI `Scaffold`，由它自动把正文视口录制成背景源，供顶栏 / 底栏 / 浮动按钮做渐进模糊与材质采样。
 *
 * - `topBar` / `bottomBar` / `floatingActionButton` 槽位由 COUI 处理安全区，调用方不再重复加 statusBarsPadding；
 * - `snackbarHost` 叠放在正文之上、底栏之上（与原 M3 的展示位置一致）；
 * - 字号提示等 Toast 的显示、隐藏与位置沿用宿主传入的 composable。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Scaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: (@Composable () -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.background,
    contentColor: Color = contentColorFor(containerColor),
    tonalElevation: Dp = 0.dp,
    contentWindowInsets: WindowInsets = ScaffoldDefaults.contentWindowInsets,
    content: @Composable (PaddingValues) -> Unit,
) {
    Box(modifier = modifier.fillMaxSize().background(containerColor)) {
        CouiScaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                CompositionLocalProvider(
                    LocalContentColor provides contentColor,
                    LocalCouiContentColor provides contentColor,
                ) { topBar() }
            },
            bottomBar = {
                CompositionLocalProvider(
                    LocalContentColor provides contentColor,
                    LocalCouiContentColor provides contentColor,
                ) { bottomBar() }
            },
            containerColor = containerColor,
            windowInsets = contentWindowInsets,
            floatingActionButton = floatingActionButton?.let { fab ->
                {
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 16.dp)
                    ) {
                        CompositionLocalProvider(
                            LocalContentColor provides contentColor,
                            LocalCouiContentColor provides contentColor,
                        ) { fab() }
                    }
                }
            },
        ) { padding ->
            CompositionLocalProvider(
                LocalContentColor provides contentColor,
                LocalCouiContentColor provides contentColor,
            ) {
                Box(Modifier.fillMaxSize()) {
                    content(padding)
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = padding.calculateBottomPadding())
                    ) { snackbarHost() }
                }
            }
        }
    }
}

/** COUI 顶栏配色：兼容 M3 `TopAppBarDefaults.topAppBarColors(...)` 的调用形态。 */
@Immutable
data class TopAppBarColors(
    val containerColor: Color = Color.Unspecified,
    val scrolledContainerColor: Color = Color.Unspecified,
    val navigationIconContentColor: Color = Color.Unspecified,
    val titleContentColor: Color = Color.Unspecified,
    val actionIconContentColor: Color = Color.Unspecified,
)

/**
 * 顶部栏折叠行为：包一层 COUI 的 [CouiTopAppBarScrollBehavior]。
 * 挂在容器 `Modifier.nestedScroll(...)` 上即可驱动 COUI `LargeTopAppBar` 折叠。
 */
@Stable
class TopAppBarScrollBehavior internal constructor(
    internal val delegate: CouiTopAppBarScrollBehavior?,
) {
    val nestedScrollConnection: NestedScrollConnection
        get() = delegate?.nestedScrollConnection ?: NoOpNestedScrollConnection

    /** 折叠过程中内容顶部留白（与 COUI 顶栏状态一致），配合 `Modifier.consumeWindowInsets` 使用。 */
    fun contentPadding(padding: PaddingValues, density: Density): PaddingValues =
        delegate?.state?.contentPadding(padding, density) ?: padding
}

private object NoOpNestedScrollConnection : NestedScrollConnection

@Composable
private fun rememberTopAppBarScrollBehavior(delegate: CouiTopAppBarScrollBehavior?): TopAppBarScrollBehavior =
    remember(delegate) { TopAppBarScrollBehavior(delegate) }

object TopAppBarDefaults {
    val TopAppBarExpandedHeight: Dp = CouiTopAppBarDefaults.height
    val LargeTopAppBarExpandedHeight: Dp = CouiTopAppBarDefaults.expandedHeight

    val windowInsets: WindowInsets
        @Composable get() = CouiTopAppBarDefaults.windowInsets

    @Composable
    fun exitUntilCollapsedScrollBehavior(canScroll: () -> Boolean = { true }): TopAppBarScrollBehavior =
        rememberTopAppBarScrollBehavior(CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior(canScroll))

    @Composable
    fun pinnedScrollBehavior(): TopAppBarScrollBehavior = rememberTopAppBarScrollBehavior(null)

    @Composable
    fun topAppBarColors(
        containerColor: Color = Color.Unspecified,
        scrolledContainerColor: Color = Color.Unspecified,
        navigationIconContentColor: Color = Color.Unspecified,
        titleContentColor: Color = Color.Unspecified,
        actionIconContentColor: Color = Color.Unspecified,
    ): TopAppBarColors = TopAppBarColors(
        containerColor = containerColor,
        scrolledContainerColor = scrolledContainerColor,
        navigationIconContentColor = navigationIconContentColor,
        titleContentColor = titleContentColor,
        actionIconContentColor = actionIconContentColor,
    )
}

@Composable
private fun TopAppBarColors.toCouiColors(): com.itos.coui.topappbar.CouiTopAppBarColors =
    CouiTopAppBarDefaults.colors(
        backgroundColor = containerColor.takeIf { it.isSpecified } ?: Color.Unspecified,
        titleColor = titleContentColor.takeIf { it.isSpecified } ?: Color.Unspecified,
        navigationIconColor = navigationIconContentColor.takeIf { it.isSpecified } ?: Color.Unspecified,
        actionIconColor = actionIconContentColor.takeIf { it.isSpecified } ?: Color.Unspecified,
        dark = CouiTheme.isDark,
    )

/** COUI 普通顶栏（带渐进模糊背景）：放在 [Scaffold] 的 `topBar` 槽位里自动获得背景源。 */
@Composable
fun TopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    expandedHeight: Dp = TopAppBarDefaults.TopAppBarExpandedHeight,
    windowInsets: WindowInsets = CouiTopAppBarDefaults.windowInsets,
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(),
    scrollBehavior: TopAppBarScrollBehavior? = null,
    maxLines: Int = 1,
) {
    if (CouiRuntime.isRobolectric) {
        RobolectricTopAppBar(title, modifier, navigationIcon, actions, windowInsets, colors, expanded = false)
        return
    }
    val resolvedColors = colors.toCouiColors()
    // 紧凑单行顶栏显式使用 CouiTextKind.TopBar（18sp / sans-serif-medium / 字重 550），
    // 避免 CouiTopAppBar 默认沿用 HomeTitle 的 700 粗体导致二级页标题偏粗。
    val compactTitleStyle = rememberCouiTextStyle(CouiTextKind.TopBar).copy(color = resolvedColors.titleColor)
    CouiTopAppBar(
        modifier = modifier,
        title = {
            CompositionLocalProvider(
                LocalTextStyle provides compactTitleStyle,
                LocalCouiTextStyle provides compactTitleStyle,
                content = title,
            )
        },
        navigationIcon = navigationIcon,
        actions = actions,
        dark = CouiTheme.isDark,
        colors = resolvedColors,
        windowInsets = windowInsets,
    )
}

/** COUI 大标题折叠顶栏（[scrollBehavior] 传 [TopAppBarDefaults.exitUntilCollapsedScrollBehavior] 的结果）。 */
@Composable
fun LargeTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    expandedHeight: Dp = TopAppBarDefaults.LargeTopAppBarExpandedHeight,
    windowInsets: WindowInsets = CouiTopAppBarDefaults.windowInsets,
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(),
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    if (CouiRuntime.isRobolectric) {
        RobolectricTopAppBar(title, modifier, navigationIcon, actions, windowInsets, colors, expanded = true)
        return
    }
    val collapsedHeight = CouiTopAppBarDefaults.collapsedHeight
    val safeExpandedHeight = if (expandedHeight > collapsedHeight) expandedHeight else collapsedHeight + 56.dp
    CouiLargeTopAppBar(
        modifier = modifier,
        title = title,
        navigationIcon = navigationIcon,
        actions = actions,
        scrollBehavior = scrollBehavior?.delegate,
        dark = CouiTheme.isDark,
        colors = colors.toCouiColors(),
        windowInsets = windowInsets,
        expandedHeight = safeExpandedHeight,
        collapsedHeight = collapsedHeight,
    )
}

/** 主机测试（Robolectric）专用顶栏：AGSL 模糊着色器无法在本地图形后端运行时的同色系替代实现。 */
@Composable
private fun RobolectricTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier,
    navigationIcon: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    windowInsets: WindowInsets,
    colors: TopAppBarColors,
    expanded: Boolean,
) {
    val container = colors.containerColor.takeIf { it.isSpecified } ?: MaterialTheme.colorScheme.background
    val titleColor = colors.titleContentColor.takeIf { it.isSpecified } ?: MaterialTheme.colorScheme.onSurface
    val navColor = colors.navigationIconContentColor.takeIf { it.isSpecified } ?: MaterialTheme.colorScheme.onSurface
    val actionColor = colors.actionIconContentColor.takeIf { it.isSpecified } ?: MaterialTheme.colorScheme.onSurface
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(container)
            .windowInsetsPadding(windowInsets)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (expanded) 96.dp else 64.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = if (expanded) Alignment.Bottom else Alignment.CenterVertically,
        ) {
            CompositionLocalProvider(
                LocalContentColor provides navColor,
                LocalCouiContentColor provides navColor,
            ) { navigationIcon() }
            Box(
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                contentAlignment = if (expanded) Alignment.BottomStart else Alignment.CenterStart,
            ) {
                CompositionLocalProvider(
                    LocalContentColor provides titleColor,
                    LocalCouiContentColor provides titleColor,
                ) {
                    ProvideTextStyle(MaterialTheme.typography.titleLarge) { title() }
                }
            }
            CompositionLocalProvider(
                LocalContentColor provides actionColor,
                LocalCouiContentColor provides actionColor,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, content = actions)
            }
        }
    }
}
