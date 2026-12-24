package com.trackr.core.designsystem.theme

import android.content.Context
import android.os.Build
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.trackr.core.model.SystemThemeSeed
import com.trackr.core.model.ThemeColorSource
import com.trackr.core.model.ThemeColors
import com.itos.coui.theme.CouiPresets

/**
 * 实时通知（流体云 / 实时活动）用的主题色快照，ARGB 整数，方便通知和厂商协议直接用。
 *
 * @property primary 进度条已行驶线段、已过站标点的颜色
 * @property accentBg 通知强调色（染色通知的底色 / 非染色通知的图标强调色），要够深保证前景可读
 * @property trackColor 进度条未行驶站点的颜色
 */
data class ThemeAccentColors(
    val primary: Int,
    val accentBg: Int,
    val trackColor: Int,
)

/**
 * 按 App 当前主题设置（预设 / 自定义 / 跟随系统）算出通知里要用的强调色。
 *
 * 开启「使用 Material 主题配色」时与 App 内 [rememberThemeColorScheme] 完全同一套规则：
 * 预设 / 自定义走 materialkolor 生成，跟随系统走系统动态取色（Android 12+）；
 * 未开启时使用 COUI-Kit 原生标准蓝（`CouiPresets` 的 accent）。
 * 调用方自己负责传进当前深浅色状态。
 */
fun notificationThemeAccent(context: Context, colors: ThemeColors, dark: Boolean): ThemeAccentColors {
    // 不使用 Material 取色时，App 走 COUI-Kit 原生配色：通知线段直接用 COUI 标准蓝（浅色 Day.BLUE / 深色 Night.BLUE）
    if (!colors.useMaterialColors) {
        val preset = if (dark) CouiPresets.Dark else CouiPresets.Light
        return ThemeAccentColors(
            primary = preset.accent.toArgb(),
            accentBg = preset.accent.toArgb(),
            trackColor = preset.onSurfaceVariant.copy(alpha = 0.35f).toArgb(),
        )
    }
    val scheme = if (
        colors.source == ThemeColorSource.System &&
        colors.followSystem &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    ) {
        (if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)).withCardSurfaces(dark)
    } else {
        val seed = when (colors.source) {
            ThemeColorSource.System -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val res = when (colors.systemSeed) {
                        SystemThemeSeed.Primary -> android.R.color.system_accent1_500
                        SystemThemeSeed.Secondary -> android.R.color.system_accent2_500
                        SystemThemeSeed.Tertiary -> android.R.color.system_accent3_500
                    }
                    Color(context.getColor(res))
                } else {
                    Color(0xFF000000L or colors.preset.rgb.toLong())
                }
            }
            ThemeColorSource.Preset -> Color(0xFF000000L or colors.preset.rgb.toLong())
            ThemeColorSource.Custom -> Color(0xFF000000L or colors.normalized().customRgb.toLong())
        }
        generatedThemeColorScheme(seed, colors.style, dark)
    }
    return ThemeAccentColors(
        primary = scheme.primary.toArgb(),
        // 深色主题下 primary 是浅色（如樱粉 #FFB0CB），当染色通知底色会变成浅底浅字；
        // 用 primaryContainer 这种深一档的容器色，系统配出来的前景才看得清（issue #31）。
        accentBg = (if (dark) scheme.primaryContainer else scheme.primary).toArgb(),
        trackColor = scheme.outlineVariant.toArgb(),
    )
}
