package com.trackr.ui.screens.me

import android.content.Context
import android.graphics.drawable.AnimatedVectorDrawable
import android.graphics.drawable.Animatable2
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.graphics.drawable.toBitmap
import com.trackr.feature.me.resources.Res as MeRes
import com.trackr.feature.me.resources.me_app_name
import org.jetbrains.compose.resources.stringResource


/** 底板占画布的比例，和 drawable/ic_splash_route.xml 外层 group 的 scale 一致。 */
private const val PLATE_FRACTION = 0.54f

/** 彩蛋的震动时长（毫秒）。短促一下，够让人知道「点到了」。 */
private const val VIBRATE_MS = 30L

/** 自适应图标的画布尺寸（108dp）。 */
private const val ICON_CANVAS_DP = 108

/**
 * Android：取系统里那个桌面图标 —— 自适应图标（API 26+）、老式 PNG 都走这一个入口，
 * 换了 mipmap / 图标集，这里自动跟着变，不用另存一份图。
 *
 * 优先 `applicationInfo.loadIcon`：它按 manifest 里的 `android:icon` 资源 id 加载，
 * 连 Robolectric 这种 `PackageManager.getApplicationIcon(String)` 返回 null 的环境也能拿到（截图测试要用）。
 *
 * **整张 108dp 画布铺满，不裁。** 桌面图标画的也是整个 108dp 画布（桌面再套自己的蒙版），
 * 前景层里的图案正好占画布 71%，套上方块就是设计稿里的比例。
 * 曾经试过「只取中间 72dp 可见区」——那是错的：`AdaptiveIconDrawable` 的 intrinsic 是 72dp，
 * 用 108dp 当 bounds 画时它内部会再放大 1.5 倍，图案实际已经占到画布 71%，
 * 再按 72/108 裁一刀就把图案切到边上了。
 */
@Composable
actual fun rememberAppIconPainter(): Painter? {
    val context = LocalContext.current
    return remember(context) {
        val drawable: Drawable? = runCatching {
            context.applicationInfo.loadIcon(context.packageManager)
        }.getOrNull() ?: runCatching {
            context.packageManager.getApplicationIcon(context.packageName)
        }.getOrNull()
        if (drawable == null) return@remember null
        runCatching {
            val density = context.resources.displayMetrics.density
            val canvasPx = (ICON_CANVAS_DP * density).toInt().coerceAtLeast(1)
            BitmapPainter(drawable.toBitmap(canvasPx, canvasPx).asImageBitmap())
        }.getOrNull()
    }
}

/**
 * Android：图标直接用**启动遮罩那张矢量图**（`ic_launcher_splash` / `ic_launcher_splash_rev`），
 * 于是关于页的图标和开机动画是同一份几何、同一套关键帧，倒放出来逐帧对称。
 *
 * 两个 drawable 交替用，各自负责一个方向：
 * - 正放版底态是「全空」（启动遮罩 0ms 必须什么都看不见）
 * - 倒放版底态是「终帧」（`ic_splash_route_rev` 把四个 group 的初值写成了正放结束时的值）
 * 所以「停住」的那一帧永远由底态来画：停在终帧时画倒放版、停在空板时画正放版，
 * 切换时不会跳帧，也不依赖 AVD 自己的「结束后是否保留末帧」行为。
 *
 * 资源在 `:androidApp`（启动遮罩也在用它），`:feature:me` 拿不到它的 R，只能按名字查；
 * release 开了资源压缩，所以 `androidApp/src/main/res/raw/keep.xml` 里显式 keep 了这几个名字。
 */
@Composable
actual fun AppIconContent(modifier: Modifier) {
    val context = LocalContext.current
    val icons = remember(context) { loadSplashIcons(context) }
    if (icons == null) {
        // 取不到矢量图（老包、资源被裁掉）就退回静态桌面图标，页面照常
        StaticAppIcon(modifier)
        return
    }

    val forward = icons.first
    val reverse = icons.second
    val appName = stringResource(MeRes.string.me_app_name)
    // 停在哪一帧：true = 终帧（图标静止态），false = 空底板
    var atFinal by remember { mutableStateOf(true) }
    var animating by remember { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }

    val endCallback = remember(forward, reverse) {
        object : Animatable2.AnimationCallback() {
            override fun onAnimationEnd(drawable: Drawable) {
                animating = false
                atFinal = !atFinal
                // 换去画另一个 drawable，并把它 reset 回底态——它的底态正好是刚停住的那一帧
                (if (atFinal) reverse else forward).reset()
            }
        }
    }
    DisposableEffect(forward, reverse) {
        forward.registerAnimationCallback(endCallback)
        reverse.registerAnimationCallback(endCallback)
        onDispose {
            forward.unregisterAnimationCallback(endCallback)
            reverse.unregisterAnimationCallback(endCallback)
        }
    }
    // 矢量图不是挂在 View 上的，没人替它 invalidate；动画期间自己按帧把画面刷一遍
    LaunchedEffect(animating) {
        while (animating) withFrameNanos { tick++ }
    }

    Canvas(
        modifier = modifier
            .semantics { contentDescription = appName }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                if (animating) return@clickable
                vibrate(context)
                animating = true
                (if (atFinal) reverse else forward).start()
            }
    ) {
        // 读一下帧计数：动画期间 tick 每帧自增，Compose 据此重跑这段绘制
        @Suppress("UNUSED_VARIABLE")
        val frame = tick

        val drawable = if (atFinal) reverse else forward
        drawable.setBounds(0, 0, size.width.toInt(), size.height.toInt())
        // 矢量图里的底板只占画布 54%（启动遮罩的尺寸约定），这里放大到铺满方块
        val scale = 1f / PLATE_FRACTION
        withTransform({ scale(scaleX = scale, scaleY = scale, pivot = center) }) {
            drawIntoCanvas { canvas -> drawable.draw(canvas.nativeCanvas) }
        }
    }
}

/** 按名字取两个 AVD；任一取不到就返回 null。 */
private fun loadSplashIcons(context: Context): Pair<AnimatedVectorDrawable, AnimatedVectorDrawable>? {
    fun load(name: String): AnimatedVectorDrawable? {
        val res = context.resources
        // 先按 applicationId 找；debug 包带 .debug 后缀、和资源表里的 namespace 不一定一致，
        // 所以再退一步不带包名找一遍（不指定包时会在所有包里搜）
        val id = res.getIdentifier(name, "drawable", context.packageName)
            .takeIf { it != 0 }
            ?: res.getIdentifier(name, "drawable", null)
        if (id == 0) return null
        return context.getDrawable(id) as? AnimatedVectorDrawable
    }
    val forward = load("ic_launcher_splash") ?: return null
    val reverse = load("ic_launcher_splash_rev") ?: return null
    return forward to reverse
}

private fun vibrate(context: Context) {
    val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Vibrator::class.java)
    }
    if (vibrator == null || !vibrator.hasVibrator()) return
    vibrator.vibrate(VibrationEffect.createOneShot(VIBRATE_MS, VibrationEffect.DEFAULT_AMPLITUDE))
}
