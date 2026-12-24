@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.trackr.core.designsystem.coui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.itos.coui.shape.CouiShape
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiContentColor
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.abs
import kotlin.math.min

// ---------------------------------------------------------------------------------------------
// 进度指示
// ---------------------------------------------------------------------------------------------

/** COUI 风格圆形进度：强调色圆弧 + 跟手光感，替代 M3 转圈。 */
@Composable
fun CircularProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = CouiTheme.colorScheme.accent,
    strokeWidth: Dp = 3.dp,
    trackColor: Color = Color.Transparent,
    strokeCap: StrokeCap = StrokeCap.Round,
) {
    val transition = rememberInfiniteTransition(label = "couiCircularProgress")
    val rotationState = transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(animation = tween(1100, easing = LinearEasing), repeatMode = RepeatMode.Restart),
        label = "couiCircularProgressRotation",
    )
    val arcSweep = 270f
    Canvas(modifier = modifier.size(40.dp)) {
        val stroke = strokeWidth.toPx()
        val diameter = min(size.width, size.height) - stroke
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        val arcSize = Size(diameter, diameter)
        if (trackColor.alpha > 0f) {
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = strokeCap),
            )
        }
        rotate(degrees = rotationState.value, pivot = Offset(size.width / 2f, size.height / 2f)) {
            drawArc(
                color = color,
                startAngle = 0f,
                sweepAngle = arcSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = strokeCap),
            )
        }
    }
}

/** COUI 风格线性进度：细轨道 + 强调色进度条（在绘制阶段读取 progress，避免每帧触发测量与布局）。 */
@Composable
fun LinearProgressIndicator(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = CouiTheme.colorScheme.accent,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    strokeCap: StrokeCap = StrokeCap.Round,
    gapSize: Dp = 0.dp,
    drawStopIndicator: Boolean = false,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
    ) {
        val radius = size.height / 2f
        val corner = CornerRadius(radius, radius)
        drawRoundRect(color = trackColor, cornerRadius = corner)
        val fraction = progress().coerceIn(0f, 1f)
        if (fraction > 0f) {
            drawRoundRect(
                color = color,
                size = Size(size.width * fraction, size.height),
                cornerRadius = corner,
            )
        }
    }
}

@Composable
fun LinearProgressIndicator(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = CouiTheme.colorScheme.accent,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    strokeCap: StrokeCap = StrokeCap.Round,
    gapSize: Dp = 0.dp,
    drawStopIndicator: Boolean = false,
) {
    LinearProgressIndicator(
        progress = { progress },
        modifier = modifier,
        color = color,
        trackColor = trackColor,
        strokeCap = strokeCap,
        gapSize = gapSize,
        drawStopIndicator = drawStopIndicator,
    )
}

@Composable
fun LinearProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = CouiTheme.colorScheme.accent,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    strokeCap: StrokeCap = StrokeCap.Round,
    gapSize: Dp = 0.dp,
    drawStopIndicator: Boolean = false,
) {
    val transition = rememberInfiniteTransition(label = "couiLinearProgress")
    val fractionState = transition.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(animation = tween(1200, easing = LinearEasing), repeatMode = RepeatMode.Reverse),
        label = "couiLinearProgressFraction",
    )
    LinearProgressIndicator(
        progress = { fractionState.value },
        modifier = modifier,
        color = color,
        trackColor = trackColor,
        strokeCap = strokeCap,
        gapSize = gapSize,
        drawStopIndicator = drawStopIndicator,
    )
}

