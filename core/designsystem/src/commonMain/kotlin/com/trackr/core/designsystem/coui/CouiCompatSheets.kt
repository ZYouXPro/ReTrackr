@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.trackr.core.designsystem.coui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.SecureFlagPolicy
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.shape.CouiShape
import com.itos.coui.sheet.BottomSheet as CouiBottomSheet
import com.itos.coui.sheet.CouiSheetButton
import com.itos.coui.sheet.CouiSheetDefaults
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme

/** 兼容 M3 `SheetValue` 的取值；COUI 面板只有收起 / 展开两态（半展开按展开处理）。 */
enum class SheetValue {
    Hidden,
    PartiallyExpanded,
    Expanded,
}

/** 底部面板窗口属性（保留 M3 类型，实际由 COUI 面板的 Dialog 接管）。 */
class ModalBottomSheetProperties(
    val securePolicy: SecureFlagPolicy = SecureFlagPolicy.Inherit,
    val isFocusable: Boolean = true,
    val shouldDismissOnBackPress: () -> Boolean = { true },
)

object BottomSheetDefaults {
    /** 交给 COUI 面板按自身材质取色，不在调用层覆盖。 */
    val ContainerColor: Color
        @Composable get() = Color.Unspecified

    val Elevation: Dp = 0.dp

    val ScrimColor: Color
        @Composable get() = Color.Unspecified

    val SheetMaxWidth: Dp = CouiSheetDefaults.maxWidth

    @Composable
    fun DragHandle(
        modifier: Modifier = Modifier,
        width: Dp = 0.dp,
    ) {
        // COUI 面板自带顶部留白与回弹区，不再额外绘制 M3 的短横线。
        Box(modifier = modifier.size(0.dp))
    }
}

/**
 * COUI 底部面板的显隐状态。保留 `rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = ...)` 的旧写法：
 * 传入 [SheetValue.Hidden] 时先收起，宿主把它交给 [ModalBottomSheet] 后由面板按自身动画展开；调用 [hide] 收起。
 */
@Stable
class SheetState internal constructor(
    initialValue: SheetValue,
    internal val visibleState: MutableState<Boolean>,
) {
    var currentValue: SheetValue by mutableStateOf(initialValue)
        private set

    val isVisible: Boolean
        get() = visibleState.value

    suspend fun show() {
        visibleState.value = true
        currentValue = SheetValue.Expanded
    }

    suspend fun hide() {
        visibleState.value = false
        currentValue = SheetValue.Hidden
    }

    fun snapTo(targetValue: SheetValue) {
        visibleState.value = targetValue != SheetValue.Hidden
        currentValue = targetValue
    }

    internal fun onDismissRequested() {
        visibleState.value = false
        currentValue = SheetValue.Hidden
    }
}

@Composable
fun rememberBottomSheetState(
    initialValue: SheetValue = SheetValue.Hidden,
    enabledValues: Set<SheetValue> = setOf(SheetValue.Hidden, SheetValue.PartiallyExpanded, SheetValue.Expanded),
): SheetState {
    val visible = remember { mutableStateOf(initialValue != SheetValue.Hidden) }
    return remember { SheetState(initialValue, visible) }
}

/**
 * 面板退场弹簧的大致时长（COUI `CouiSheetMotion` 的 response 约 0.18~0.37s，临界阻尼收敛约 0.4s）：
 * 等退场动画播完再把关闭回调交给宿主移除面板，避免一点关闭就被宿主直接销毁组合、动画来不及播。
 */
private const val SheetExitAnimationMillis = 420L

/**
 * 面板内的「选了就关」入口：由 [ModalBottomSheet] 提供。
 * 点击条目后先收起面板并播完退场动画，再回调宿主（`onSelect` 等）；不在面板内时直接执行。
 */
val LocalSheetDismissAction = staticCompositionLocalOf<((() -> Unit) -> Unit)?> { null }

@Composable
fun rememberSheetDismissThen(): (() -> Unit) -> Unit {
    val provided = LocalSheetDismissAction.current
    val fallback: (() -> Unit) -> Unit = remember { { it() } }
    return provided ?: fallback
}

