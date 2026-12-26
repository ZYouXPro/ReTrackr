package com.trackr.core.designsystem.coui

import android.content.res.Configuration
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.motion.couiPressMotion
import com.itos.coui.motion.couiTouchMotion
import com.itos.coui.motion.rememberCouiPressMotion
import com.itos.coui.motion.rememberCouiTouchMotion
import com.itos.coui.search.CouiSearchBarDefaults
import com.itos.coui.search.CouiSearchBarState
import com.itos.coui.search.SearchBar
import com.itos.coui.search.rememberCouiSearchBarState
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.rememberCouiTextStyle
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.CollapsingTopAppBar
import com.itos.coui.topappbar.CouiCollapsingAppBarDefaults
import com.itos.coui.topappbar.CouiCollapsingAppBarState
import com.itos.coui.topappbar.CouiTopAppBarDefaults
import com.trackr.core.designsystem.resources.Res
import com.trackr.core.designsystem.resources.ic_close
import com.trackr.core.designsystem.resources.ic_search
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.vectorResource
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * COUI-Kit 大标题折叠 + 常驻悬浮搜索栏的统一状态包装：
 * - 真机 / 模拟器：直接持有原厂 [CouiCollapsingAppBarState] 与 [CouiSearchBarState]；
 * - Robolectric 主机测试：走轻量无着色器状态，避免本地图形后端编译 AGSL / CouiFloatingRenderer 报错。
 */
@Stable
class CouiCollapsingSearchState internal constructor(
    internal val header: CouiCollapsingAppBarState?,
    internal val search: CouiSearchBarState?,
    internal val fallbackScrollState: ScrollableState?,
    initialExpanded: Boolean,
) {
    internal var fallbackExpanded by mutableStateOf(initialExpanded)

    val nestedScrollConnection: NestedScrollConnection
        get() = header?.nestedScrollConnection ?: EmptyNestedScrollConnection

    val collapsedFraction: Float
        get() = header?.collapsedFraction
            ?: if (fallbackExpanded || fallbackScrollState?.canScrollBackward == true) 1f else 0f

    val active: Boolean
        get() = search?.active ?: fallbackExpanded

    val contentAlpha: Float
        get() = search?.contentAlpha ?: if (fallbackExpanded) 0f else 1f

    val resultsAlpha: Float
        get() = search?.resultsAlpha ?: if (fallbackExpanded) 1f else 0f

    fun contentPadding(padding: PaddingValues, density: Density): PaddingValues =
        header?.contentPadding(padding, density) ?: padding
}

private object EmptyNestedScrollConnection : NestedScrollConnection

@Composable
fun rememberCouiCollapsingSearchState(
    scrollState: ScrollableState,
    expanded: Boolean,
): CouiCollapsingSearchState {
    if (CouiRuntime.isRobolectric) {
        val state = remember(scrollState) {
            CouiCollapsingSearchState(
                header = null,
                search = null,
                fallbackScrollState = scrollState,
                initialExpanded = expanded,
            )
        }
        SideEffect { state.fallbackExpanded = expanded }
        return state
    }
    val behavior = CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior(scrollState)
    val searchState = rememberCouiSearchBarState(expanded)
    return remember(behavior.state, searchState) {
        CouiCollapsingSearchState(
            header = behavior.state,
            search = searchState,
            fallbackScrollState = null,
            initialExpanded = expanded,
        )
    }
}

/**
 * COUI-Kit Demo 首页同款「大标题折叠 + 常驻悬浮玻璃搜索栏」顶栏：
 * - 真机 / 模拟器：100% 复用原厂 [CollapsingTopAppBar] + [SearchBar]，并在大标题上叠加可点击热区与下拉小圆钮（随大标题折叠/搜索展开同步淡出），既保留原生弹簧、渐进模糊与双胶囊分裂动画，又支持点击城市名切换城市；
 * - Robolectric 主机测试：提供同布局、同语义、无着色器的纯 Compose 替代顶栏。
 */
