package com.trackr.ui.screens.me

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Footer
import com.itos.coui.layout.Group
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.trackr.core.designsystem.component.TrackrBottomActionBar
import com.trackr.core.designsystem.component.TrackrPage
import com.trackr.core.designsystem.coui.Button
import com.trackr.core.designsystem.coui.OutlinedTextField
import com.trackr.core.designsystem.coui.TextButton
import com.trackr.core.designsystem.resources.Res
import com.trackr.core.designsystem.resources.action_back
import com.trackr.core.designsystem.resources.action_clear
import com.trackr.core.designsystem.resources.action_copy
import com.trackr.core.designsystem.resources.ic_chevron_right
import com.trackr.feature.me.resources.Res as MeRes
import com.trackr.feature.me.resources.me_amap_android_key
import com.trackr.feature.me.resources.me_amap_android_key_hint
import com.trackr.feature.me.resources.me_amap_bind_title
import com.trackr.feature.me.resources.me_amap_copy_both
import com.trackr.feature.me.resources.me_amap_intro_1
import com.trackr.feature.me.resources.me_amap_intro_2
import com.trackr.feature.me.resources.me_amap_intro_3
import com.trackr.feature.me.resources.me_amap_open_console
import com.trackr.feature.me.resources.me_amap_package
import com.trackr.feature.me.resources.me_amap_save
import com.trackr.feature.me.resources.me_amap_sha1
import com.trackr.feature.me.resources.me_amap_title
import com.trackr.feature.me.resources.me_amap_unreadable
import com.trackr.feature.me.resources.me_amap_web_key_hint
import com.trackr.feature.me.resources.me_amap_web_key_optional
import com.trackr.ui.platform.plainTextClipEntry
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * 高德 Key 子页（COUI Demo 设置页风格）：大标题折叠顶栏 + COUI `Group` 卡片 + 底部保存按钮。
 */
@Composable
fun AmapKeyScreen(
    state: AmapKeyUiState,
    onEvent: (AmapKeyEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboard.current
    val clipboardScope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val pageColors = com.itos.coui.layout.CouiPageDefaults.themeColors()

    fun copy(text: String, what: String) {
        clipboardScope.launch { clipboard.setClipEntry(plainTextClipEntry(text)) }
        onEvent(AmapKeyEvent.Copied(what))
    }

    TrackrPage(
        title = stringResource(MeRes.string.me_amap_title),
        modifier = modifier,
        onBack = { onEvent(AmapKeyEvent.Back) },
        backDescription = stringResource(Res.string.action_back),
        bottomBar = {
            TrackrBottomActionBar {
                Button(
                    onClick = { onEvent(AmapKeyEvent.Save) },
                    enabled = state.canSave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("btn_amap_key_save")
                ) {
                    Text(stringResource(MeRes.string.me_amap_save))
                }
            }
        },
        snackbarHost = { MeMessageHost(state.userMessages) { onEvent(AmapKeyEvent.MessageShown(it)) } },
    ) {
        Footer(
            text = stringResource(MeRes.string.me_amap_intro_1) +
                stringResource(MeRes.string.me_amap_intro_2) +
                stringResource(MeRes.string.me_amap_intro_3),
            color = pageColors.summary,
        )

        Group(title = stringResource(MeRes.string.me_amap_bind_title)) {
            IdentityRow(
                label = stringResource(MeRes.string.me_amap_package),
                value = state.appId,
                onCopy = { copy(state.appId, "包名") }
            )
            if (state.showAndroidSlot) {
                Divider()
                IdentityRow(
                    label = stringResource(MeRes.string.me_amap_sha1),
                    value = state.sha1?.takeIf { it.isNotBlank() } ?: stringResource(MeRes.string.me_amap_unreadable),
                    onCopy = state.sha1?.takeIf { it.isNotBlank() }?.let { sha1 ->
                        { copy(sha1, "SHA-1") }
                    }
                )
            }
            Divider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (state.showAndroidSlot) {
                    TextButton(
                        onClick = {
                            val text = buildString {
                                append("包名：${state.appId}")
                                state.sha1?.takeIf { it.isNotBlank() }?.let { append("\nSHA-1：$it") }
                            }
                            copy(text, "包名和 SHA-1")
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("btn_copy_pkg_sha1")
                    ) {
                        Text(stringResource(MeRes.string.me_amap_copy_both), style = MaterialTheme.typography.labelSmall)
                    }
                }
                TextButton(
                    onClick = {
                        runCatching { uriHandler.openUri(AMAP_CONSOLE_URL) }
                            .onFailure { onEvent(AmapKeyEvent.OpenConsoleFailed) }
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("btn_open_amap_console")
                ) {
                    Text(stringResource(MeRes.string.me_amap_open_console), style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        if (state.showAndroidSlot) {
            Group {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    OutlinedTextField(
                        value = state.androidInput,
                        onValueChange = { onEvent(AmapKeyEvent.EditAndroidKey(it)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_amap_android_key"),
                        label = { Text(stringResource(MeRes.string.me_amap_android_key)) },
                        placeholder = { Text(stringResource(MeRes.string.me_amap_android_key_hint)) },
                        isError = !state.androidKeyValid,
                        supportingText = {
                            Text(text = state.androidHint, style = MaterialTheme.typography.labelSmall)
                        },
                        trailingIcon = {
                            if (state.androidInput.isNotEmpty()) {
                                TextButton(onClick = { onEvent(AmapKeyEvent.EditAndroidKey("")) }) {
                                    Text(stringResource(Res.string.action_clear), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        },
                        singleLine = true
                    )
                }
            }
        }

        Group {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                OutlinedTextField(
                    value = state.webInput,
                    onValueChange = { onEvent(AmapKeyEvent.EditWebKey(it)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_amap_web_key"),
                    label = { Text(stringResource(MeRes.string.me_amap_web_key_optional)) },
                    placeholder = { Text(stringResource(MeRes.string.me_amap_web_key_hint)) },
                    isError = !state.webKeyValid,
                    supportingText = {
                        Text(text = state.webHint, style = MaterialTheme.typography.labelSmall)
                    },
                    trailingIcon = {
                        if (state.webInput.isNotEmpty()) {
                            TextButton(onClick = { onEvent(AmapKeyEvent.EditWebKey("")) }) {
                                Text(stringResource(Res.string.action_clear), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    },
                    singleLine = true
                )
            }
        }

        if (state.privacyConsented) {
            Group {
                CouiText(
                    text = "撤回高德隐私授权",
                    kind = CouiTextKind.ItemTitle,
                    color = CouiTheme.colorScheme.accent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_revoke_amap_privacy")
                        .clickable { onEvent(AmapKeyEvent.RevokePrivacy) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    textAlign = TextAlign.Start,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = vectorResource(Res.drawable.ic_chevron_right),
                contentDescription = null,
                tint = pageColors.summary,
                modifier = Modifier.padding(end = 6.dp).width(16.dp)
            )
            CouiText(
                text = state.statusText,
                kind = CouiTextKind.GroupFooter,
                color = pageColors.summary,
                textAlign = TextAlign.Start,
            )
        }
    }
}

/** 一行「标签 + 等宽值 + 复制按钮」 */
@Composable
private fun IdentityRow(
    label: String,
    value: String,
    onCopy: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            CouiText(
                text = label,
                kind = CouiTextKind.GroupTitle,
                color = CouiTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Start,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = CouiTheme.colorScheme.onSurface
            )
        }
        if (onCopy != null) {
            TextButton(onClick = onCopy) {
                Text(stringResource(Res.string.action_copy), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
