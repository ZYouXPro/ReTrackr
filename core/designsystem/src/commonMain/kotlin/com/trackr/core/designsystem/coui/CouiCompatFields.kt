package com.trackr.core.designsystem.coui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActionScope
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiContentColor
import com.trackr.core.designsystem.theme.TrackrShape

/** 输入框配色：未显式指定的角色按 COUI 主题（卡片底 + 强调描边 + `outlineVariant` 静止描边）解析。 */
@Immutable
data class TextFieldColors(
    val focusedTextColor: Color = Color.Unspecified,
    val unfocusedTextColor: Color = Color.Unspecified,
    val disabledTextColor: Color = Color.Unspecified,
    val errorTextColor: Color = Color.Unspecified,
    val focusedContainerColor: Color = Color.Unspecified,
    val unfocusedContainerColor: Color = Color.Unspecified,
    val disabledContainerColor: Color = Color.Unspecified,
    val errorContainerColor: Color = Color.Unspecified,
    val cursorColor: Color = Color.Unspecified,
    val errorCursorColor: Color = Color.Unspecified,
    val focusedBorderColor: Color = Color.Unspecified,
    val unfocusedBorderColor: Color = Color.Unspecified,
    val disabledBorderColor: Color = Color.Unspecified,
    val errorBorderColor: Color = Color.Unspecified,
    val focusedLabelColor: Color = Color.Unspecified,
    val unfocusedLabelColor: Color = Color.Unspecified,
    val disabledLabelColor: Color = Color.Unspecified,
    val errorLabelColor: Color = Color.Unspecified,
    val focusedPlaceholderColor: Color = Color.Unspecified,
    val unfocusedPlaceholderColor: Color = Color.Unspecified,
    val disabledPlaceholderColor: Color = Color.Unspecified,
    val errorPlaceholderColor: Color = Color.Unspecified,
    val focusedLeadingIconColor: Color = Color.Unspecified,
    val unfocusedLeadingIconColor: Color = Color.Unspecified,
    val disabledLeadingIconColor: Color = Color.Unspecified,
    val errorLeadingIconColor: Color = Color.Unspecified,
    val focusedTrailingIconColor: Color = Color.Unspecified,
    val unfocusedTrailingIconColor: Color = Color.Unspecified,
    val disabledTrailingIconColor: Color = Color.Unspecified,
    val errorTrailingIconColor: Color = Color.Unspecified,
    val focusedSupportingTextColor: Color = Color.Unspecified,
    val unfocusedSupportingTextColor: Color = Color.Unspecified,
    val disabledSupportingTextColor: Color = Color.Unspecified,
    val errorSupportingTextColor: Color = Color.Unspecified,
)