@Composable
fun CouiCollapsingSearchTopAppBar(
    state: CouiCollapsingSearchState,
    title: String,
    query: String,
    onQueryChange: (String) -> Unit,
    onExpandedChange: (Boolean) -> Unit,
    placeholder: String,
    cancelText: String,
    clearDescription: String,
    modifier: Modifier = Modifier,
    onSearch: () -> Unit = {},
    onTitleClick: (() -> Unit)? = null,
    titleActive: Boolean = false,
    titleTag: String? = null,
    titleActionDescription: String? = null,
    searchTag: String? = null,
) {
    if (CouiRuntime.isRobolectric || state.header == null || state.search == null) {
        RobolectricCollapsingSearchTopAppBar(
            expanded = state.active,
            collapsed = state.collapsedFraction > 0.5f,
            title = title,
            query = query,
            onQueryChange = onQueryChange,
            onExpandedChange = onExpandedChange,
            onSearch = onSearch,
            placeholder = placeholder,
            cancelText = cancelText,
            clearDescription = clearDescription,
            onTitleClick = onTitleClick,
            titleTag = titleTag,
            titleActionDescription = titleActionDescription,
            searchTag = searchTag,
            modifier = modifier,
        )
        return
    }

    val dark = CouiTheme.isDark
    val pageColors = CouiPageDefaults.themeColors(dark)
    val header = state.header
    val search = state.search

    Box(modifier = modifier.fillMaxWidth()) {
        CollapsingTopAppBar(
            state = header,
            searchState = search,
            // 可点击大标题由下方 CityTitleOverlay 与 COUI 选择指示箭头一体化绘制，
            // 与原厂布局公式像素对齐，避免双层叠放导致的垂直错位、滚动漂移与按压灰罩。
            title = if (onTitleClick != null) "" else title,
            color = pageColors.title,
            backgroundColor = pageColors.background,
            dark = dark,
        ) {
            SearchBar(
                modifier = if (searchTag != null) Modifier.testTag(searchTag) else Modifier,
                state = search,
                query = query,
                onQueryChange = onQueryChange,
                onExpandedChange = onExpandedChange,
                onSearch = onSearch,
                placeholder = placeholder,
                cancelText = cancelText,
                clearDescription = clearDescription,
                dark = dark,
                shadowProgress = header.collapsedFraction,
            )
        }

        if (onTitleClick != null) {
            CityTitleOverlay(
                title = title,
                active = titleActive,
                header = header,
                search = search,
                dark = dark,
                titleColor = pageColors.title,
                onClick = onTitleClick,
                titleTag = titleTag,
                actionDescription = titleActionDescription,
            )
        }
    }
}

private const val COUI_TITLE_HAPTIC = 302

/**
 * 与原厂 [CollapsingTopAppBar] 像素对齐的可点击城市大标题：
 * - 将城市名与 COUI 原生选择器双箭头（`coui_pop_up_next` 14×24 几何）一体化排版，完整复刻原厂基线、折叠插值与搜索上移；
 * - 按压与拖动接入 COUI 原厂 [rememberCouiTouchMotion] + [rememberCouiPressMotion]（弹性缩放 + 跟手橡皮筋拉伸 + 302 轻触感）；
 * - 上下双箭头不做旋转，改为按压蓄力聚拢、展开张开高亮、关闭错拍收拢、拖拽跟手微差，以及切换城市时的错拍弹性波浪确认。
 */
