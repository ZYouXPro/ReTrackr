package com.trackr.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.ime
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.compose.foundation.background
import com.itos.coui.icons.CouiIcons
import com.itos.coui.menu.ProvideCouiMenuBackdrop
import com.itos.coui.navigation3.CouiBackPreset
import com.itos.coui.navigation3.PredictiveBackNavDisplay
import com.itos.coui.theme.CouiTheme
import com.trackr.core.designsystem.coui.AlertDialog
import com.trackr.core.designsystem.coui.Scaffold
import com.trackr.core.designsystem.coui.TextButton
import com.trackr.core.data.repository.AmapKeyRepository
import com.trackr.core.designsystem.theme.TrackrTheme
import com.trackr.core.model.UiMode
import com.trackr.core.navigation.Navigator
import com.trackr.core.navigation.OverlayKey
import com.trackr.core.navigation.ScreenKey
import com.trackr.core.navigation.TopLevel
import com.trackr.core.navigation.TrackrNavigator
import com.trackr.core.navigation.deeplink.DeepLink
import com.trackr.core.navigation.scene.BottomSheetSceneStrategy
import com.trackr.core.navigation.rememberNavigationState
import com.trackr.feature.favorites.favoritesEntries
import com.trackr.feature.line.lineEntries
import com.trackr.feature.me.meEntries
import com.trackr.feature.route.routeEntries
import com.trackr.feature.search.searchEntries
import com.trackr.feature.stop.stopEntries
import com.trackr.ui.navigation.LocalAppViewModelStoreOwner
import com.trackr.ui.navigation.rememberVisibleTabs
import com.trackr.ui.bottombar.LocalBottomBarCollapseOffset
import com.trackr.ui.bottombar.LocalBottomBarRevealer
import com.trackr.ui.bottombar.LocalBottomBarHeight
import com.trackr.ui.components.LocalRemindersAddRequest
import com.trackr.ui.icons.TrackrIcons
import com.trackr.app.navigation.AppTabBar
import com.trackr.app.navigation.AppTabBarAction
import com.trackr.feature.bus.home.BusHomeEvent
import com.trackr.feature.bus.home.BusHomeViewModel
import com.trackr.ui.screens.routedetail.RouteDetailViewModel
import com.trackr.ui.screens.routeplan.RoutePlanViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * 应用的根 Composable（重构计划 §2.2、§3.3、§8.4）：主题和导航结构都按 [AppShellViewModel] 的界面模式选——
 * 标准版是底栏 + 各页签的返回栈（[TrackrNavApp]），长辈版是一条栈、没有底栏（[ElderNavApp]）。
 * 第 17 步从 `MainActivity` 原样搬来；`MainActivity` 只剩 Intent 处理和 `setContent { TrackrRoot(…) }`。
 *
 * @param deepLink 待落栈的链接（`DeepLinkParser` 解析小组件 / 快捷方式 / 通知的 `trackr://` 得到，§3.6）。
 *   落完调 [onDeepLinkConsumed]，调用方把它清掉（一次性消费）。乘车码链接不入栈，由平台层直接处理，不传进来。
 */
