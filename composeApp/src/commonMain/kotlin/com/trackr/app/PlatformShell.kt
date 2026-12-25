package com.trackr.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.trackr.core.navigation.Navigator
import com.trackr.core.navigation.ScreenKey

/** 包在 NavDisplay 外面的平台部分。Android：Activity 级的高德地图会话（切页签不销毁地图，§3.4） */
@Composable
internal expect fun PlatformHost(enabled: Boolean, content: @Composable () -> Unit)

/**
 * 首次打开时的定位 / 通知权限说明与申请。Android：先弹说明再申请定位和通知；
 * 首次打开时的定位 / 通知权限说明与申请。Android：先弹说明再申请定位和通知。
 * 说明对话框和系统权限弹窗都关掉后才组合 [afterOnboarding]，后面的对话框（字号提示）不会叠在它们上面。
 */
@Composable
internal expect fun PermissionOnboarding(afterOnboarding: @Composable () -> Unit)

/** 底栏未选中图标（Lucide Icons / COUI Icons） */
@Composable
internal expect fun bottomTabIcon(key: ScreenKey): ImageVector

/** 底栏选中图标（COUI 配对页签提供 Filled 样式，其余与未选中一致） */
@Composable
internal expect fun bottomTabSelectedIcon(key: ScreenKey): ImageVector

