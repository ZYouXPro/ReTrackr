package com.trackr.ui.screens.me

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.graphics.drawable.toBitmap
import com.trackr.core.designsystem.R as DesignSystemR
import com.trackr.feature.me.resources.Res as MeRes
import com.trackr.feature.me.resources.me_app_name
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import com.trackr.core.domain.platform.ignoreFailure

/** 自适应图标的画布尺寸（108dp）。 */
private const val ICON_CANVAS_DP = 108

/** 彩蛋的播放时长：正放、倒放都是这么久。 */
private const val EGG_DURATION_MS = 1000

/** 彩蛋的震动时长（毫秒）。短促一下，够让人知道「点到了」。 */
private const val VIBRATE_MS = 30L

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
        val drawable = runCatching {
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
 * Android：图标画的是**启动遮罩那张矢量图**（`:core:designsystem` 的 `ic_splash_route`），
 * 于是关于页的图标和开机动画是同一份几何；进度由 Compose 自己驱动，所以能倒放、能改时长。
 *
 * 进度 t：1 = 图标终帧（静止态），0 = 空底板。点一下震动 + 走到另一端并停住：
 * t 1→0 就是倒放（车倒出去、绿点缩回、月牙收回），0→1 是正放。
 *
 * 为什么不用 AnimatedVectorDrawable：它不能倒放、改不了时长，还得自己按帧重绘。
 * 现在渲染走 [drawSplashIcon]，矢量图和关键帧表都来自启动动画那套资源，几何和曲线完全一致。
 */
@Composable
actual fun AppIconContent(modifier: Modifier) {
    val context = LocalContext.current
    val appName = stringResource(MeRes.string.me_app_name)
    val image = ImageVector.vectorResource(DesignSystemR.drawable.ic_splash_route)
    val progress = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val cache = remember { SplashPathCache() }
    val interaction = remember { MutableInteractionSource() }

    Canvas(
        modifier = modifier
            .semantics { contentDescription = appName }
            .clickable(interactionSource = interaction, indication = null) {
                if (progress.isRunning) return@clickable
                vibrate(context)
                scope.launch {
                    progress.animateTo(
                        targetValue = if (progress.value > 0.5f) 0f else 1f,
                        // 关键帧里已经烘进了 easeOut，所以这里必须线性
                        animationSpec = tween(durationMillis = EGG_DURATION_MS, easing = LinearEasing),
                    )
                }
            }
    ) {
        drawSplashIcon(image = image, t = progress.value, cache = cache)
    }
}

private fun vibrate(context: Context) {
    val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Vibrator::class.java)
    }
    if (vibrator == null || !vibrator.hasVibrator()) return
    // 彩蛋的反馈而已，个别机型没给震动权限/被系统策略挡掉时不能崩
    ignoreFailure {
        vibrator.vibrate(VibrationEffect.createOneShot(VIBRATE_MS, VibrationEffect.DEFAULT_AMPLITUDE))
    }
}
