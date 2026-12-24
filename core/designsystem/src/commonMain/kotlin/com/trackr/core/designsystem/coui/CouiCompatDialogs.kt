package com.trackr.core.designsystem.coui

import android.graphics.Paint
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.effect.CouiContour
import com.itos.coui.effect.CouiContourStyle
import com.itos.coui.effect.LocalCouiContourGlowEnabled
import com.itos.coui.effect.rememberCouiMaterialEffect
import com.itos.coui.menu.rememberCouiMenuBlur
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.rememberCouiTextStyle
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiContentColor
import kotlin.math.max

/**
 * 弹窗操作按钮的角色：由 [AlertDialog] 的 `confirmButton` / `dismissButton` 槽位决定。
 * 兼容层的按钮（`Button` / `TextButton` / `OutlinedButton` / `FilledTonalButton`）看到它后
 * 换成 COUI-Kit Demo 弹窗的等宽胶囊操作按钮：
 * - [Primary]：主题强调色填底白字；
 * - [Secondary]：中性半透明底；
 * - [Destructive]：对齐 COUI-Kit 原厂 `Dialog.kt`，中性半透明底 + 警示红字（不叠蓝底）。
 */
internal enum class DialogActionRole { Primary, Secondary, Destructive }

internal val LocalDialogActionRole = androidx.compose.runtime.staticCompositionLocalOf<DialogActionRole?> { null }

/**
 * COUI-Kit Demo「主题色确认弹窗」（`DialogSample` 的 `primary` 样例）风格的确认弹窗：
 * 保留原 Material 3 `AlertDialog(onDismissRequest, confirmButton, dismissButton, icon, title, text)` 的槽位写法，
 * 外观对齐 Demo：
 * - 底部弹出的 45dp 连续曲率大圆角面板（`CouiDialogDefaults.shape`），左右 16dp、底部 32dp，最大宽 392dp；
 * - 标题 18sp 半粗居中、正文 13sp 次级文字色，颜色取 `CouiDialogDefaults.themeColors(dark)`；
 * - 操作区两个等宽胶囊按钮横排（取消在左、确定在右），高 44dp、边距 16dp、间距 8dp、底部 16dp；
 *   单个操作时占满整行；按钮文字 `CouiTextKind.Button`，确定用主题强调色 `controlAccent` 填底白字；
 * - API 33+ 且有窗口源时使用 COUI 弹窗材质：采样宿主窗口背景 -> 模糊 -> 材质混色 + 轮廓高光；
 * - 低版本 / 主机测试环境退回同色系不透明面板。
 */