@Composable
private fun BoxScope.CityTitleOverlay(
    title: String,
    active: Boolean,
    header: CouiCollapsingAppBarState,
    search: CouiSearchBarState,
    dark: Boolean,
    titleColor: Color,
    onClick: () -> Unit,
    titleTag: String?,
    actionDescription: String?,
) {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val configuration = LocalConfiguration.current
    val view = LocalView.current
    val baseTitleStyle = rememberCouiTextStyle(CouiTextKind.HomeTitle)
    val titleStyle = remember(baseTitleStyle, configuration) {
        val adjustment = configuration.fontWeightAdjustment
        if (adjustment == Configuration.FONT_WEIGHT_ADJUSTMENT_UNDEFINED || adjustment == 0) {
            baseTitleStyle
        } else {
            val adjustedWeight = (700 + adjustment).coerceIn(1, 1000)
            val typeface = Typeface.create(
                Typeface.create("sans-serif-semibold", Typeface.NORMAL),
                adjustedWeight,
                false,
            )
            baseTitleStyle.copy(
                fontFamily = FontFamily(typeface),
                fontWeight = FontWeight(adjustedWeight),
            )
        }
    }
    val descent = remember(titleStyle, density) {
        Paint().apply {
            val weight = titleStyle.fontWeight?.weight ?: 700
            typeface = Typeface.create(
                Typeface.create("sans-serif-semibold", Typeface.NORMAL),
                weight,
                false,
            )
            textSize = with(density) { titleStyle.fontSize.toPx() }
        }.fontMetrics.descent
    }

    val titleHeight = with(density) { CouiCollapsingAppBarDefaults.titleHeight.roundToPx().toFloat() }
    val collapsedHeight = with(density) { CouiCollapsingAppBarDefaults.collapsedTitleHeight.roundToPx().toFloat() }
    val titleBottom = with(density) { CouiCollapsingAppBarDefaults.titleBottom.toPx().toInt().toFloat() }
    val start = with(density) { CouiCollapsingAppBarDefaults.titleStart.toPx().toInt().toFloat() }

    // 用 derivedStateOf 折叠高频动画进度为布尔值：滚动和搜索展开期间不再每帧重组整个标题子树，
    // 位置与缩放/透明度读取推迟到 Layout 放置和 graphicsLayer 绘制阶段执行。
    val interactive by remember(header, search, titleHeight, collapsedHeight) {
        derivedStateOf {
            val offset = (header.collapsedFraction * titleHeight).coerceIn(0f, titleHeight)
            val f = (offset / (titleHeight - collapsedHeight)).coerceIn(0f, 1f)
            val visibleAlpha = ((1f - f) * search.contentAlpha).coerceIn(0f, 1f)
            !search.active && visibleAlpha > 0.15f
        }
    }
    val shouldRender by remember(header, search, titleHeight, collapsedHeight) {
        derivedStateOf {
            val offset = (header.collapsedFraction * titleHeight).coerceIn(0f, titleHeight)
            val f = (offset / (titleHeight - collapsedHeight)).coerceIn(0f, 1f)
            val visibleAlpha = ((1f - f) * search.contentAlpha).coerceIn(0f, 1f)
            !search.active || visibleAlpha > 0.01f
        }
    }
    if (!interactive && !shouldRender) return

    // COUI 原生按压与跟手橡皮筋形变（与 TopAppBarButton / Button 同源物理引擎）。
    // 城市选择器打开时（active -> true）不保留 800ms 长尾的 pressMotion，避免反复触发跨窗口模糊；
    // 但也不直接瞬跳回 1f，而是由短促弹簧 titleReleaseScale 无缝接管释放回弹（约 160ms 收稳）。
    val source = remember { MutableInteractionSource() }
    val titleInteractive = interactive && !active
    val touchMotion = rememberCouiTouchMotion(titleInteractive)
    val pressMotion = if (active) null else rememberCouiPressMotion()
    val lastPressScale = remember { floatArrayOf(1f) }
    val titleReleaseScale = remember { Animatable(1f) }
    SideEffect {
        if (active) {
            touchMotion.reset()
        } else if (pressMotion != null) {
            lastPressScale[0] = pressMotion.scale.value
        }
    }

    val isPressed by source.collectIsPressedAsState()

    // 切换城市双箭头独立呼吸动画（无旋转，全在 Draw 阶段读取以保持 0 重组）：
    // - 按下蓄力：上下箭头向中心微聚 + 轻微横向挤压 + 暖起强调色；
    // - 面板展开（!wasActive -> active）：上下箭头以 26ms 错拍 + 初速度弹性张开并点亮强调色（不再 snapTo 瞬切卡死）；
    // - 面板收起（active -> false）：上下箭头错拍 28ms 弹簧收拢归位；
    // - 切换城市落地：上箭头先轻快上挑、42ms 后下箭头紧随呼应，配合标题垂直翻牌同步弹性落定。
    val topChevronOffset = remember { Animatable(if (active) -2.1f else 0f) }
    val bottomChevronOffset = remember { Animatable(if (active) 2.1f else 0f) }
    val arrowHighlight = remember { Animatable(if (active) 1f else 0f) }
    val cityFlash = remember { Animatable(0f) }
    var previousTitle by remember { mutableStateOf(title) }
    var wasActive by remember { mutableStateOf(active) }
    var wasPressed by remember { mutableStateOf(false) }

    LaunchedEffect(active, title) {
        val cityChanged = title != previousTitle
        if (cityChanged) previousTitle = title
        val openingToActive = !wasActive && active
        val closingFromActive = wasActive && !active
        wasActive = active

        when {
            openingToActive -> {
                val startScale = lastPressScale[0].coerceIn(0.85f, 1f)
                lastPressScale[0] = 1f
                if (startScale < 0.995f) {
                    launch {
                        titleReleaseScale.snapTo(startScale)
                        titleReleaseScale.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(dampingRatio = 0.62f, stiffness = 760f),
                        )
                    }
                }
                launch {
                    topChevronOffset.animateTo(
                        targetValue = -2.1f,
                        animationSpec = spring(dampingRatio = 0.48f, stiffness = 460f),
                        initialVelocity = -12f,
                    )
                }
                launch {
                    delay(26L)
                    bottomChevronOffset.animateTo(
                        targetValue = 2.1f,
                        animationSpec = spring(dampingRatio = 0.48f, stiffness = 460f),
                        initialVelocity = 12f,
                    )
                }
                launch {
                    arrowHighlight.animateTo(1f, animationSpec = tween(durationMillis = 180))
                }
            }
            active -> {
                topChevronOffset.snapTo(-2.1f)
                bottomChevronOffset.snapTo(2.1f)
                arrowHighlight.snapTo(1f)
            }
            cityChanged -> {
                launch {
                    arrowHighlight.animateTo(0f, animationSpec = tween(durationMillis = 220))
                }
                launch {
                    cityFlash.snapTo(1f)
                    cityFlash.animateTo(0f, animationSpec = tween(durationMillis = 520))
                }
                launch {
                    topChevronOffset.animateTo(
                        targetValue = -2.5f,
                        animationSpec = spring(dampingRatio = 0.56f, stiffness = 720f),
                    )
                    topChevronOffset.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = 0.42f, stiffness = 340f),
                    )
                }
                launch {
                    delay(42L)
                    bottomChevronOffset.animateTo(
                        targetValue = 2.3f,
                        animationSpec = spring(dampingRatio = 0.56f, stiffness = 720f),
                    )
                    bottomChevronOffset.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = 0.42f, stiffness = 340f),
                    )
                }
            }
            closingFromActive -> {
                launch {
                    topChevronOffset.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = 0.48f, stiffness = 360f),
                    )
                }
                launch {
                    delay(28L)
                    bottomChevronOffset.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = 0.48f, stiffness = 360f),
                    )
                }
                launch {
                    arrowHighlight.animateTo(0f, animationSpec = tween(durationMillis = 260))
                }
            }
        }
    }

    LaunchedEffect(isPressed, active) {
        if (active) {
            wasPressed = false
            return@LaunchedEffect
        }
        if (isPressed) {
            wasPressed = true
            launch {
                topChevronOffset.animateTo(
                    targetValue = 1.15f,
                    animationSpec = spring(dampingRatio = 0.62f, stiffness = 780f),
                )
            }
            launch {
                bottomChevronOffset.animateTo(
                    targetValue = -1.15f,
                    animationSpec = spring(dampingRatio = 0.62f, stiffness = 780f),
                )
            }
            launch {
                arrowHighlight.animateTo(0.55f, animationSpec = tween(durationMillis = 90))
            }
        } else if (wasPressed) {
            wasPressed = false
            launch {
                topChevronOffset.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.46f, stiffness = 460f),
                )
            }
            launch {
                bottomChevronOffset.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.46f, stiffness = 460f),
                )
            }
            launch {
                arrowHighlight.animateTo(0f, animationSpec = tween(durationMillis = 180))
            }
        }
    }

    val restingArrowTint = titleColor.copy(alpha = if (dark) 0.50f else 0.42f)
    val accentColor = CouiTheme.colorScheme.accent

    val triggerClick: () -> Unit = {
        if (view.isAttachedToWindow) {
            view.performHapticFeedback(COUI_TITLE_HAPTIC)
        }
        onClick()
    }

    val verticalPadPx = with(density) { 2.dp.toPx() }
    Layout(
        modifier = Modifier
            .matchParentSize()
            .windowInsetsPadding(WindowInsets.statusBars),
        content = {
            // 外层负责原厂滚动折叠缩放与搜索退场（左上角锚点），内层负责 COUI 居中按压与橡皮筋拖拽
            Box(
                modifier = Modifier.graphicsLayer {
                    val offset = (header.collapsedFraction * titleHeight).coerceIn(0f, titleHeight)
                    val f = (offset / (titleHeight - collapsedHeight)).coerceIn(0f, 1f)
                    val contentAlpha = search.contentAlpha
                    val p = if (search.expanded) {
                        (1f - contentAlpha.coerceIn(0f, 1f).pow(1f / 3f)).coerceIn(0f, 1f)
                    } else {
                        (1f - contentAlpha.coerceIn(0f, 1f)).coerceIn(0f, 1f)
                    }
                    val visibleAlpha = ((1f - f) * contentAlpha).coerceIn(0f, 1f)
                    val titleScale = (1f - 0.3f * f) * (0.8f + 0.2f * contentAlpha)
                    alpha = visibleAlpha
                    scaleX = titleScale
                    scaleY = titleScale
                    translationY = -200f * p
                    transformOrigin = TransformOrigin(if (layoutDirection == LayoutDirection.Rtl) 1f else 0f, 0f)
                },
            ) {
                Row(
                    modifier = Modifier
                        .semantics { heading() }
                        .then(if (titleTag != null) Modifier.testTag(titleTag) else Modifier)
                        .graphicsLayer {
                            val pressScale = pressMotion?.scale?.value ?: titleReleaseScale.value
                            scaleX = touchMotion.scaleX.value + pressScale - 1f
                            scaleY = touchMotion.scaleY.value + pressScale - 1f
                            translationX = touchMotion.translationX.value
                            translationY = touchMotion.translationY.value
                            transformOrigin = TransformOrigin.Center
                        }
                        .couiTouchMotion(touchMotion, titleInteractive, null)
                        .then(
                            if (pressMotion != null) {
                                Modifier.couiPressMotion(pressMotion, titleInteractive, cancelOnConsumedMove = true)
                            } else {
                                Modifier
                            }
                        )
                        .then(
                            if (interactive) {
                                Modifier
                                    .clickable(
                                        interactionSource = source,
                                        indication = null,
                                        role = Role.Button,
                                        onClick = triggerClick,
                                    )
                                    .tapThroughWhileScrolling(onClick = triggerClick)
                            } else {
                                Modifier.clearAndSetSemantics {}
                            }
                        )
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AnimatedContent(
                        targetState = title,
                        modifier = Modifier.weight(1f, fill = false),
                        transitionSpec = {
                            val enterSpring = spring<IntOffset>(dampingRatio = 0.66f, stiffness = 400f)
                            val scaleSpring = spring<Float>(dampingRatio = 0.66f, stiffness = 400f)
                            (slideInVertically(animationSpec = enterSpring) { it / 2 } +
                                fadeIn(animationSpec = tween(durationMillis = 220)) +
                                scaleIn(initialScale = 0.86f, animationSpec = scaleSpring))
                                .togetherWith(
                                    slideOutVertically(animationSpec = tween(durationMillis = 170)) { -it / 2 } +
                                        fadeOut(animationSpec = tween(durationMillis = 150)) +
                                        scaleOut(targetScale = 0.88f, animationSpec = tween(durationMillis = 170))
                                )
                                .using(
                                    SizeTransform(clip = false) { _, _ ->
                                        spring<IntSize>(dampingRatio = 0.64f, stiffness = 380f)
                                    }
                                )
                        },
                        label = "cityTitleRollTransition",
                    ) { currentTitle ->
                        BasicText(
                            text = currentTitle,
                            style = titleStyle.copy(color = titleColor),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    CitySwitcherChevrons(
                        topOffset = { topChevronOffset.value },
                        bottomOffset = { bottomChevronOffset.value },
                        dragY = { touchMotion.translationY.value },
                        accentProgress = { maxOf(arrowHighlight.value, cityFlash.value) },
                        restingColor = restingArrowTint,
                        accentColor = accentColor,
                        contentDescription = actionDescription,
                        modifier = Modifier.size(width = 16.dp, height = 28.dp),
                    )
                }
            }
        },
    ) { measurables, constraints ->
        val maxTitleWidth = (constraints.maxWidth - 2 * start.roundToInt()).coerceAtLeast(0)
        val titleNode = measurables.single().measure(
            constraints.copy(minWidth = 0, minHeight = 0, maxWidth = maxTitleWidth)
        )
        // 严格对齐 CollapsingTopAppBar.kt 的 expandedY / collapsedY / titleY / titleX 公式；
        // 把 header.collapsedFraction 读取放进 placement 块，滑动时不触发测量与重组。
        val expandedY = titleHeight - titleBottom - (titleNode.height - verticalPadPx) + descent
        val collapsedY = titleHeight - collapsedHeight + (collapsedHeight - titleNode.height) / 2f
        layout(constraints.maxWidth, constraints.maxHeight) {
            val offset = (header.collapsedFraction * titleHeight).coerceIn(0f, titleHeight)
            val f = (offset / (titleHeight - collapsedHeight)).coerceIn(0f, 1f)
            val titleY = expandedY + (collapsedY - expandedY) * f - offset
            val titleX = start - (8 * density.density) * f
            titleNode.placeRelative(titleX.roundToInt(), titleY.roundToInt())
        }
    }
}

/**
 * 切换城市双箭头（严格保留 COUI 原厂 `coui_pop_up_next` 14×24 几何）：
 * - 不做 180° 旋转，由上 `⌃` / 下 `⌄` 两条折线独立执行按压聚拢、展开张开、错拍弹跳与拖拽微差；
 * - 全部动态参数在 Draw 阶段读取，动画期间 0 重组。
 */
@Composable
private fun CitySwitcherChevrons(
    topOffset: () -> Float,
    bottomOffset: () -> Float,
    dragY: () -> Float,
    accentProgress: () -> Float,
    restingColor: Color,
    accentColor: Color,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .then(
                if (!contentDescription.isNullOrBlank()) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                }
            )
            .drawWithCache {
                val unitScale = minOf(size.width / 14f, size.height / 24f)
                val ox = (size.width - 14f * unitScale) * 0.5f
                val oy = (size.height - 24f * unitScale) * 0.5f
                fun px(x: Float) = ox + x * unitScale
                fun py(y: Float) = oy + y * unitScale

                val topPath = Path().apply {
                    moveTo(px(4.199f), py(10f))
                    lineTo(px(8.328f), py(5.413f))
                    cubicTo(px(8.526f), py(5.192f), px(8.872f), py(5.192f), px(9.071f), py(5.413f))
                    lineTo(px(13.199f), py(10f))
                }
                val bottomPath = Path().apply {
                    moveTo(px(13.199f), py(14f))
                    lineTo(px(9.071f), py(18.587f))
                    cubicTo(px(8.872f), py(18.808f), px(8.526f), py(18.808f), px(8.328f), py(18.587f))
                    lineTo(px(4.199f), py(14f))
                }
                val topPivot = Offset(px(8.699f), py(7.65f))
                val bottomPivot = Offset(px(8.699f), py(16.35f))
                val baseStroke = Stroke(
                    width = 1.4f * unitScale,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )

                onDrawBehind {
                    val dragShift = if (unitScale > 0f) {
                        (dragY() / unitScale * 0.14f).coerceIn(-1.4f, 1.4f)
                    } else {
                        0f
                    }
                    // 纵向拖拽时顺着手指方向产生轻微呼吸微差：下拉时下箭头略领先，上推时上箭头略领先
                    val topShift = topOffset() + dragShift + if (dragShift < 0f) dragShift * 0.45f else 0f
                    val bottomShift = bottomOffset() + dragShift + if (dragShift > 0f) dragShift * 0.45f else 0f

                    // 物理耦合挤压拉伸：向内蓄力聚拢时略微横向压宽，向外张开弹跳时纵向舒展
                    val spread = (bottomShift - topShift) * 0.5f
                    val chevronScaleX = if (spread < 0f) {
                        (1f - spread * 0.045f).coerceIn(0.92f, 1.12f)
                    } else {
                        (1f + spread * 0.024f).coerceIn(0.92f, 1.12f)
                    }
                    val chevronScaleY = if (spread < 0f) {
                        (1f + spread * 0.055f).coerceIn(0.88f, 1.16f)
                    } else {
                        (1f + spread * 0.036f).coerceIn(0.88f, 1.16f)
                    }

                    val highlight = accentProgress().coerceIn(0f, 1f)
                    val tint = lerp(restingColor, accentColor, highlight)
                    val stroke = if (highlight <= 0.001f) {
                        baseStroke
                    } else {
                        Stroke(
                            width = (1.4f + 0.22f * highlight) * unitScale,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        )
                    }

                    withTransform({
                        translate(top = topShift * unitScale)
                        scale(scaleX = chevronScaleX, scaleY = chevronScaleY, pivot = topPivot)
                    }) {
                        drawPath(path = topPath, color = tint, style = stroke)
                    }
                    withTransform({
                        translate(top = bottomShift * unitScale)
                        scale(scaleX = chevronScaleX, scaleY = chevronScaleY, pivot = bottomPivot)
                    }) {
                        drawPath(path = bottomPath, color = tint, style = stroke)
                    }
                }
            },
    )
}

