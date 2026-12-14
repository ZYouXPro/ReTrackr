package com.trackr.ui.bottombar

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

/** 应用底栏的实际内容高度，不包含系统安全区；没有底栏（详情页、长辈版）时为 0。 */
val LocalBottomBarHeight = staticCompositionLocalOf { 0.dp }

/**
 * 底栏（页签）收起时，页面底部贴着它的悬浮元素要跟着往下挪的距离（px）。
 *
 * 由应用根布局提供：0 = 底栏完全显示；正数 = 底栏已经滑下去多少，页面里贴底的按钮跟着挪多少。
 * 页面在布局阶段读这个值（`Modifier.offset { }`），底栏动画时不用重组也能逐帧跟上。
 */
val LocalBottomBarCollapseOffset = staticCompositionLocalOf<() -> Float> { { 0f } }

/**
 * 请求底栏重新显示出来（滚回顶部那一类「用户想看到底栏」的动作）。
 *
 * 底栏的显隐原本只由滚动手势驱动（根布局的 nestedScroll：往上推藏起来、往下拉显示出来）。
 * 但有些交互不是滚动、却同样意味着「不再浏览长内容了」——比如把底部面板往上拖、或者把它收起来。
 * 这些地方调用它，底栏才会跟着回来；没有底栏（详情页、长辈版）时是个空操作。
 */
val LocalBottomBarRevealer = staticCompositionLocalOf<() -> Unit> { {} }