object OutlinedTextFieldDefaults {
    @Composable
    fun colors(
        focusedTextColor: Color = Color.Unspecified,
        unfocusedTextColor: Color = Color.Unspecified,
        disabledTextColor: Color = Color.Unspecified,
        errorTextColor: Color = Color.Unspecified,
        focusedContainerColor: Color = Color.Unspecified,
        unfocusedContainerColor: Color = Color.Unspecified,
        disabledContainerColor: Color = Color.Unspecified,
        errorContainerColor: Color = Color.Unspecified,
        cursorColor: Color = Color.Unspecified,
        errorCursorColor: Color = Color.Unspecified,
        focusedBorderColor: Color = Color.Unspecified,
        unfocusedBorderColor: Color = Color.Unspecified,
        disabledBorderColor: Color = Color.Unspecified,
        errorBorderColor: Color = Color.Unspecified,
        focusedLabelColor: Color = Color.Unspecified,
        unfocusedLabelColor: Color = Color.Unspecified,
        disabledLabelColor: Color = Color.Unspecified,
        errorLabelColor: Color = Color.Unspecified,
        focusedPlaceholderColor: Color = Color.Unspecified,
        unfocusedPlaceholderColor: Color = Color.Unspecified,
        disabledPlaceholderColor: Color = Color.Unspecified,
        errorPlaceholderColor: Color = Color.Unspecified,
        focusedLeadingIconColor: Color = Color.Unspecified,
        unfocusedLeadingIconColor: Color = Color.Unspecified,
        disabledLeadingIconColor: Color = Color.Unspecified,
        errorLeadingIconColor: Color = Color.Unspecified,
        focusedTrailingIconColor: Color = Color.Unspecified,
        unfocusedTrailingIconColor: Color = Color.Unspecified,
        disabledTrailingIconColor: Color = Color.Unspecified,
        errorTrailingIconColor: Color = Color.Unspecified,
        focusedSupportingTextColor: Color = Color.Unspecified,
        unfocusedSupportingTextColor: Color = Color.Unspecified,
        disabledSupportingTextColor: Color = Color.Unspecified,
        errorSupportingTextColor: Color = Color.Unspecified,
    ): TextFieldColors = TextFieldColors(
        focusedTextColor = focusedTextColor,
        unfocusedTextColor = unfocusedTextColor,
        disabledTextColor = disabledTextColor,
        errorTextColor = errorTextColor,
        focusedContainerColor = focusedContainerColor,
        unfocusedContainerColor = unfocusedContainerColor,
        disabledContainerColor = disabledContainerColor,
        errorContainerColor = errorContainerColor,
        cursorColor = cursorColor,
        errorCursorColor = errorCursorColor,
        focusedBorderColor = focusedBorderColor,
        unfocusedBorderColor = unfocusedBorderColor,
        disabledBorderColor = disabledBorderColor,
        errorBorderColor = errorBorderColor,
        focusedLabelColor = focusedLabelColor,
        unfocusedLabelColor = unfocusedLabelColor,
        disabledLabelColor = disabledLabelColor,
        errorLabelColor = errorLabelColor,
        focusedPlaceholderColor = focusedPlaceholderColor,
        unfocusedPlaceholderColor = unfocusedPlaceholderColor,
        disabledPlaceholderColor = disabledPlaceholderColor,
        errorPlaceholderColor = errorPlaceholderColor,
        focusedLeadingIconColor = focusedLeadingIconColor,
        unfocusedLeadingIconColor = unfocusedLeadingIconColor,
        disabledLeadingIconColor = disabledLeadingIconColor,
        errorLeadingIconColor = errorLeadingIconColor,
        focusedTrailingIconColor = focusedTrailingIconColor,
        unfocusedTrailingIconColor = unfocusedTrailingIconColor,
        disabledTrailingIconColor = disabledTrailingIconColor,
        errorTrailingIconColor = errorTrailingIconColor,
        focusedSupportingTextColor = focusedSupportingTextColor,
        unfocusedSupportingTextColor = unfocusedSupportingTextColor,
        disabledSupportingTextColor = disabledSupportingTextColor,
        errorSupportingTextColor = errorSupportingTextColor,
    )
}

/**
 * COUI 风格输入框：保留 M3 `OutlinedTextField` 的完整调用形态（label / placeholder / 前后图标 / 错误态 /
 * supportingText），外观改为 COUI 连续曲率卡片底、强调色聚焦描边，光标走 COUI 强调色。
 * 结构照 M3 的 `BasicTextField(decorationBox = …)` 写法：调用方的 `modifier`（testTag、focusRequester、
 * 可编辑语义）落在 BasicTextField 本身，装饰壳只负责画外框。
 */
