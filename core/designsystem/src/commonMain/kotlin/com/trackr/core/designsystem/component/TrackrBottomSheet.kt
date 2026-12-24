package com.trackr.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import com.itos.coui.sheet.CouiSheetButton
import com.trackr.core.designsystem.coui.BottomSheetDefaults
import com.trackr.core.designsystem.coui.ModalBottomSheet
import com.trackr.core.designsystem.coui.SheetState
import com.trackr.core.designsystem.coui.SheetValue
import com.trackr.core.designsystem.coui.rememberBottomSheetState
import com.trackr.core.designsystem.resources.Res
import com.trackr.core.designsystem.resources.action_close
import com.trackr.core.designsystem.resources.action_done
import com.trackr.core.designsystem.theme.TrackrShape
import org.jetbrains.compose.resources.stringResource

/**
 * 统一规范封装的底部弹窗（COUI-Kit Demo 的 sheet 面板样例风格）：
 * - 面板自带拖动条、下拉拖动关闭、点外/返回关闭、API 33+ 模糊材质；
 * - 顶部工具栏：左上角「关闭」、居中标题（`CouiTextKind.SheetTitle`）、右上角「完成」（默认收起面板，也可传 [onDone] 自定义提交动作）；
 * - 正文默认自行处理安全区（COUI 面板已处理导航栏 / 输入法）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackrBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Expanded,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    ),
    title: String? = null,
    closeLabel: String? = null,
    onClose: (() -> Unit)? = null,
    doneLabel: String? = null,
    onDone: (() -> Unit)? = null,
    doneEnabled: Boolean = true,
    trailingButton: CouiSheetButton? = null,
    shape: Shape = TrackrShape.sheet,
    containerColor: Color = BottomSheetDefaults.ContainerColor,
    contentColor: Color = contentColorFor(containerColor),
    tonalElevation: Dp = BottomSheetDefaults.Elevation,
    scrimColor: Color = BottomSheetDefaults.ScrimColor,
    dragHandle: @Composable (() -> Unit)? = { BottomSheetDefaults.DragHandle() },
    applySystemPaddings: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val defaultClose = stringResource(Res.string.action_close)
    val defaultDone = stringResource(Res.string.action_done)
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        shape = shape,
        containerColor = containerColor,
        contentColor = contentColor,
        tonalElevation = tonalElevation,
        scrimColor = scrimColor,
        dragHandle = dragHandle,
        title = title,
        closeLabel = closeLabel ?: if (title != null) defaultClose else null,
        onClose = onClose,
        doneLabel = if (trailingButton != null) null else (doneLabel ?: if (title != null) defaultDone else null),
        onDone = onDone,
        doneEnabled = doneEnabled,
        trailingButton = trailingButton,
    ) {
        if (applySystemPaddings) {
            // COUI BottomSheet 自身已处理导航栏与输入法安全区，这里只负责铺满宽度，避免重复留白
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        } else {
            content()
        }
    }
}
