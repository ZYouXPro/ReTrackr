package com.trackr.ui.screens.me

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Footer
import com.itos.coui.layout.Group
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.trackr.core.designsystem.component.CouiPill
import com.trackr.core.designsystem.component.CouiPreference
import com.trackr.core.designsystem.component.TrackrPage
import com.trackr.core.designsystem.coui.AlertDialog
import com.trackr.core.designsystem.coui.Button
import com.trackr.core.designsystem.coui.CircularProgressIndicator
import com.trackr.core.designsystem.coui.Surface
import com.trackr.core.designsystem.coui.TextButton
import com.trackr.core.designsystem.resources.Res
import com.trackr.core.designsystem.resources.action_back
import com.trackr.core.designsystem.resources.action_close
import com.trackr.core.designsystem.resources.action_retry
import com.trackr.core.designsystem.resources.ic_bus
import com.trackr.core.designsystem.resources.ic_check
import com.trackr.core.designsystem.resources.ic_warning
import com.trackr.core.designsystem.theme.TrackrShape
import com.trackr.feature.me.resources.Res as MeRes
import com.trackr.feature.me.resources.me_about_changelog
import com.trackr.feature.me.resources.me_about_check_failed
import com.trackr.feature.me.resources.me_about_check_failed_retry
import com.trackr.feature.me.resources.me_about_check_update
import com.trackr.feature.me.resources.me_about_checking
import com.trackr.feature.me.resources.me_about_data_body
import com.trackr.feature.me.resources.me_about_data_title
import com.trackr.feature.me.resources.me_about_got_it
import com.trackr.feature.me.resources.me_about_latest
import com.trackr.feature.me.resources.me_about_latest_body
import com.trackr.feature.me.resources.me_about_live_body_1
import com.trackr.feature.me.resources.me_about_live_body_2
import com.trackr.feature.me.resources.me_about_live_title
import com.trackr.feature.me.resources.me_about_new_version
import com.trackr.feature.me.resources.me_about_new_version_name
import com.trackr.feature.me.resources.me_about_publish_time
import com.trackr.feature.me.resources.me_about_tap_to_check
import com.trackr.feature.me.resources.me_about_title
import com.trackr.feature.me.resources.me_about_up_to_date
import com.trackr.feature.me.resources.me_about_version
import com.trackr.feature.me.resources.me_about_version_unknown
import com.trackr.feature.me.resources.me_app_name
import com.trackr.feature.me.resources.me_app_name_en
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * 关于页（COUI Demo 设置页风格）：大标题折叠顶栏 + 应用标识 + COUI `Group` 卡片分组。
 */
@Composable
fun AboutScreen(
    state: AboutUiState,
    onEvent: (AboutEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current
    val pageColors = CouiPageDefaults.themeColors()

    TrackrPage(
        title = stringResource(MeRes.string.me_about_title),
        modifier = modifier,
        onBack = { onEvent(AboutEvent.Back) },
        backDescription = stringResource(Res.string.action_back),
    ) {
        // 应用标识：图标 + 名字 + 版本胶囊
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AppIconBadge(size = 104.dp)

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = stringResource(MeRes.string.me_app_name),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = CouiTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = stringResource(MeRes.string.me_app_name_en),
                style = MaterialTheme.typography.bodyMedium,
                letterSpacing = 0.8.sp,
                color = CouiTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            CouiPill(
                text = if (state.versionName.isBlank()) {
                    stringResource(MeRes.string.me_about_version_unknown)
                } else {
                    stringResource(MeRes.string.me_about_version, state.versionName)
                },
                containerColor = CouiTheme.colorScheme.accent.copy(alpha = 0.14f),
                contentColor = CouiTheme.colorScheme.accent,
                textKind = CouiTextKind.ItemSummary,
            )
        }

        Group(title = "应用信息") {
            if (state.canCheckUpdates) {
                UpdateRow(state = state, onClick = { onEvent(AboutEvent.CheckForUpdates) })
                Divider()
            }
            LinkRow(
                title = "ReTrackr",
                value = "zyoux",
                badge = "为我发电",
                onClick = { uriHandler.openUri(AFDIAN_URL) }
            )
            Divider()
            LinkRow(
                title = "UI",
                value = "ItosEO/COUI-Kit",
                onClick = { uriHandler.openUri(COUI_KIT_URL) }
            )
            Divider()
            LinkRow(
                title = "GitHub",
                value = "5151561/Trackr",
                badge = "原作者",
                onClick = { uriHandler.openUri(PROJECT_URL) }
            )
            Divider()
            CouiPreference(title = "友情提醒", value = "完全免费")
        }

        Group(title = "说明") {
            TextBlock(
                title = stringResource(MeRes.string.me_about_data_title),
                body = stringResource(MeRes.string.me_about_data_body)
            )
            if (state.showLiveUpdateNote) {
                Divider()
                TextBlock(
                    title = stringResource(MeRes.string.me_about_live_title),
                    body = stringResource(MeRes.string.me_about_live_body_1) +
                        stringResource(MeRes.string.me_about_live_body_2)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            CouiText(
                text = "Copyright (c) 2026 busonroad contributors",
                kind = CouiTextKind.GroupFooter,
                color = pageColors.disabled,
                textAlign = TextAlign.Center,
            )
        }
    }

    UpdateDialogs(
        update = state.update,
        visible = state.updateDialogVisible,
        onRetry = { onEvent(AboutEvent.CheckForUpdates) },
        onDismiss = { onEvent(AboutEvent.DismissUpdateDialog) }
    )
}

/** 「检查新版本」那一行：检查中转圈，发现新版本给个标签 */
@Composable
private fun UpdateRow(state: AboutUiState, onClick: () -> Unit) {
    val checking = state.update is AboutUpdateUiState.Checking
    val value: String?
    val valueColor: Color?
    when (val update = state.update) {
        is AboutUpdateUiState.Checking -> {
            value = null
            valueColor = null
        }
        is AboutUpdateUiState.HasUpdate -> {
            value = stringResource(MeRes.string.me_about_new_version)
            valueColor = CouiTheme.colorScheme.accent
        }
        is AboutUpdateUiState.UpToDate -> {
            value = stringResource(MeRes.string.me_about_up_to_date)
            valueColor = CouiTheme.colorScheme.accent
        }
        is AboutUpdateUiState.Error -> {
            value = stringResource(MeRes.string.me_about_check_failed_retry)
            valueColor = MaterialTheme.colorScheme.error
        }
        AboutUpdateUiState.Idle -> {
            value = stringResource(MeRes.string.me_about_tap_to_check)
            valueColor = CouiTheme.colorScheme.accent
        }
    }
    CouiPreference(
        title = stringResource(MeRes.string.me_about_check_update),
        onClick = onClick,
        showChevron = false,
        value = value,
        valueColor = valueColor ?: Color.Unspecified,
        trailing = if (checking) {
            {
                Surface(
                    shape = TrackrShape.pill,
                    color = CouiTheme.colorScheme.container,
                    contentColor = CouiTheme.colorScheme.accent,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = CouiTheme.colorScheme.accent
                        )
                        Spacer(Modifier.width(6.dp))
                        CouiText(
                            text = stringResource(MeRes.string.me_about_checking),
                            kind = CouiTextKind.ItemSummary,
                            color = CouiTheme.colorScheme.accent,
                            maxLines = 1,
                        )
                    }
                }
            }
        } else {
            null
        }
    )
}