@Composable
fun OutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    prefix: (@Composable () -> Unit)? = null,
    suffix: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    interactionSource: MutableInteractionSource? = null,
    shape: Shape = TrackrShape.card,
    colors: TextFieldColors = OutlinedTextFieldDefaults.colors(),
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val scheme = CouiTheme.colorScheme
    val m3 = MaterialTheme.colorScheme

    val containerColor = when {
        !enabled -> colors.disabledContainerColor.takeIf { it.isSpecified } ?: scheme.container
        isError -> colors.errorContainerColor.takeIf { it.isSpecified } ?: scheme.container
        focused -> colors.focusedContainerColor.takeIf { it.isSpecified } ?: scheme.container
        else -> colors.unfocusedContainerColor.takeIf { it.isSpecified } ?: scheme.container
    }
    val borderColor = when {
        !enabled -> colors.disabledBorderColor.takeIf { it.isSpecified } ?: scheme.outlineVariant
        isError -> colors.errorBorderColor.takeIf { it.isSpecified } ?: m3.error
        focused -> colors.focusedBorderColor.takeIf { it.isSpecified } ?: scheme.accent
        else -> colors.unfocusedBorderColor.takeIf { it.isSpecified } ?: scheme.outlineVariant
    }
    val textColor = when {
        !enabled -> colors.disabledTextColor.takeIf { it.isSpecified } ?: scheme.onSurfaceVariant
        isError -> colors.errorTextColor.takeIf { it.isSpecified } ?: scheme.onSurface
        focused -> colors.focusedTextColor.takeIf { it.isSpecified } ?: scheme.onSurface
        else -> colors.unfocusedTextColor.takeIf { it.isSpecified } ?: scheme.onSurface
    }
    val cursorColor = if (isError) {
        colors.errorCursorColor.takeIf { it.isSpecified } ?: m3.error
    } else {
        colors.cursorColor.takeIf { it.isSpecified } ?: scheme.accent
    }
    val labelColor = when {
        !enabled -> colors.disabledLabelColor.takeIf { it.isSpecified } ?: scheme.onSurfaceVariant
        isError -> colors.errorLabelColor.takeIf { it.isSpecified } ?: m3.error
        focused -> colors.focusedLabelColor.takeIf { it.isSpecified } ?: scheme.accent
        else -> colors.unfocusedLabelColor.takeIf { it.isSpecified } ?: scheme.onSurfaceVariant
    }
    val placeholderColor = when {
        !enabled -> colors.disabledPlaceholderColor.takeIf { it.isSpecified } ?: scheme.onSurfaceVariant
        isError -> colors.errorPlaceholderColor.takeIf { it.isSpecified } ?: m3.error
        focused -> colors.focusedPlaceholderColor.takeIf { it.isSpecified } ?: scheme.onSurfaceVariant
        else -> colors.unfocusedPlaceholderColor.takeIf { it.isSpecified } ?: scheme.onSurfaceVariant
    }
    val iconColor = when {
        !enabled -> colors.disabledLeadingIconColor.takeIf { it.isSpecified } ?: scheme.onSurfaceVariant
        isError -> colors.errorLeadingIconColor.takeIf { it.isSpecified } ?: m3.error
        focused -> colors.focusedLeadingIconColor.takeIf { it.isSpecified } ?: scheme.accent
        else -> colors.unfocusedLeadingIconColor.takeIf { it.isSpecified } ?: scheme.onSurfaceVariant
    }
    val supportingColor = when {
        !enabled -> colors.disabledSupportingTextColor.takeIf { it.isSpecified } ?: scheme.onSurfaceVariant
        isError -> colors.errorSupportingTextColor.takeIf { it.isSpecified } ?: m3.error
        else -> colors.unfocusedSupportingTextColor.takeIf { it.isSpecified } ?: scheme.onSurfaceVariant
    }
    val trailingIconColor = when {
        !enabled -> colors.disabledTrailingIconColor.takeIf { it.isSpecified } ?: iconColor
        isError -> colors.errorTrailingIconColor.takeIf { it.isSpecified } ?: iconColor
        focused -> colors.focusedTrailingIconColor.takeIf { it.isSpecified } ?: iconColor
        else -> colors.unfocusedTrailingIconColor.takeIf { it.isSpecified } ?: iconColor
    }
    val borderWidth = if (focused || isError) 1.5.dp else 1.dp
    val textFieldState = rememberTextFieldState(initialText = value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentKeyboardActions by rememberUpdatedState(keyboardActions)
    val syncRef = remember { TextSyncHolder(value) }
    // 外部编程式修改 value 时同步回 textFieldState；仅在 value 真正变化时回写，避免异步流尚未回流前冲掉用户输入
    SideEffect {
        if (value != syncRef.lastExternal) {
            syncRef.lastExternal = value
            syncRef.lastDispatched = value
            if (textFieldState.text.toString() != value) {
                textFieldState.setTextAndPlaceCursorAtEnd(value)
            }
        }
    }
    // 通过 InputTransformation 在编辑事务内同步回调 onValueChange，与旧版 BasicTextField(value, onValueChange) 语义一致
    val syncInputTransformation = remember(textFieldState) {
        InputTransformation {
            val next = asCharSequence().toString()
            if (next != syncRef.lastDispatched) {
                syncRef.lastDispatched = next
                currentOnValueChange(next)
            }
        }
    }
    val lineLimits = if (singleLine) {
        TextFieldLineLimits.SingleLine
    } else {
        TextFieldLineLimits.MultiLine(minHeightInLines = minLines, maxHeightInLines = maxLines)
    }

    BasicTextField(
        state = textFieldState,
        modifier = modifier,
        enabled = enabled,
        readOnly = readOnly,
        inputTransformation = syncInputTransformation,
        textStyle = textStyle.copy(color = textColor),
        keyboardOptions = keyboardOptions,
        onKeyboardAction = { performDefault ->
            val scope = object : KeyboardActionScope {
                override fun defaultKeyboardAction(imeAction: ImeAction) = performDefault()
            }
            val actions = currentKeyboardActions
            val handled = when (keyboardOptions.imeAction) {
                ImeAction.Done -> actions.onDone?.also { it(scope) } != null
                ImeAction.Go -> actions.onGo?.also { it(scope) } != null
                ImeAction.Next -> actions.onNext?.also { it(scope) } != null
                ImeAction.Previous -> actions.onPrevious?.also { it(scope) } != null
                ImeAction.Search -> actions.onSearch?.also { it(scope) } != null
                ImeAction.Send -> actions.onSend?.also { it(scope) } != null
                else -> (actions.onSearch ?: actions.onDone)?.also { it(scope) } != null
            }
            if (!handled) performDefault()
        },
        lineLimits = lineLimits,
        interactionSource = source,
        cursorBrush = SolidColor(cursorColor),
        decorator = { innerTextField ->
            Column(modifier = Modifier) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .clip(shape)
                        .background(containerColor, shape)
                        .border(BorderStroke(borderWidth, borderColor), shape)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (leadingIcon != null) {
                        CompositionLocalProvider(
                            LocalContentColor provides iconColor,
                            LocalCouiContentColor provides iconColor,
                        ) { leadingIcon() }
                        Box(Modifier.width(8.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        if (label != null) {
                            CompositionLocalProvider(
                                LocalContentColor provides labelColor,
                                LocalCouiContentColor provides labelColor,
                            ) {
                                CompositionLocalProvider(LocalTextStyle provides MaterialTheme.typography.labelMedium) {
                                    label()
                                }
                            }
                        }
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (textFieldState.text.isEmpty() && placeholder != null) {
                                CompositionLocalProvider(
                                    LocalContentColor provides placeholderColor,
                                    LocalCouiContentColor provides placeholderColor,
                                ) {
                                    CompositionLocalProvider(LocalTextStyle provides textStyle) {
                                        placeholder()
                                    }
                                }
                            }
                            CompositionLocalProvider(
                                LocalContentColor provides textColor,
                                LocalCouiContentColor provides textColor,
                            ) { innerTextField() }
                        }
                    }
                    if (trailingIcon != null) {
                        Box(Modifier.width(8.dp))
                        CompositionLocalProvider(
                            LocalContentColor provides trailingIconColor,
                            LocalCouiContentColor provides trailingIconColor,
                        ) { trailingIcon() }
                    }
                }
                if (supportingText != null) {
                    CompositionLocalProvider(
                        LocalContentColor provides supportingColor,
                        LocalCouiContentColor provides supportingColor,
                    ) {
                        CompositionLocalProvider(LocalTextStyle provides MaterialTheme.typography.bodySmall) {
                            Box(Modifier.padding(start = 4.dp, top = 4.dp)) { supportingText() }
                        }
                    }
                }
            }
        },
    )
}

internal class TextSyncHolder(initial: String) {
    var lastExternal: String = initial
    var lastDispatched: String = initial
}