/**
 * COUI 底部面板（原 Material 3 `ModalBottomSheet`）：大圆角面板、下拉 / 返回 / 点外关闭；
 * API 33+ 且根部提供 `ProvideCouiMenuBackdrop` 时自动启用模糊材质，否则退回 COUI 同色系不透明面板。
 *
 * 面板顶部工具栏与 COUI-Kit Demo 的 sheet 样例一致：左上角关闭按钮、居中标题、右上角完成按钮，
 * 由 COUI `BottomSheet` 自带的 `leadingButton` / `titleContent` / `trailingButton` 渲染
 *（标题用 `CouiTextKind.SheetTitle`，`SheetToolbar` 自动保窗口居中）。
 * 主机测试环境改用同布局的简易工具栏，避开本地图形后端的着色器限制。
 */
@Composable
fun ModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberBottomSheetState(initialValue = SheetValue.Expanded),
    sheetMaxWidth: Dp = CouiSheetDefaults.maxWidth,
    shape: Shape? = null,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    tonalElevation: Dp = BottomSheetDefaults.Elevation,
    scrimColor: Color = Color.Unspecified,
    dragHandle: (@Composable () -> Unit)? = null,
    contentWindowInsets: (@Composable () -> androidx.compose.foundation.layout.WindowInsets)? = null,
    properties: ModalBottomSheetProperties = ModalBottomSheetProperties(),
    title: String? = null,
    closeLabel: String? = null,
    onClose: (() -> Unit)? = null,
    doneLabel: String? = null,
    onDone: (() -> Unit)? = null,
    doneEnabled: Boolean = true,
    /** 自定义右上角按钮（如 More 图标 + 弹出菜单）；非空时替代默认「完成」按钮。 */
    trailingButton: CouiSheetButton? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dark = CouiTheme.isDark
    // 与 M3 一致：面板进入组合即展开（初始 SheetValue.Hidden 只表示「还没开始播展开动画」）。
    LaunchedEffect(sheetState) {
        if (!sheetState.isVisible && sheetState.currentValue == SheetValue.Hidden) {
            sheetState.show()
        }
    }
    val scope = rememberCoroutineScope()
    val currentOnDismiss by rememberUpdatedState(onDismissRequest)
    var dismissRequested by remember { mutableStateOf(false) }
    // 暂停调用宿主：只先把 COUI 面板的 visible 置 false 播退场动画，动画播完再回调宿主销毁面板。
    // 主机测试里没有真实帧时钟、面板隐藏会直接摘掉内容，直接执行后续回调（与修复前的同步行为一致）。
    val isRobolectricHost = CouiRuntime.isRobolectric
    val dismissWithAnimation: (() -> Unit) -> Unit = remember(scope, sheetState, isRobolectricHost) {
        { after ->
            if (isRobolectricHost) {
                after()
            } else if (!dismissRequested) {
                dismissRequested = true
                sheetState.onDismissRequested()
                scope.launch {
                    delay(SheetExitAnimationMillis)
                    dismissRequested = false
                    currentOnDismiss()
                    after()
                }
            }
        }
    }
    val dismissSheet: () -> Unit = { dismissWithAnimation {} }
    // 关闭 / 完成：宿主传了自定义动作就先播完退场动画再执行，否则直接收起面板
    val closeAction: () -> Unit = { if (onClose != null) dismissWithAnimation { onClose() } else dismissSheet() }
    val doneAction: () -> Unit = { if (onDone != null) dismissWithAnimation { onDone() } else dismissSheet() }
    val robolectric = CouiRuntime.isRobolectric
    val baseColors = CouiDialogDefaults.themeColors(dark)
    val resolvedColors = if (containerColor.isSpecified && containerColor != Color.Unspecified) {
        baseColors.copy(surface = containerColor)
    } else {
        baseColors
    }
    val hasToolbar = title != null || closeLabel != null || doneLabel != null || trailingButton != null
    // 主机测试关闭模糊材质（本地图形后端跑不了 AGSL），真机走 COUI 默认模糊材质
    val windowBackdrop = rememberCouiWindowBackdrop()
    val material = if (
        !robolectric && CouiDialogDefaults.isMaterialSupported() && windowBackdrop != null
    ) {
        CouiSheetDefaults.material(dark)
    } else null
    if (robolectric && hasToolbar) {
        // 主机测试：无着色器的同布局工具栏（左关闭 / 居中标题 / 右完成）叠在正文上方
        CompositionLocalProvider(LocalSheetDismissAction provides dismissWithAnimation) {
        CouiBottomSheet(
            modifier = modifier,
            visible = sheetState.visibleState,
            onDismissRequest = dismissSheet,
            dark = dark,
            draggable = true,
            dismissOnClickOutside = true,
            colors = resolvedColors,
            material = null,
            showDragHandle = true,
            scrollableContent = false,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (closeLabel != null) {
                    CouiText(
                        text = closeLabel,
                        kind = CouiTextKind.Button,
                        color = resolvedColors.action,
                        modifier = Modifier.clickable(role = Role.Button) { closeAction() },
                    )
                }
                if (title != null) {
                    CouiText(
                        text = title,
                        kind = CouiTextKind.SheetTitle,
                        color = resolvedColors.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Box(Modifier.weight(1f))
                }
                if (trailingButton != null) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = trailingButton.modifier
                                .size(40.dp)
                                .clickable(enabled = trailingButton.enabled, role = Role.Button) {
                                    trailingButton.onClick()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            val iconContent = trailingButton.icon
                            val labelText = trailingButton.label
                            if (iconContent != null) {
                                iconContent()
                            } else if (labelText != null) {
                                CouiText(
                                    text = labelText,
                                    kind = CouiTextKind.Button,
                                    color = if (trailingButton.enabled) resolvedColors.action else resolvedColors.disabledAction,
                                )
                            }
                        }
                        trailingButton.popupContent?.invoke()
                    }
                } else if (doneLabel != null) {
                    CouiText(
                        text = doneLabel,
                        kind = CouiTextKind.Button,
                        color = if (doneEnabled) resolvedColors.action else resolvedColors.disabledAction,
                        modifier = Modifier.clickable(enabled = doneEnabled, role = Role.Button) { doneAction() },
                    )
                }
            }
            content()
        }
        }
    } else {
        val leading = closeLabel?.let { label ->
            CouiSheetButton(
                label = label,
                onClick = { closeAction() },
                modifier = Modifier.widthIn(max = 104.dp),
            )
        }
        val trailing = trailingButton ?: doneLabel?.let { label ->
            CouiSheetButton(
                label = label,
                enabled = doneEnabled,
                onClick = { doneAction() },
                modifier = Modifier.widthIn(max = 104.dp),
            )
        }
        val titleContent: (@Composable () -> Unit)? = title?.let { text ->
            {
                CouiText(
                    text = text,
                    kind = CouiTextKind.SheetTitle,
                    color = resolvedColors.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
        // 与 COUI-Kit Demo 的 sheet 面板页默认一致：模糊材质（API 33+ 且有窗口源时自动启用）、
        // 支持下拉拖动关闭、显示拖动条、顶部工具栏左关闭 / 居中标题 / 右完成。
        CompositionLocalProvider(LocalSheetDismissAction provides dismissWithAnimation) {
        CouiBottomSheet(
            modifier = modifier,
            visible = sheetState.visibleState,
            onDismissRequest = dismissSheet,
            dark = dark,
            draggable = true,
            dismissOnClickOutside = true,
            colors = resolvedColors,
            material = material,
            showDragHandle = true,
            scrollableContent = false,
            leadingButton = leading,
            titleContent = titleContent,
            trailingButton = trailing,
            content = content,
        )
        }
    }
}

/** COUI 面板大圆角形状，供自定义面板复用。 */
internal val CouiSheetShape: Shape = CouiShape(32.dp, 3f)
