package com.trackr.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.result.rememberResultEventBus
import androidx.navigation3.runtime.result.rememberResultEventBusNavEntryDecorator
import com.itos.coui.menu.ProvideCouiMenuBackdrop
import com.itos.coui.navigation3.CouiBackPreset
import com.itos.coui.navigation3.PredictiveBackNavDisplay
import com.itos.coui.theme.CouiTheme
import com.trackr.core.designsystem.theme.TrackrTheme
import com.trackr.core.model.UiMode
import com.trackr.core.navigation.ElderRoutes
import com.trackr.core.navigation.OverlayKey
import com.trackr.core.navigation.ScreenKey
import com.trackr.core.navigation.TrackrNavigator
import com.trackr.core.navigation.rememberSinglePageBackStack
import com.trackr.core.navigation.scene.BottomSheetSceneStrategy
import com.trackr.feature.bus.busEntries
import com.trackr.feature.bus.elder.ElderArrivalAlertHost
import com.trackr.feature.bus.elderBusEntries
import com.trackr.feature.favorites.favoritesEntries
import com.trackr.feature.line.elderLineEntries
import com.trackr.feature.line.lineEntries
import com.trackr.feature.me.meEntries
import com.trackr.feature.route.routeEntries
import com.trackr.feature.search.elderSearchEntries
import com.trackr.feature.search.searchEntries
import com.trackr.feature.stop.elderStopEntries
import com.trackr.feature.stop.stopEntries
import com.trackr.ui.components.message.HostMessage
import com.trackr.ui.components.message.UserMessageHost
import com.trackr.ui.navigation.LocalAppViewModelStoreOwner
import org.koin.compose.viewmodel.koinViewModel

/**
 * 二级 Activity 根 Composable（对齐 SoftwareUpdate / COUI-Kit Demo 的 DemoSecondaryActivity）：
 * 承载单个非弹层二级页面 [initialKey]，当其上方没有 [OverlayKey] 弹层时关闭容器级返回拦截
 * （`backHandlerEnabled = stack.size > 1`），把边缘侧滑完全交给 ColorOS / Android 系统原生执行预测性返回。
 */
@Composable
fun TrackrSecondaryRoot(
    initialKey: ScreenKey,
    onOpenSecondaryPage: (ScreenKey) -> Unit,
    onFinish: () -> Unit,
) {
    val shellViewModel = koinViewModel<AppShellViewModel>()
    val shell by shellViewModel.shell.collectAsStateWithLifecycle()
    val isElder = shell.uiMode == UiMode.Elder
    val currentOpenPage by rememberUpdatedState(onOpenSecondaryPage)
    val currentFinish by rememberUpdatedState(onFinish)
    val currentIsElder by rememberUpdatedState(isElder)

    TrackrTheme(uiMode = shell.uiMode, themeMode = shell.themeMode, themeColors = shell.themeColors) {
        // 与 TrackrRoot / COUI-Kit DemoHostActivity 对齐：日常滚动关闭整窗离屏，弹层打开时由 RetainWhileComposed 自动恢复
        ProvideCouiMenuBackdrop(isolateContent = false) { windowSource ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CouiTheme.colorScheme.background)
                    .then(windowSource)
            ) {
                val appViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current) {
                    "TrackrSecondaryRoot 要放在有 ViewModelStoreOwner 的地方（如 Activity）"
                }
                CompositionLocalProvider(LocalAppViewModelStoreOwner provides appViewModelStoreOwner) {
                    // 同步状态栏 / 导航栏明暗与 edge-to-edge；二级页不需要重复创建地图会话
                    PlatformHost(enabled = false) {
                        val stack = rememberSinglePageBackStack(initialKey)
                        var unsupportedNotice by remember { mutableStateOf(false) }

                        val navigator: TrackrNavigator = remember(stack) {
                            object : TrackrNavigator {
                                override fun open(key: ScreenKey) {
                                    if (key is OverlayKey) {
                                        if (stack.lastOrNull() != key) stack.add(key)
                                        return
                                    }
                                    if (currentIsElder && !ElderRoutes.isSupported(key)) {
                                        unsupportedNotice = true
                                        return
                                    }
                                    if (key == ScreenKey.Home) {
                                        currentFinish()
                                        return
                                    }
                                    currentOpenPage(key)
                                }

                                override fun popChildPage() {
                                    if (stack.size > 1) {
                                        stack.removeLastOrNull()
                                    } else {
                                        currentFinish()
                                    }
                                }

                                override fun dismiss(key: ScreenKey) {
                                    val index = stack.lastIndexOf(key)
                                    if (index > 0) stack.removeAt(index)
                                }

                                override fun showInTab(tab: ScreenKey, key: ScreenKey) {
                                    open(key)
                                }
                            }
                        }

                        val resultEventBus = rememberResultEventBus()
                        val navEntryProvider = remember(navigator, isElder) {
                            entryProvider {
                                if (isElder) {
                                    elderBusEntries(navigator)
                                    elderSearchEntries(navigator)
                                    elderLineEntries(navigator)
                                    elderStopEntries(navigator)
                                    routeEntries(navigator)
                                    meEntries(navigator)
                                } else {
                                    busEntries(navigator)
                                    routeEntries(navigator)
                                    searchEntries(navigator)
                                    lineEntries(navigator)
                                    stopEntries(navigator)
                                    meEntries(navigator)
                                    favoritesEntries(navigator)
                                }
                            }
                        }
                        val entries = rememberDecoratedNavEntries(
                            backStack = stack,
                            entryDecorators = listOf(
                                rememberSaveableStateHolderNavEntryDecorator(),
                                rememberViewModelStoreNavEntryDecorator(),
                                rememberResultEventBusNavEntryDecorator(resultEventBus),
                            ),
                            entryProvider = navEntryProvider,
                        )

                        Box(modifier = Modifier.fillMaxSize()) {
                            PredictiveBackNavDisplay(
                                entries = entries,
                                preset = CouiBackPreset.CHATGPT,
                                // 仅在叠加 OverlayKey 弹层时拦截返回；单页状态交给 ROM 原生预测性返回
                                backHandlerEnabled = stack.size > 1,
                                onBack = {
                                    if (stack.size > 1) {
                                        stack.removeLastOrNull()
                                    } else {
                                        currentFinish()
                                    }
                                },
                                modifier = Modifier.fillMaxSize(),
                                sceneStrategies = remember { listOf(BottomSheetSceneStrategy<NavKey>()) },
                            )
                            if (isElder) {
                                ElderArrivalAlertHost()
                            }
                        }

                        UserMessageHost(
                            message = if (unsupportedNotice) {
                                HostMessage(key = ELDER_UNSUPPORTED_NOTICE, text = ELDER_UNSUPPORTED_NOTICE)
                            } else {
                                null
                            },
                            onResult = { _, _ -> unsupportedNotice = false },
                            persistent = true,
                        )
                    }
                }
            }
        }
    }
}