@Composable
fun AlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    shape: Shape = CouiDialogDefaults.shape,
    containerColor: Color = Color.Unspecified,
    tonalElevation: Dp = 0.dp,
    properties: DialogProperties = DialogProperties(),
    /** 为 true 时确认按钮改用 COUI 原厂危险操作样式（中性胶囊底 + 警示红字），避免蓝底红字混色。 */
    destructiveConfirm: Boolean = false,
) {
    val dark = CouiTheme.isDark
    val maxDialogHeight = (LocalConfiguration.current.screenHeightDp.dp - 96.dp).coerceAtLeast(240.dp)
    val dialogColors = CouiDialogDefaults.themeColors(dark)
    val resolvedContainer = containerColor.takeIf { it.isSpecified } ?: dialogColors.surface
    val titleColor = dialogColors.title
    val messageColor = dialogColors.message
    val actionColor = dialogColors.action
    val windowBackdrop = rememberCouiWindowBackdrop()
    val material = if (
        !CouiRuntime.isRobolectric &&
        CouiDialogDefaults.isMaterialSupported() &&
        windowBackdrop != null
    ) {
        CouiDialogDefaults.material(dark)
    } else null
    val density = LocalDensity.current
    // 使用 COUI 1/8 降采样 Fast Kawase 模糊（与原厂弹窗/菜单同源），替代全分辨率 28dp(84px) 高斯模糊
    val menuBlur = if (material != null && windowBackdrop != null) {
        rememberCouiMenuBlur(windowBackdrop, resolvedContainer)
    } else {
        null
    }
    // COUI 官方材质着色器（mix + blendMode + 主题染色），与 Demo「主题色确认弹窗」同一套观感
    val materialEffect = if (material != null && Build.VERSION.SDK_INT >= 33 && !CouiRuntime.isRobolectric) {
        rememberCouiMaterialEffect(
            mix = material.mix,
            blend = material.blend,
            blendMode = material.blendMode,
            themeTint = CouiTheme.materialTintFor(dark),
        )
    } else null
    val surfaceEffect = remember(materialEffect) {
        materialEffect?.asComposeRenderEffect()
    }
    // COUI 官方弹窗轮廓光（边缘高光描边）
    val contourEnabled = LocalCouiContourGlowEnabled.current
    val contour = remember(material != null, contourEnabled) {
        if (material != null && contourEnabled && Build.VERSION.SDK_INT >= 33) {
            CouiContour(style = CouiContourStyle.Dialog)
        } else null
    }
    val contourRadiusPx = with(density) {
        (shape as? CouiShape)?.radius?.takeIf { it != Dp.Unspecified }?.toPx() ?: CouiDialogDefaults.cornerRadius.toPx()
    }
    val contourEdgeWeight = (shape as? CouiShape)?.cornerWeight ?: 3f
    val contourPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val blurLayer = rememberGraphicsLayer()
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(220)) }
    var cardCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var outerCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    // 标题 / 正文排版对齐 COUI DialogTitle（18sp 半粗）与 DialogText(Message)（13sp 次级色）。
    val titleStyle = rememberCouiTextStyle(CouiTextKind.SheetTitle).copy(
        color = titleColor,
        textAlign = TextAlign.Center,
    )
    val messageStyle = rememberCouiTextStyle(CouiTextKind.ItemSummary).copy(
        color = messageColor,
        textAlign = TextAlign.Start,
    )

    // 槽位里的原有内容仍会读 `MaterialTheme.colorScheme.*`：这里映射到 COUI 弹窗色板（错误红、强调色等一并跟随）。
    val scheme = CouiTheme.colorScheme
    val baseScheme = MaterialTheme.colorScheme
    val dialogScheme = baseScheme.copy(
        surface = resolvedContainer,
        onSurface = titleColor,
        onSurfaceVariant = messageColor,
        primary = scheme.controlAccent,
        onPrimary = Color.White,
        primaryContainer = scheme.accent.copy(alpha = 0.12f),
        onPrimaryContainer = scheme.accentOnSurface,
        surfaceVariant = scheme.container,
        outline = scheme.onSurfaceVariant,
        outlineVariant = scheme.outlineVariant,
        error = dialogColors.destructive,
        onError = Color.White,
    )

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnBackPress = properties.dismissOnBackPress,
            dismissOnClickOutside = properties.dismissOnClickOutside,
            securePolicy = properties.securePolicy,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = properties.decorFitsSystemWindows,
        ),
    ) {
        val view = LocalView.current
        val window = (view.parent as? DialogWindowProvider)?.window
        SideEffect {
            if (!CouiRuntime.isRobolectric && window != null) {
                window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
                window.setGravity(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
                window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                window.setDimAmount(dialogColors.dimAmount)
                window.setWindowAnimations(0)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { outerCoordinates = it }
                .pointerInput(properties.dismissOnClickOutside) {
                    if (properties.dismissOnClickOutside) {
                        detectTapGestures { point ->
                            val outer = outerCoordinates
                            val card = cardCoordinates
                            if (outer != null && card != null && outer.isAttached && card.isAttached &&
                                !Rect(0f, 0f, card.size.width.toFloat(), card.size.height.toFloat())
                                    .contains(card.localPositionOf(outer, point))
                            ) {
                                onDismissRequest()
                            }
                        }
                    }
                }
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            // 外层只记录静止位置的锚点坐标；入场位移只作用于内层卡片，材质采样与卡片视觉位置对齐
            Box(
                modifier = modifier
                    .widthIn(min = 280.dp, max = 392.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxDialogHeight)
                    .onGloballyPositioned { cardCoordinates = it },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            translationY = (1f - progress.value) * size.height
                            alpha = progress.value
                        }
                        .clip(shape)
                        .drawWithCache {
                            // 轮廓光着色器只在尺寸 / 密度 / 深浅色变化时更新，入场动画每帧零着色器重建
                            val hasContour = contour != null && Build.VERSION.SDK_INT >= 33 &&
                                size.width > 0f && size.height > 0f
                            if (hasContour) {
                                contourPaint.shader = contour.shader(
                                    size,
                                    this.density,
                                    contourRadiusPx,
                                    contourEdgeWeight,
                                    Color.Transparent,
                                    if (dark) .03f else .4f,
                                    if (dark) .3f else .6f,
                                    1f,
                                    (if (dark) 2f else 4f) * this.density,
                                )
                            }
                            val recordingDensity = Density(this.density, fontScale)
                            val w = size.width.toInt().coerceAtLeast(1)
                            val h = size.height.toInt().coerceAtLeast(1)
                            onDrawBehind {
                                val target = cardCoordinates
                                val canSample = Build.VERSION.SDK_INT >= 33 && menuBlur != null &&
                                    surfaceEffect != null && target != null && target.isAttached &&
                                    size.width > 0f && size.height > 0f
                                if (canSample) {
                                    // 背景层：1/8 降采样 Fast Kawase 模糊 -> COUI 材质混色；不读取 progress.value，
                                    // 220ms 入场位移期间直接复用硬件层零重录
                                    blurLayer.renderEffect = surfaceEffect
                                    blurLayer.record(recordingDensity, layoutDirection, IntSize(w, h)) {
                                        menuBlur.draw(this, target)
                                    }
                                    drawLayer(blurLayer)
                                } else {
                                    drawRect(resolvedContainer)
                                }
                                if (hasContour) {
                                    drawIntoCanvas { canvas ->
                                        canvas.nativeCanvas.drawRect(0f, 0f, size.width, size.height, contourPaint)
                                    }
                                }
                            }
                        },
                ) {
                    MaterialTheme(colorScheme = dialogScheme) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (icon != null) {
                                Box(
                                    Modifier.fillMaxWidth()
                                        .padding(top = CouiDialogDefaults.titleTop, bottom = 8.dp)
                                        .padding(horizontal = CouiDialogDefaults.contentPadding),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CompositionLocalProvider(
                                        LocalContentColor provides titleColor,
                                        LocalCouiContentColor provides titleColor,
                                    ) { icon() }
                                }
                            }
                            if (title != null) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            start = CouiDialogDefaults.contentPadding,
                                            end = CouiDialogDefaults.contentPadding,
                                            top = if (icon != null) 0.dp else CouiDialogDefaults.titleTop,
                                            bottom = CouiDialogDefaults.titleBottom,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CompositionLocalProvider(
                                        LocalContentColor provides titleColor,
                                        LocalCouiContentColor provides titleColor,
                                    ) {
                                        ProvideTextStyle(titleStyle) { title() }
                                    }
                                }
                            }
                            if (text != null) {
                                Box(
                                    Modifier
                                        .weight(1f, fill = false)
                                        .fillMaxWidth()
                                        .padding(
                                            start = CouiDialogDefaults.contentPadding,
                                            end = CouiDialogDefaults.contentPadding,
                                            top = if (title != null) 0.dp else CouiDialogDefaults.messageTopWithoutTitle,
                                            bottom = if (title != null) CouiDialogDefaults.messageBottom else CouiDialogDefaults.messageBottomWithoutTitle,
                                        ),
                                ) {
                                    CompositionLocalProvider(
                                        LocalContentColor provides messageColor,
                                        LocalCouiContentColor provides messageColor,
                                    ) {
                                        ProvideTextStyle(messageStyle) { text() }
                                    }
                                }
                            }
                            // 操作区：与 COUI `DialogActions` 一致——左右 16dp、按钮间距 8dp、上 4dp、下 16dp，
                            // 每个按钮等分宽度、最小高 44dp。取消在左（中性半透明底）、确定在右（主题强调色填底白字）。
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = CouiDialogDefaults.buttonEdgePadding,
                                        end = CouiDialogDefaults.buttonEdgePadding,
                                        top = CouiDialogDefaults.buttonTopPadding,
                                        bottom = CouiDialogDefaults.buttonBottomPadding,
                                    ),
                                horizontalArrangement = Arrangement.spacedBy(CouiDialogDefaults.buttonInsidePadding * 2),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (dismissButton != null) {
                                    Box(Modifier.weight(1f)) {
                                        CompositionLocalProvider(
                                            LocalDialogActionRole provides DialogActionRole.Secondary,
                                            LocalContentColor provides actionColor,
                                            LocalCouiContentColor provides actionColor,
                                        ) { dismissButton() }
                                    }
                                }
                                Box(Modifier.weight(1f)) {
                                    val confirmRole = when {
                                        destructiveConfirm -> DialogActionRole.Destructive
                                        dismissButton != null -> DialogActionRole.Primary
                                        else -> DialogActionRole.Secondary
                                    }
                                    val confirmContentColor = if (destructiveConfirm) dialogColors.destructive else actionColor
                                    CompositionLocalProvider(
                                        LocalDialogActionRole provides confirmRole,
                                        LocalContentColor provides confirmContentColor,
                                        LocalCouiContentColor provides confirmContentColor,
                                    ) { confirmButton() }
                                }
                            }
                        }
                    }

                }
            }
        }
    }
}
