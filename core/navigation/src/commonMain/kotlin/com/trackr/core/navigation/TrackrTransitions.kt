package com.trackr.core.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay

/**
 * 页面转场。两种滑动，都是整页横滑：
 *
 * - **页签之间切换**（点底栏）：像翻页一样整屏滑动，**方向跟着底栏页签的左右顺序**——
 *   点右边那个页签，新页从右边推进来、旧页向左推出；点左边那个就反过来。
 *   两页各走满一屏，是「换了一页」，不是「又叠了一页」。
 * - **页签内进栈 / 出栈**（点进线路详情、返回）：也横滑，方向按进出栈，符合「往里走 / 退出来」。
 *
 * 页签方向靠 [tabSlideDirection] 算：拿两边在 [TopLevel.tabs] 里的下标比大小。
 * 注意即使「路线」因为没高德 Key 被隐藏，它在 tabs 里的位置也没变，
 * 剩下几块的相对顺序不受影响，所以方向上不会错。
 *
 * 判断依据是每一侧 `Scene.entries` 的**最后一条**的 key（`contentKey`）：
 * 那是这一侧当前露在最上面的页面。两个 key 都在 [TopLevel.tabs] 里，就是页签之间在切。
 * （`startUnderneath = true` 时首页那条栈底下还压着起始页，所以取最后一条而不是第一条。）
 */
object TrackrTransitions {

    private const val SLIDE_MILLIS = 320
    private val slideEasing = FastOutSlowInEasing

    val push: AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
        val from = topKeyOf(initialState)
        val to = topKeyOf(targetState)
        if (isTabSwitchBetween(from, to)) tabSlide(from!!, to!!) else pushSlide()
    }

    val pop: AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
        val from = topKeyOf(initialState)
        val to = topKeyOf(targetState)
        if (isTabSwitchBetween(from, to)) tabSlide(from!!, to!!) else popSlide()
    }

    val predictivePop: AnimatedContentTransitionScope<Scene<NavKey>>.(Int) -> ContentTransform = { _ ->
        val from = topKeyOf(initialState)
        val to = topKeyOf(targetState)
        if (isTabSwitchBetween(from, to)) tabSlide(from!!, to!!) else popSlide()
    }

    /**
     * 供顶层页签（`Home / RoutePlan / Reminders / More`）挂在 `NavEntry.metadata` 上，
     * 让 `PredictiveBackNavDisplay` 在底栏页签互切时按左右顺序整页横滑；
     * 进出二级子页时返回 `null`，交回 `PredictiveBackNavDisplay` 的默认预测性返回转场。
     */
    val tabMetadata: Map<String, Any> =
        NavDisplay.transitionSpec {
            val from = topKeyOf(initialState)
            val to = topKeyOf(targetState)
            if (isTabSwitchBetween(from, to)) tabSlide(from!!, to!!) else null
        } + NavDisplay.popTransitionSpec {
            val from = topKeyOf(initialState)
            val to = topKeyOf(targetState)
            if (isTabSwitchBetween(from, to)) tabSlide(from!!, to!!) else null
        }

    /**
     * 从 [from] 到 [to] 是不是「页签之间切换」。
     *
     * 两边都得是顶层页签才算，且不能是同一个（同 Key 不会触发转场，写全是为了让纯函数好测）。
     * 只要有一边是子页（线路详情、路线详情、编辑页…），就按栈内跳转处理。
     */
    internal fun isTabSwitchBetween(from: ScreenKey?, to: ScreenKey?): Boolean =
        from != null && to != null && from != to && from in TopLevel.tabs && to in TopLevel.tabs

    /**
     * 页签切换的滑动方向：**+1 = 新页从右边进来**（点的是靠右的页签），
     * **-1 = 新页从左边进来**（点的是靠左的页签），0 = 不是页签切换 / 取不到。
     */
    internal fun tabSlideDirection(from: ScreenKey?, to: ScreenKey?): Int {
        if (!isTabSwitchBetween(from, to)) return 0
        val fromIndex = TopLevel.tabs.indexOf(from)
        val toIndex = TopLevel.tabs.indexOf(to)
        return when {
            toIndex > fromIndex -> 1
            toIndex < fromIndex -> -1
            else -> 0
        }
    }

    /**
     * 这一侧当前露在最上面的那个 Key；认不出来就是 null。
     *
     * 注意 `contentKey` **不是** NavKey，而是字符串 `"$key:${key::class}"`
     * （实测：`"Home:class com.trackr.core.navigation.ScreenKey$Home"`）。
     * 所以只能用开头的 Key 名去比对 [TopLevel.tabs] 里的对象；
     * 早先写的 `contentKey as? NavKey` 永远拿到 null，页签判断根本没生效过。
     *
     * 子页的 Key 都有参数（`LineDetail:...` / `ReminderEdit:...`），名字也不在 tabs 里，
     * 对不上就返回 null，那一路按栈内跳转走滑动，是想要的保守行为。
     */
    private fun topKeyOf(scene: Scene<*>): ScreenKey? {
        val contentKey = scene.entries.lastOrNull()?.contentKey as? String ?: return null
        val name = contentKey.substringBefore(':')
        return TopLevel.tabs.firstOrNull { it.toString() == name }
    }

    /**
     * 页签切换：整页横滑换页。
     *
     * 两页都走满一屏、同一个时长同一条曲线，所以两页是「贴在一起平移」的，
     * 中间不会露出背景，也不会一快一慢错开。不加淡入淡出：翻页时两页都该是不透明的。
     */
    private fun tabSlide(from: ScreenKey, to: ScreenKey): ContentTransform {
        val spec = tween<IntOffset>(SLIDE_MILLIS, easing = slideEasing)
        // 往右翻：新页从右侧进来（+width），旧页向左侧退出（-width）；往左翻反过来
        val sign = if (tabSlideDirection(from, to) >= 0) 1 else -1
        return slideInHorizontally(animationSpec = spec) { fullWidth -> sign * fullWidth } togetherWith
            slideOutHorizontally(animationSpec = spec) { fullWidth -> -sign * fullWidth }
    }

    private fun pushSlide(): ContentTransform {
        val spec = tween<IntOffset>(SLIDE_MILLIS, easing = slideEasing)
        return (slideInHorizontally(animationSpec = spec) { it } +
            fadeIn(animationSpec = tween(SLIDE_MILLIS, easing = slideEasing))) togetherWith
            (slideOutHorizontally(animationSpec = spec) { -it / 3 } +
                fadeOut(animationSpec = tween(SLIDE_MILLIS, easing = slideEasing)))
    }

    private fun popSlide(): ContentTransform {
        val spec = tween<IntOffset>(SLIDE_MILLIS, easing = slideEasing)
        return (slideInHorizontally(animationSpec = spec) { -it / 3 } +
            fadeIn(animationSpec = tween(SLIDE_MILLIS, easing = slideEasing))) togetherWith
            (slideOutHorizontally(animationSpec = spec) { it } +
                fadeOut(animationSpec = tween(SLIDE_MILLIS, easing = slideEasing)))
    }
}