/** 主机测试（Robolectric）专用大标题 + 搜索顶栏：不触碰 AGSL 着色器与 CouiFloatingRenderer。 */
@Composable
private fun RobolectricCollapsingSearchTopAppBar(
    expanded: Boolean,
    collapsed: Boolean,
    title: String,
    query: String,
    onQueryChange: (String) -> Unit,
    onExpandedChange: (Boolean) -> Unit,
    onSearch: () -> Unit,
    placeholder: String,
    cancelText: String,
    clearDescription: String,
    onTitleClick: (() -> Unit)?,
    titleTag: String?,
    titleActionDescription: String?,
    searchTag: String?,
    modifier: Modifier = Modifier,
) {
    val pageColors = CouiPageDefaults.themeColors()
    val searchTextStyle = rememberCouiTextStyle(CouiTextKind.Search).copy(color = pageColors.title)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(pageColors.background)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        if (!expanded && !collapsed) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .then(if (titleTag != null) Modifier.testTag(titleTag) else Modifier)
                        .then(
                            if (onTitleClick != null) {
                                Modifier.clickable(role = Role.Button, onClick = onTitleClick)
                            } else {
                                Modifier
                            }
                        )
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = pageColors.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (onTitleClick != null) {
                        Spacer(Modifier.width(4.dp))
                        CitySwitcherChevrons(
                            topOffset = { 0f },
                            bottomOffset = { 0f },
                            dragY = { 0f },
                            accentProgress = { 0f },
                            restingColor = pageColors.summary,
                            accentColor = CouiTheme.colorScheme.accent,
                            contentDescription = titleActionDescription,
                            modifier = Modifier.size(width = 16.dp, height = 28.dp),
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(CouiSearchBarDefaults.height)
                .padding(horizontal = CouiSearchBarDefaults.horizontalMargin),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val capsuleModifier = Modifier
                .weight(1f)
                .height(CouiSearchBarDefaults.surfaceHeight)
                .clip(CouiCapsuleShape)
                .background(CouiTheme.colorScheme.container, CouiCapsuleShape)
                .then(if (searchTag != null) Modifier.testTag(searchTag) else Modifier)

            if (!expanded) {
                Row(
                    modifier = capsuleModifier
                        .clickable(role = Role.Button) { onExpandedChange(true) }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_search),
                        contentDescription = null,
                        tint = pageColors.summary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    BasicText(
                        text = placeholder,
                        style = searchTextStyle.copy(color = pageColors.summary),
                        maxLines = 1,
                    )
                }
            } else {
                val searchFieldState = rememberTextFieldState(initialText = query)
                val currentOnQueryChange by rememberUpdatedState(onQueryChange)
                val syncRef = remember { TextSyncHolder(query) }
                SideEffect {
                    if (query != syncRef.lastExternal) {
                        syncRef.lastExternal = query
                        syncRef.lastDispatched = query
                        if (searchFieldState.text.toString() != query) {
                            searchFieldState.setTextAndPlaceCursorAtEnd(query)
                        }
                    }
                }
                val syncInputTransformation = remember(searchFieldState) {
                    InputTransformation {
                        val next = asCharSequence().toString()
                        if (next != syncRef.lastDispatched) {
                            syncRef.lastDispatched = next
                            currentOnQueryChange(next)
                        }
                    }
                }
                BasicTextField(
                    state = searchFieldState,
                    modifier = capsuleModifier,
                    inputTransformation = syncInputTransformation,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    textStyle = searchTextStyle,
                    cursorBrush = SolidColor(pageColors.title),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    onKeyboardAction = { onSearch() },
                    decorator = { field ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = vectorResource(Res.drawable.ic_search),
                                contentDescription = null,
                                tint = pageColors.summary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (searchFieldState.text.isEmpty()) {
                                    BasicText(
                                        text = placeholder,
                                        style = searchTextStyle.copy(color = pageColors.summary),
                                        maxLines = 1,
                                    )
                                }
                                field()
                            }
                            if (searchFieldState.text.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .semantics { contentDescription = clearDescription }
                                        .clickable(role = Role.Button) {
                                            syncRef.lastDispatched = ""
                                            searchFieldState.setTextAndPlaceCursorAtEnd("")
                                            onQueryChange("")
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = vectorResource(Res.drawable.ic_close),
                                        contentDescription = null,
                                        tint = pageColors.summary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    },
                )
                Spacer(Modifier.width(CouiSearchBarDefaults.cancelGap))
                Box(
                    modifier = Modifier
                        .height(CouiSearchBarDefaults.surfaceHeight)
                        .clip(CouiCapsuleShape)
                        .background(CouiTheme.colorScheme.container, CouiCapsuleShape)
                        .clickable(role = Role.Button) { onExpandedChange(false) }
                        .padding(horizontal = CouiSearchBarDefaults.cancelPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = cancelText,
                        style = MaterialTheme.typography.labelLarge,
                        color = pageColors.title,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