/** 原 M3 Expressive 形变加载指示器：统一换成 COUI 圆形进度。 */
@Composable
fun LoadingIndicator(
    modifier: Modifier = Modifier,
    color: Color = CouiTheme.colorScheme.accent,
    containerColor: Color = Color.Transparent,
) {
    Box(
        modifier = modifier.size(48.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (containerColor.alpha > 0f) {
            Canvas(modifier = Modifier.size(40.dp)) {
                drawCircle(color = containerColor)
            }
        }
        CircularProgressIndicator(
            modifier = Modifier.size(28.dp),
            color = color,
            strokeWidth = 3.dp,
        )
    }
}

// ---------------------------------------------------------------------------------------------
// 提示条（COUI 浮动胶囊卡片）
// ---------------------------------------------------------------------------------------------

enum class SnackbarDuration(val durationMillis: Long) {
    Short(4_000L),
    Long(10_000L),
    Indefinite(kotlin.Long.MAX_VALUE),
}

enum class SnackbarResult {
    Dismissed,
    ActionPerformed,
}

@Stable
class SnackbarHostState {
    private val mutex = Mutex()

    var currentSnackbarData by mutableStateOf<SnackbarData?>(null)
        private set

    suspend fun showSnackbar(
        message: String,
        actionLabel: String? = null,
        withDismissAction: Boolean = false,
        duration: SnackbarDuration = if (actionLabel == null) SnackbarDuration.Short else SnackbarDuration.Indefinite,
    ): SnackbarResult = mutex.withLock {
        val deferred = CompletableDeferred<SnackbarResult>()
        val data = SnackbarData(
            message = message,
            actionLabel = actionLabel,
            withDismissAction = withDismissAction,
            duration = duration,
            result = deferred,
        )
        currentSnackbarData = data
        try {
            deferred.await()
        } finally {
            if (currentSnackbarData === data) currentSnackbarData = null
        }
    }

    fun dismiss() {
        currentSnackbarData?.dismiss()
    }
}

@Stable
class SnackbarData internal constructor(
    val message: String,
    val actionLabel: String?,
    val withDismissAction: Boolean,
    val duration: SnackbarDuration,
    private val result: CompletableDeferred<SnackbarResult>,
) {
    private var completed = false

    fun performAction() {
        complete(SnackbarResult.ActionPerformed)
    }

    fun dismiss() {
        complete(SnackbarResult.Dismissed)
    }

    private fun complete(value: SnackbarResult) {
        if (completed) return
        completed = true
        result.complete(value)
    }
}

@Composable
fun SnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val data = hostState.currentSnackbarData
    if (data != null) {
        LaunchedEffect(data) {
            if (data.duration != SnackbarDuration.Indefinite) {
                delay(data.duration.durationMillis)
                data.dismiss()
            }
        }
        Box(modifier = modifier, contentAlignment = Alignment.BottomCenter) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .background(CouiTheme.colorScheme.container, CouiShape(24.dp, 3f))
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CompositionLocalProvider(
                    LocalContentColor provides CouiTheme.colorScheme.onSurface,
                    LocalCouiContentColor provides CouiTheme.colorScheme.onSurface,
                ) {
                    Text(
                        text = data.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CouiTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val actionLabel = data.actionLabel
                    if (actionLabel != null) {
                        Box(Modifier.padding(start = 8.dp)) {
                            TextButton(onClick = { data.performAction() }) {
                                Text(
                                    text = actionLabel,
                                    color = CouiTheme.colorScheme.accent,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 下拉刷新（物理与触感对齐 COUI-Kit `CouiOverscrollEffect`）
// ---------------------------------------------------------------------------------------------

/** 下拉多少视觉位移后松手触发刷新（再叠加 COUI 阻尼，手指大约要拖 2.5 倍距离） */
private val PullRefreshThreshold = 56.dp

/** 刷新中内容保持的下沉位移，给顶部指示器留出位置 */
private val PullRefreshHoldOffset = 56.dp

/**
 * COUI `CouiOverscrollEffect` 的回弹弹簧：临界阻尼 + `springBackTensionMultiple = 2.15`
 *（约 400 * 2.15 ≈ 860 刚度），不弹跳、收得干脆。
 */
private const val PullRefreshSpringStiffness = 860f

/** COUI `CouiHapticFeedback.ScrollEdge`：越界松手 / 回弹的触感码 */
private const val COUI_SCROLL_EDGE_HAPTIC = 307

@Stable
class PullToRefreshState internal constructor() {
    /** 内容当前的过冲位移（px，正值向下） */
    internal var displacement by mutableFloatStateOf(0f)

    internal var thresholdPx by mutableFloatStateOf(0f)

    /** 0..1：下拉距离占触发阈值的比例，驱动指示器从隐藏到完全出现。 */
    var distanceFraction by mutableFloatStateOf(0f)
        internal set

    /** 已经拉过触发阈值（松手即刷新） */
    val isArmed: Boolean
        get() = thresholdPx > 0f && displacement >= thresholdPx

    internal fun update(next: Float) {
        displacement = next
        distanceFraction = if (thresholdPx > 0f) (next / thresholdPx).coerceIn(0f, 1f) else 0f
    }
}

@Composable
fun rememberPullToRefreshState(): PullToRefreshState = remember { PullToRefreshState() }

object PullToRefreshDefaults {
    /**
     * COUI 风格下拉指示器：圆形卡片底 + 强调色圆弧。
     * 下拉时圆弧随进度展开并旋转、整枚从顶栏下方滑入；刷新中持续旋转，结束后随内容一起弹回。
     */
    @Composable
    fun Indicator(
        state: PullToRefreshState,
        isRefreshing: Boolean,
        modifier: Modifier = Modifier,
    ) {
        val visible by remember(state, isRefreshing) {
            derivedStateOf { isRefreshing || state.distanceFraction > 0f }
        }
        if (!visible) return
        val scheme = CouiTheme.colorScheme
        // 仅在真正刷新中才启动无限旋转动画；手动下拉阶段零无限动画开销，且所有进度读取推迟到图层/绘制阶段
        val spinState = if (isRefreshing) {
            val transition = rememberInfiniteTransition(label = "couiPullRefresh")
            transition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(900, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "couiPullRefreshSpin",
            )
        } else {
            null
        }
        Box(
            modifier = modifier.graphicsLayer {
                val fraction = if (isRefreshing) 1f else state.distanceFraction.coerceIn(0f, 1f)
                alpha = fraction
                translationY = (1f - fraction) * -44.dp.toPx()
                val scale = 0.6f + 0.4f * fraction
                scaleX = scale
                scaleY = scale
            }.size(40.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(40.dp)) {
                val fraction = if (isRefreshing) 1f else state.distanceFraction.coerceIn(0f, 1f)
                val armed = isRefreshing || fraction >= 1f
                val rotation = spinState?.value ?: (fraction * 180f)
                val sweep = if (isRefreshing) 270f else 36f + 234f * fraction
                drawCircle(color = scheme.card)
                val stroke = 3.dp.toPx()
                val arcDiameter = size.minDimension * 0.52f
                val topLeft = Offset(
                    (size.width - arcDiameter) / 2f,
                    (size.height - arcDiameter) / 2f,
                )
                rotate(degrees = rotation, pivot = Offset(size.width / 2f, size.height / 2f)) {
                    drawArc(
                        color = if (armed) scheme.controlAccent else scheme.accent,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(arcDiameter, arcDiameter),
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
            }
        }
    }
}

/**
 * COUI 版下拉刷新容器：手势物理对齐 COUI-Kit 的 overscroll——
 * 越往下拉阻尼越大（`delta * (1 - 位移/屏高) * 2/5`）、松手用临界阻尼弹簧回弹、越界松手播
 * `ScrollEdge` 触感；下拉时整块内容跟手位移，指示器出现在顶栏下方的空档里。
 * 指示器由调用方传入（首页 / 线路 / 站点三处刷新页共用）。
 */
@Composable
fun PullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    state: PullToRefreshState = rememberPullToRefreshState(),
    contentAlignment: Alignment = Alignment.TopStart,
    indicator: @Composable BoxScope.() -> Unit = {
        PullToRefreshDefaults.Indicator(state = state, isRefreshing = isRefreshing, modifier = Modifier.align(Alignment.TopCenter))
    },
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val thresholdPx = with(density) { PullRefreshThreshold.toPx() }
    val holdPx = with(density) { PullRefreshHoldOffset.toPx() }
    val overscrollDistance = with(density) {
        LocalConfiguration.current.screenHeightDp.coerceAtLeast(320).dp.toPx()
    }
    val currentOnRefresh by rememberUpdatedState(onRefresh)
    val currentIsRefreshing by rememberUpdatedState(isRefreshing)
    val settleJob = remember { mutableStateOf<Job?>(null) }

    SideEffect {
        state.thresholdPx = thresholdPx
        state.update(state.displacement)
    }

    val settleTo: (Float, Float) -> Unit = { target, initialVelocity ->
        settleJob.value?.cancel()
        val start = state.displacement
        if (start == target && abs(initialVelocity) < 1f) {
            state.update(target)
        } else {
            settleJob.value = scope.launch {
                animate(
                    initialValue = start,
                    targetValue = target,
                    initialVelocity = initialVelocity,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = PullRefreshSpringStiffness,
                    ),
                ) { value, _ -> state.update(value) }
            }
        }
    }

    val connection = remember(state, thresholdPx, holdPx, overscrollDistance, scope, view) {
        object : NestedScrollConnection {
            private fun hapticEdge() {
                if (view.isAttachedToWindow) {
                    view.performHapticFeedback(COUI_SCROLL_EDGE_HAPTIC)
                }
            }

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // 反向拖 / 列表往上滚时先把过冲位移收回去
                if (available.y < 0f && state.displacement > 0f) {
                    settleJob.value?.cancel()
                    val next = (state.displacement + available.y).coerceAtLeast(0f)
                    val consumed = next - state.displacement
                    state.update(next)
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f && !currentIsRefreshing) {
                    settleJob.value?.cancel()
                    // COUI Overscroll 同款阻尼：越拉越沉，极限与 COUI overFlingTranslation 一致
                    val remain = (1f - (abs(state.displacement) / overscrollDistance).coerceIn(0f, 1f))
                    val damped = available.y * remain / 5f * 2f
                    val limit = overscrollDistance * 0.3731f
                    state.update((state.displacement + damped).coerceIn(0f, limit))
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (state.displacement <= 0f) return Velocity.Zero
                // COUI 越界松手 / 回弹的 ScrollEdge 触感
                hapticEdge()
                val shouldRefresh = state.displacement >= thresholdPx && !currentIsRefreshing
                if (shouldRefresh) {
                    currentOnRefresh()
                    settleTo(holdPx, 0f)
                } else {
                    settleTo(0f, available.y.coerceIn(0f, 3000f))
                }
                return Velocity.Zero
            }
        }
    }

    // 刷新状态变化：开始刷新停在下沉位展示指示器，结束/取消后弹簧收回
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            settleTo(holdPx, 0f)
        } else if (state.displacement > 0f) {
            settleTo(0f, 0f)
        }
    }

    Box(modifier = modifier.nestedScroll(connection)) {
        // 下拉位移为 0 时（正常滚动 / 静止）不挂 graphicsLayer：
        // 原来的写法让整块列表内容常驻一层全屏 RenderNode，滚动时每帧多录制、多合成一整屏；
        // 只有真正下拉 / 回弹 / 刷新保持位移时才挂上，位移语义与原来完全一致。
        val shifted = state.displacement != 0f
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (shifted) {
                        Modifier.graphicsLayer { translationY = state.displacement }
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = contentAlignment,
        ) {
            content()
        }
        indicator()
    }
}