@Composable
private fun LinkRow(title: String, value: String, badge: String? = null, onClick: () -> Unit) {
    CouiPreference(
        title = title,
        onClick = onClick,
        showChevron = false,
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CouiText(
                    text = value,
                    kind = CouiTextKind.ItemValue,
                    color = CouiTheme.colorScheme.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 16.dp),
                    textAlign = TextAlign.End,
                )
                if (!badge.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    CouiPill(
                        text = badge,
                        containerColor = CouiTheme.colorScheme.accent.copy(alpha = 0.14f),
                        contentColor = CouiTheme.colorScheme.accent,
                    )
                }
            }
        },
    )
}

/** 说明段落：COUI 列表卡片中的标题 + 正文 */
@Composable
private fun TextBlock(title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        CouiText(
            text = title,
            kind = CouiTextKind.ItemTitle,
            color = CouiTheme.colorScheme.onSurface,
            textAlign = TextAlign.Start,
        )
        Spacer(modifier = Modifier.height(4.dp))
        CouiText(
            text = body,
            kind = CouiTextKind.ItemSummary,
            color = CouiTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Start,
        )
    }
}

/** 更新检查的结果弹窗；Idle / Checking 不弹 */
@Composable
private fun UpdateDialogs(
    update: AboutUpdateUiState,
    visible: Boolean,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return
    when (update) {
        is AboutUpdateUiState.HasUpdate -> AlertDialog(
            onDismissRequest = onDismiss,
            icon = {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_bus),
                    contentDescription = stringResource(MeRes.string.me_about_new_version),
                    tint = CouiTheme.colorScheme.accent,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = stringResource(MeRes.string.me_about_new_version_name, update.updateInfo.versionName)
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!update.updateInfo.publishTime.isNullOrBlank()) {
                        Text(
                            text = stringResource(MeRes.string.me_about_publish_time, update.updateInfo.publishTime.toString()),
                            style = MaterialTheme.typography.bodySmall,
                            color = CouiTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = stringResource(MeRes.string.me_about_changelog),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = CouiTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = TrackrShape.badge,
                        color = CouiTheme.colorScheme.container,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = update.updateInfo.changelog,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CouiTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = onDismiss) {
                    Text(stringResource(MeRes.string.me_about_got_it))
                }
            }
        )

        is AboutUpdateUiState.UpToDate -> AlertDialog(
            onDismissRequest = onDismiss,
            icon = {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_check),
                    contentDescription = stringResource(MeRes.string.me_about_latest),
                    tint = CouiTheme.colorScheme.accent,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = stringResource(MeRes.string.me_about_latest)
                )
            },
            text = {
                Text(
                    text = stringResource(MeRes.string.me_about_latest_body, update.currentVersionName)
                )
            },
            confirmButton = {
                TextButton(onClick = onDismiss) { Text(stringResource(MeRes.string.me_about_got_it)) }
            }
        )

        is AboutUpdateUiState.Error -> AlertDialog(
            onDismissRequest = onDismiss,
            icon = {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_warning),
                    contentDescription = stringResource(MeRes.string.me_about_check_failed),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = stringResource(MeRes.string.me_about_check_failed)
                )
            },
            text = {
                Text(
                    text = update.message
                )
            },
            confirmButton = {
                Button(onClick = onRetry) { Text(stringResource(Res.string.action_retry)) }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_close)) }
            }
        )

        AboutUpdateUiState.Idle, AboutUpdateUiState.Checking -> Unit
    }
}