@Composable
fun TrackrRoot(
    deepLink: DeepLink? = null,
    onDeepLinkConsumed: () -> Unit = {},
    onAmapPrivacyAccepted: () -> Unit = {},
    onOpenSecondaryPage: ((ScreenKey) -> Unit)? = null,
) {
    // 界面模式在 NavDisplay 之上读（§8.2）：决定主题和导航结构（标准版 / 长辈版，§8.4）
    val shellViewModel = koinViewModel<AppShellViewModel>()
    val shell by shellViewModel.shell.collectAsStateWithLifecycle()
    val effectiveOpenSecondaryPage: ((ScreenKey) -> Unit)? =
        if (shell.nativePredictiveBack) onOpenSecondaryPage else null

    TrackrTheme(uiMode = shell.uiMode, themeMode = shell.themeMode, themeColors = shell.themeColors) {
        // TrackrTheme 内部已提供 ProvideCouiTopAppBarBlur(useComposeBlur = true)，此处不再重复嵌套；
        // 对齐 COUI-Kit DemoHostActivity：isolateContent = false 避免日常滑动时整窗强制离屏渲染；
        // 弹窗 / 菜单 / 面板打开时由 CouiBackdrop.RetainWhileComposed() 自动恢复离屏采样，显示效果完全一致。
        ProvideCouiMenuBackdrop(isolateContent = false) { windowSource ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CouiTheme.colorScheme.background)
                    .then(windowSource)
            ) {
                // 原来在 NavDisplay 外取、跨页共享的 ViewModel（首页、搜索、规划 / 收藏）仍挂在这一层
                val appViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current) {
                    "TrackrRoot 要放在有 ViewModelStoreOwner 的地方（如 Activity）"
                }
                CompositionLocalProvider(LocalAppViewModelStoreOwner provides appViewModelStoreOwner) {
                    // Android：地图会话（切页签不销毁地图）
                    val amapKeys = koinInject<AmapKeyRepository>()
                    val privacyConsent by amapKeys.privacyConsent.collectAsStateWithLifecycle()
                    // 长辈版没有地图规划，不建地图会话
                    PlatformHost(enabled = privacyConsent == true && shell.uiMode == UiMode.Standard) {
                        // 标准版 3 个页签各一条栈；长辈版一条栈、没有底栏（§8.4）。切换模式时新模式从首页开始（Q9）
                        UiModeNavHost(
                            uiMode = shell.uiMode,
                            standard = {
                                TrackrNavApp(
                                    deepLink = deepLink,
                                    onDeepLinkConsumed = onDeepLinkConsumed,
                                    onAmapPrivacyAccepted = onAmapPrivacyAccepted,
                                    onOpenSecondaryPage = effectiveOpenSecondaryPage,
                                )
                            },
                            elder = {
                                ElderNavApp(
                                    deepLink = deepLink,
                                    onDeepLinkConsumed = onDeepLinkConsumed,
                                    onOpenSecondaryPage = effectiveOpenSecondaryPage,
                                )
                            }
                        )
                    }
                    // 申请定位与通知权限（Android：首次打开时弹说明再申请）。
                    // 说明对话框和系统权限弹窗都关掉后，系统字体 ≥ 1.3 倍时再提示一次「试试长辈版」，两个对话框不叠在一起
                    PermissionOnboarding {
                        FontScalePrompt(
                            dismissed = shell.fontScalePromptDismissed,
                            onEnableElder = shellViewModel::enableElderFromPrompt,
                            onDismiss = shellViewModel::dismissFontScalePrompt
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackrNavApp(
    deepLink: DeepLink?,
    onDeepLinkConsumed: () -> Unit,
    onAmapPrivacyAccepted: () -> Unit,
    onOpenSecondaryPage: ((ScreenKey) -> Unit)? = null,
) {
    // 3 个页签各一条返回栈 + 当前页签，跨进程重建恢复（:core:navigation，重构计划 §3.3）
    val navigationState = rememberNavigationState()
    val navigator = remember(navigationState) { Navigator(navigationState) }

    // 跨页共享的 ViewModel：首页（首页 / 权限回调）、规划页和路线详情（规划页 / 路线详情页共用）。
    // 在这里（NavDisplay 外）先取一次 Activity 级的实例，收藏的自动 ETA 刷新、一次性数据修复都从这时开始
    val appViewModelStoreOwner = LocalAppViewModelStoreOwner.current
    val homeViewModel = koinViewModel<BusHomeViewModel>(viewModelStoreOwner = appViewModelStoreOwner)
    // 首页 ViewModel 建好就开着轮询；恢复到别的页签、或首页栈顶是子页时首页 Route 不组合，没人关它。
    // 和原来 shouldPollHome 第一帧一样：首页根页没显示就先关掉，之后由首页 Route 的 LifecycleStartEffect 开关
    LaunchedEffect(homeViewModel) {
        if (!navigationState.isShowingRootOf(ScreenKey.Home)) homeViewModel.setPollingActive(false)
    }
    koinViewModel<RoutePlanViewModel>(viewModelStoreOwner = appViewModelStoreOwner)
    koinViewModel<RouteDetailViewModel>(viewModelStoreOwner = appViewModelStoreOwner)

    // D2：没有高德 Key 就不显示「路线规划」；Key 被清空且正停在那个页签时回首页、清掉它的栈
    val visibleTabs = rememberVisibleTabs(koinInject<AmapKeyRepository>(), navigator)
    val hasMapKey = ScreenKey.RoutePlan in visibleTabs
    val amapKeys = koinInject<AmapKeyRepository>()
    val privacyConsent by amapKeys.privacyConsent.collectAsStateWithLifecycle()
    var showAmapPrivacyDialog by rememberSaveable { mutableStateOf(false) }

    // 标准版首页顶栏内联搜索是否展开（长辈版仍走独立搜索页）
    var isHomeSearching by rememberSaveable { mutableStateOf(false) }

    // 恢复到路线页但还没同意时回首页，并在用户主动进入路线页时再显示说明。
    LaunchedEffect(navigationState.topLevel, privacyConsent, hasMapKey) {
        if (hasMapKey && navigationState.topLevel == ScreenKey.RoutePlan && privacyConsent != true) {
            navigator.selectTab(ScreenKey.Home)
            showAmapPrivacyDialog = true
        }
    }

    // 收藏变化后同步桌面快捷方式与小组件：第 4 步起在应用级作用域里做（见 FavoritesShortcutWidgetSync）
    // 首页轮询开关：第 17 步起由首页 Route 的 LifecycleStartEffect 控制（重构计划 §4.4）

    // 来自桌面小组件、快捷方式或通知栏的跳转（§3.6）：合成返回栈，按返回回到页签根页。一次性消费，重放结果也不变
    // 首帧就带着的链接（冷启动）：只有它需要补关首页轮询，见下面
    val coldStartLink = remember { deepLink }
    LaunchedEffect(deepLink) {
        val link = deepLink ?: return@LaunchedEffect
        when (link) {
            is DeepLink.Stack -> {
                isHomeSearching = false
                navigator.applyDeepLink(link)
                // 冷启动时首帧先组合了首页，它的 entry 还没到 STARTED 就被线路页换掉，LifecycleStartEffect 不会跑 onStop，
                // 首页 ViewModel 就一直开着默认的轮询。和上面首帧的判断一样：首页根页没显示就关掉。
                // 只管冷启动：热启动时首页 entry 已经 STARTED，离开时自己会关；这里再关的话，推入动画没完就按返回，
                // 首页 entry 没离开过组合、不会再走 onStart，轮询就一直关着
                if (link === coldStartLink && !navigationState.isShowingRootOf(ScreenKey.Home)) {
                    homeViewModel.setPollingActive(false)
                }
            }
            // 「上了哪辆？」：弹层叠在当前栈顶，页签和下面的页都不动；栈顶已是它就不重复叠
            is DeepLink.ChooseBoardedBus -> navigator.open(ScreenKey.ChooseBoardedBus(link.sessionId))
            // 乘车码由平台层直接拉起，不会传到这里
            is DeepLink.TransitCode -> Unit
        }
        onDeepLinkConsumed()
    }

    val tabBar = koinInject<AppTabBar>()
    val isTopLevel = navigationState.isAtTabRoot

    // 控制滑动时底部导航栏平滑收起与展开
    var isNavigationBarVisible by rememberSaveable { mutableStateOf(true) }

    // 不靠滚动、但同样意味着「不再浏览长内容」的交互（拖底部面板、收起面板）用它把底栏叫回来。
    // 不回滚到顶部：面板一变，用户的注意力就从长内容上移开了。
    val revealBottomBar: () -> Unit = {
        if (isTopLevel) isNavigationBarVisible = true
    }

    // 切换 Tab 或从子页面返回根页面时，确保导航栏重置为显示状态
    LaunchedEffect(isTopLevel, navigationState.topLevel) {
        if (isTopLevel) {
            isNavigationBarVisible = true
        }
    }

    val nestedScrollConnection = remember(isTopLevel, tabBar) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (isTopLevel && tabBar.collapsesOnScroll) {
                    // 手指向上推，浏览下方更多内容 -> 向下滑出隐藏导航栏
                    if (consumed.y < -8f) {
                        isNavigationBarVisible = false
                    }
                    // 手指向下拉，回看上方内容或在顶部下拉 -> 向上滑入显示导航栏
                    else if (consumed.y > 8f || available.y > 8f) {
                        isNavigationBarVisible = true
                    }
                }
                return Offset.Zero
            }
        }
    }

    val navBarTranslationY by animateFloatAsState(
        targetValue = if (isNavigationBarVisible) 0f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "navBarTranslationY"
    )

    // 页面里贴底的悬浮元素（首页「乘车码」）要跟着底栏一起收起：给它一个「底栏已经滑下去多少」的距离。
    // 高度含系统导航栏内边距，收起后按钮仍停在系统栏上方，所以只按净高度挪。
    var navBarHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val systemNavBarInsetPx = WindowInsets.navigationBars.getBottom(density)
    val bottomBarCollapseOffset: () -> Float = {
        navBarTranslationY * (navBarHeightPx - systemNavBarInsetPx).coerceAtLeast(0)
    }

    // 仅在需要避让软键盘（非滚动收起型底栏，或标准版首页顶栏搜索展开时）才订阅 IME 高度，
    // 并用 derivedStateOf 折叠为布尔值，避免软键盘动画期间每帧（60-120fps）触发根级全树重组。
    // 参考 COUI-Kit DemoApp：首页搜索期间键盘弹出时隐藏底栏，键盘收起时原位回弹。
    val homeSearchActive = isTopLevel && navigationState.topLevel == ScreenKey.Home && isHomeSearching
    val showTabBar = if (!isTopLevel) {
        false
    } else if (!tabBar.collapsesOnScroll || homeSearchActive) {
        val imeInsets = WindowInsets.ime
        val keyboardVisible by remember(density, systemNavBarInsetPx) {
            derivedStateOf { imeInsets.getBottom(density) > systemNavBarInsetPx }
        }
        !keyboardVisible
    } else {
        true
    }
    // 底栏高度按实际测量值算，不跟着底栏显隐清零：各页签根页的列表底部留白（LocalBottomBarHeight）
    // 都按这个高度预留；进子页时底栏收起隐藏，如果这时把高度改成 0，还留在转场里的根页会在同一帧
    // 变矮一截，滚动位置被夹紧、内容整体跳动（滑到底再点子页最明显），返回后位置也对不上。
    val tabBarContentHeight = if (navBarHeightPx == 0) {
        tabBar.initialContentHeight
    } else with(density) { (navBarHeightPx - systemNavBarInsetPx).coerceAtLeast(0).toDp() }
    val onSelectTab: (ScreenKey) -> Unit = { key ->
        if (key == ScreenKey.RoutePlan && privacyConsent != true) {
            showAmapPrivacyDialog = true
        } else {
            if (isHomeSearching) isHomeSearching = false
            navigator.selectTab(key)
        }
    }

    // 底栏右侧圆形浮动操作按钮（Demo 底栏 rightAction 同款）：
    // 首页是「乘车码」（「设置」里可关掉），定时页是「新建定时」。
    // 切到没有按钮的页签（路线 / 设置）时不传 null，而是保留配置只把 visible 置 false：
    // COUI NavigationBar 才会把按钮柔和地融进底栏；切回有按钮的页签再从底栏融出。
    // 注意：首页 uiState 的收集放在 bottomBar 的 composable lambda 里（见下），
    // 否则首页每次轮询刷新都会让整个根布局（含 NavDisplay 和所有页面）跟着重组。
    val remindersAddRequest = remember { mutableStateOf(false) }
    val currentOpenSecondaryPage by rememberUpdatedState(onOpenSecondaryPage)
    // 开启系统原生预测性返回时，非弹层的二级子页通过独立 SecondaryActivity 压栈，
    // 由 ColorOS / Android 原生处理预测性返回手势转场；关闭或不支持时回落单 Activity NavDisplay。
    val entryNavigator: TrackrNavigator = remember(navigator) {
        object : TrackrNavigator {
            override fun open(key: ScreenKey) {
                val openSecondary = currentOpenSecondaryPage
                if (openSecondary != null && key !is OverlayKey && !TopLevel.isTopLevel(key)) {
                    openSecondary(key)
                } else {
                    navigator.open(key)
                }
            }

            override fun popChildPage() = navigator.popChildPage()

            override fun dismiss(key: ScreenKey) = navigator.dismiss(key)

            override fun showInTab(tab: ScreenKey, key: ScreenKey) {
                val openSecondary = currentOpenSecondaryPage
                if (openSecondary != null && key !is OverlayKey && !TopLevel.isTopLevel(key)) {
                    navigator.selectTab(tab)
                    openSecondary(key)
                } else {
                    navigator.showInTab(tab, key)
                }
            }
        }
    }
    val navEntryProvider = remember(entryNavigator) {
        entryProvider {
            standardBusHomeEntry(
                navigator = entryNavigator,
                isSearching = { isHomeSearching },
                onSearchingChange = { isHomeSearching = it },
            )
            routeEntries(entryNavigator)
            searchEntries(entryNavigator)
            lineEntries(entryNavigator)
            stopEntries(entryNavigator)
            meEntries(entryNavigator)
            favoritesEntries(entryNavigator)
        }
    }

    CompositionLocalProvider(
        LocalBottomBarCollapseOffset provides bottomBarCollapseOffset,
        LocalBottomBarHeight provides tabBarContentHeight,
        LocalBottomBarRevealer provides revealBottomBar,
        LocalRemindersAddRequest provides remindersAddRequest,
    ) {
        Scaffold(
            modifier = Modifier.nestedScroll(nestedScrollConnection),
            contentWindowInsets = WindowInsets(0.dp),
            bottomBar = {
                // 只订阅底栏真正依赖的两个开关布尔值，避免首页 3 秒轮询刷新把整个底栏拖着重组
                val tabBarFlagsFlow = remember(homeViewModel) {
                    homeViewModel.uiState
                        .map { it.showBottomSearchButton to it.showTransitCodeButton }
                        .distinctUntilChanged()
                }
                val initialFlags = remember(homeViewModel) {
                    val v = homeViewModel.uiState.value
                    v.showBottomSearchButton to v.showTransitCodeButton
                }
                val tabBarFlags by tabBarFlagsFlow.collectAsStateWithLifecycle(
                    initialValue = initialFlags
                )
                val showBottomSearchButton = tabBarFlags.first
                val showTransitCodeButton = tabBarFlags.second
                val openHomeSearch = remember { { isHomeSearching = true } }
                val openTransitCode = remember(homeViewModel) {
                    { homeViewModel.onEvent(BusHomeEvent.TransitCodeClicked) }
                }
                val openAddReminder = remember(remindersAddRequest) {
                    { remindersAddRequest.value = true }
                }
                val searchIcon = CouiIcons.Outlined.Search
                val addIcon = CouiIcons.Filled.Add
                val leftVisible = showBottomSearchButton && navigationState.topLevel == ScreenKey.Home && !isHomeSearching
                // 底栏左侧无色透明玻璃搜索融球：由设置开关控制，仅在首页且未展开搜索时融出，切页签、展开搜索或关闭开关时柔和融入底栏
                val leftAction = remember(searchIcon, leftVisible, openHomeSearch) {
                    AppTabBarAction(
                        icon = searchIcon,
                        contentDescription = "搜索",
                        onClick = openHomeSearch,
                        visible = leftVisible,
                    )
                }
                val rightAction: AppTabBarAction = remember(
                    navigationState.topLevel,
                    showTransitCodeButton,
                    openTransitCode,
                    openAddReminder,
                    addIcon,
                ) {
                    when (navigationState.topLevel) {
                        ScreenKey.Home -> AppTabBarAction(
                            icon = TrackrIcons.Qr,
                            contentDescription = "乘车码",
                            onClick = openTransitCode,
                            visible = showTransitCodeButton,
                        )
                        ScreenKey.Reminders -> AppTabBarAction(
                            icon = addIcon,
                            contentDescription = "新建定时",
                            onClick = openAddReminder,
                            visible = true,
                        )
                        // 路线 / 设置没有右侧动作：占位配置，visible=false 时 COUI 只把它收起、不绘制也不响应点击
                        else -> AppTabBarAction(
                            icon = TrackrIcons.Qr,
                            contentDescription = "",
                            onClick = {},
                            visible = false,
                        )
                    }
                }
                val bar: @Composable () -> Unit = {
                    tabBar.Content(
                        tabs = visibleTabs,
                        selected = navigationState.topLevel,
                        onSelect = onSelectTab,
                        modifier = Modifier.onSizeChanged { navBarHeightPx = it.height },
                        leftAction = leftAction,
                        rightAction = rightAction,
                    )
                }
                if (tabBar.collapsesOnScroll) {
                    AnimatedVisibility(
                        visible = showTabBar,
                        enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(280)) + fadeIn(tween(200)),
                        exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(280)) + fadeOut(tween(200)),
                        modifier = Modifier.graphicsLayer { translationY = navBarTranslationY * size.height },
                    ) { bar() }
                } else if (showTabBar) {
                    // 原生视图不套 Compose 图层位移动画，避免点击区域和原生视图位置不同步。
                    bar()
                }
            }
        ) { _ ->
            PredictiveBackNavDisplay(
                // 只显示当前页签的栈（和第 16 步之前一样）：非首页页签根页按返回交给系统，切页签走横向滑动
                entries = navigationState.toDecoratedEntries(startUnderneath = true, entryProvider = navEntryProvider),
                preset = CouiBackPreset.CHATGPT,
                onBack = { navigator.back() },
                modifier = Modifier.fillMaxSize(),
                // 弹层型目的地（§3.7）：entry 带 BottomSheetSceneStrategy.bottomSheet() 就叠在上一页上；其余照常单页
                sceneStrategies = remember { listOf(BottomSheetSceneStrategy<NavKey>()) },
            )
        }
    }

    if (showAmapPrivacyDialog && hasMapKey && privacyConsent != true) {
        AlertDialog(
            onDismissRequest = { showAmapPrivacyDialog = false },
            title = { Text("高德地图隐私说明") },
            text = {
                Text("路线规划会使用高德地图与公交服务获取地图、地点提示和公交路线。相关请求会包含你输入的地点及必要的位置信息，请阅读并同意高德隐私政策后继续。")
            },
            confirmButton = {
                TextButton(onClick = {
                    amapKeys.setPrivacyConsent(true)
                    showAmapPrivacyDialog = false
                    onAmapPrivacyAccepted()
                    navigator.selectTab(ScreenKey.RoutePlan)
                }) { Text("同意并继续") }
            },
            dismissButton = {
                TextButton(onClick = { showAmapPrivacyDialog = false }) { Text("暂不使用") }
            }
        )
    }
}

/** 底栏文字：公交 / 路线 / 定时 / 设置（Key 名 Home / More 暂不改） */
internal fun bottomTabLabel(key: ScreenKey): String = when (key) {
    ScreenKey.Home -> "公交"
    ScreenKey.RoutePlan -> "路线"
    ScreenKey.Reminders -> "定时"
    ScreenKey.More -> "设置"
    else -> error("$key 不是顶层页签")
}
