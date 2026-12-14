package com.trackr.core.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene

/**
 * 页面转场。分两种，因为这两件事在用户的感觉里不是一回事：
 *
 * - **页签之间切换**（底栏点另一个页签）：淡入淡出。它们不是「进去 / 出来」的关系，
 *   而是并排的几块地方，谁也没有从哪边推过来。用横向滑动会让人以为自己在翻页，
 *   而且四个页签的顺序和滑动方向对不上（从「定时」点「设置」和点「首页」方向该相反才对，
 *   可页签不是线性的）。所以这里不加方向感，只做淡入淡出 + 极轻微的缩放。
 * - **页签内进栈 / 出栈**（点进线路详情、返回）：仍然横向滑动。这是真的「往里走 / 退出来」，
 *   方向有含义，滑动是恰当的表达。
 *
 * 判断依据是每一侧 `Scene.entries` 的**最后一条**的 key（`contentKey`）：
 * 那是这一侧当前露在最上面的页面。两个 key 都在 [TopLevel.tabs] 里，就是页签之间在切。
 * （`startUnderneath = true` 时首页那条栈底下还压着起始页，所以取最后一条而不是第一条。）
 *
 * 注：之前这里试图用 `Scene.key` 判断，但它是字符串 `"$key:${key::class}"`，
 * `initialState.key is ScreenKey.Home` 永远为假，那段判断从来没生效过——页签切换一直是滑动。
 */
object TrackrTransitions {

    private const val SLIDE_MILLIS = 300
    private const val FADE_MILLIS = 220

    val push: AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
        if (isTabSwitch()) tabFade() else pushSlide()
    }

    val pop: AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
        if (isTabSwitch()) tabFade() else popSlide()
    }

    val predictivePop: AnimatedContentTransitionScope<Scene<NavKey>>.(Int) -> ContentTransform = { _ ->
        if (isTabSwitch()) tabFade() else popSlide()
    }

    internal fun AnimatedContentTransitionScope<Scene<NavKey>>.isTabSwitch(): Boolean =
        isTabSwitchBetween(topKeyOf(initialState), topKeyOf(targetState))

    /**
     * 从 [from] 到 [to] 是不是「页签之间切换」。
     *
     * 两边都得是顶层页签才算，且不能是同一个（同 Key 不会触发转场，写全是为了让纯函数好测）。
     * 只要有一边是子页（线路详情、路线详情、编辑页…），就按栈内跳转走滑动。
     */
    internal fun isTabSwitchBetween(from: ScreenKey?, to: ScreenKey?): Boolean =
        from != null && to != null && from != to && from in TopLevel.tabs && to in TopLevel.tabs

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
    private fun topKeyOf(scene: Scene<NavKey>): ScreenKey? {
        val contentKey = scene.entries.lastOrNull()?.contentKey as? String ?: return null
        val name = contentKey.substringBefore(':')
        return TopLevel.tabs.firstOrNull { it.toString() == name }
    }

    /** 页签切换：淡入淡出，叠一点点放大 / 缩小，避免纯淡入看着发闷 */
    private fun tabFade(): ContentTransform =
        (fadeIn(animationSpec = tween(FADE_MILLIS)) +
            scaleIn(initialScale = 0.98f, animationSpec = tween(FADE_MILLIS))) togetherWith
            (fadeOut(animationSpec = tween(FADE_MILLIS)) +
                scaleOut(targetScale = 0.98f, animationSpec = tween(FADE_MILLIS)))

    private fun pushSlide(): ContentTransform =
        (slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(SLIDE_MILLIS)) +
            fadeIn(animationSpec = tween(SLIDE_MILLIS))) togetherWith
            (slideOutHorizontally(targetOffsetX = { -it / 3 }, animationSpec = tween(SLIDE_MILLIS)) +
                fadeOut(animationSpec = tween(SLIDE_MILLIS)))

    private fun popSlide(): ContentTransform =
        (slideInHorizontally(initialOffsetX = { -it / 3 }, animationSpec = tween(SLIDE_MILLIS)) +
            fadeIn(animationSpec = tween(SLIDE_MILLIS))) togetherWith
            (slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(SLIDE_MILLIS)) +
                fadeOut(animationSpec = tween(SLIDE_MILLIS)))
}
