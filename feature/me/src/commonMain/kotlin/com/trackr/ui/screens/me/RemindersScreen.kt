@file:OptIn(ExperimentalMaterial3Api::class)

package com.trackr.ui.screens.me

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Footer
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.trackr.core.designsystem.component.CouiPill
import com.trackr.core.designsystem.component.ExpressiveCard
import com.trackr.core.designsystem.component.TrackrPage
import com.trackr.core.designsystem.coui.HorizontalDivider
import com.trackr.core.designsystem.coui.LargeTopAppBar
import com.trackr.core.designsystem.coui.ModalBottomSheet
import com.trackr.core.designsystem.coui.Scaffold
import com.trackr.core.designsystem.coui.SheetValue
import com.trackr.core.designsystem.coui.Surface
import com.trackr.core.designsystem.coui.Switch
import com.trackr.core.designsystem.coui.TextButton
import com.trackr.core.designsystem.coui.TopAppBarDefaults
import com.trackr.core.designsystem.coui.rememberBottomSheetState
import com.trackr.core.designsystem.resources.Res
import com.trackr.core.designsystem.resources.ic_chevron_right
import com.trackr.core.designsystem.resources.ic_clock
import com.trackr.core.designsystem.resources.ic_plus
import com.trackr.core.designsystem.resources.ic_warning
import com.trackr.core.designsystem.theme.TrackrShape
import com.trackr.ui.components.LocalRemindersAddRequest
import com.trackr.core.designsystem.theme.TrackrTheme
import com.trackr.core.model.ScheduledReminder
import com.trackr.feature.me.resources.Res as MeRes
import com.trackr.feature.me.resources.me_reminder_go_settings
import com.trackr.feature.me.resources.reminders_active_count
import com.trackr.feature.me.resources.reminders_auto_track_chip
import com.trackr.feature.me.resources.reminders_auto_track_end_chip
import com.trackr.feature.me.resources.reminders_countdown_days
import com.trackr.feature.me.resources.reminders_countdown_hours_mins
import com.trackr.feature.me.resources.reminders_countdown_mins
import com.trackr.feature.me.resources.reminders_countdown_soon
import com.trackr.feature.me.resources.reminders_empty_body
import com.trackr.feature.me.resources.reminders_empty_from_favorites
import com.trackr.feature.me.resources.reminders_empty_title
import com.trackr.feature.me.resources.reminders_exact_alarm_body
import com.trackr.feature.me.resources.reminders_exact_alarm_title
import com.trackr.feature.me.resources.reminders_fab_add
import com.trackr.feature.me.resources.reminders_next_label
import com.trackr.feature.me.resources.reminders_next_today
import com.trackr.feature.me.resources.reminders_next_tomorrow
import com.trackr.feature.me.resources.reminders_next_weekday
import com.trackr.feature.me.resources.reminders_none_active
import com.trackr.feature.me.resources.reminders_notify_only_chip
import com.trackr.feature.me.resources.reminders_notify_permission_body
import com.trackr.feature.me.resources.reminders_notify_permission_title
import com.trackr.feature.me.resources.reminders_picker_empty
import com.trackr.feature.me.resources.reminders_picker_title
import com.trackr.feature.me.resources.reminders_section_all
import com.trackr.feature.me.resources.reminders_title
import com.trackr.ui.bottombar.LocalBottomBarHeight
import com.trackr.ui.components.ReminderDialogTarget
import com.trackr.ui.components.ScheduledReminderDialog
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

internal object RemindersTags {
    const val LIST = "reminders_list"
    const val HERO_CARD = "reminders_hero"
    const val EXACT_ALARM_BANNER = "reminders_exact_alarm_banner"
    const val NOTIFY_PERMISSION_BANNER = "reminders_notify_permission_banner"
    const val FAB_ADD = "reminders_fab_add"
    const val EMPTY = "reminders_empty"
    fun card(id: String) = "reminder_card_$id"
}

/**
 * 「定时」一级页签（COUI Demo 风格）：大标题折叠顶栏、COUI 卡片列表、COUI 悬浮按钮。
 */
@Composable
fun RemindersScreen(
    state: RemindersUiState,
    onEvent: (RemindersEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    var showTargetPicker by rememberSaveable { mutableStateOf(false) }
    var pendingTarget by remember { mutableStateOf<QuickReminderTarget?>(null) }

    // 底栏右侧的圆形「新建定时」动作：置位后打开目标选择弹层并复位
    val remindersAddRequest = LocalRemindersAddRequest.current
    val addRequested = remindersAddRequest?.value == true
    LaunchedEffect(addRequested) {
        if (addRequested) {
            remindersAddRequest.value = false
            showTargetPicker = true
        }
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val density = LocalDensity.current
    val bottomBarHeight = LocalBottomBarHeight.current
    val pageColors = CouiPageDefaults.themeColors()

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = pageColors.background,
        snackbarHost = {
            MeMessageHost(
                messages = state.userMessages,
                modifier = Modifier.padding(bottom = LocalBottomBarHeight.current)
            ) { onEvent(RemindersEvent.MessageShown(it)) }
        },
        topBar = {
            LargeTopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(MeRes.string.reminders_title),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (state.reminders.isNotEmpty()) {
                            CouiPill(
                                text = if (state.enabledCount > 0) {
                                    stringResource(MeRes.string.reminders_active_count, state.enabledCount)
                                } else {
                                    stringResource(MeRes.string.reminders_none_active)
                                },
                                containerColor = if (state.enabledCount > 0) {
                                    CouiTheme.colorScheme.accent.copy(alpha = 0.14f)
                                } else {
                                    CouiTheme.colorScheme.container
                                },
                                contentColor = if (state.enabledCount > 0) {
                                    CouiTheme.colorScheme.accent
                                } else {
                                    CouiTheme.colorScheme.onSurfaceVariant
                                },
                                textKind = CouiTextKind.ItemSummary,
                            )
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = pageColors.background,
                    scrolledContainerColor = pageColors.background,
                    titleContentColor = pageColors.title,
                    navigationIconContentColor = pageColors.title,
                    actionIconContentColor = pageColors.title,
                )
            )
        },
    ) { innerPadding ->
        val topBarPadding = remember(scrollBehavior, innerPadding, density) {
            scrollBehavior.contentPadding(innerPadding, density)
        }
        val listContentPadding = remember(topBarPadding, bottomBarHeight) {
            object : PaddingValues {
                override fun calculateLeftPadding(layoutDirection: LayoutDirection) =
                    topBarPadding.calculateLeftPadding(layoutDirection)

                override fun calculateTopPadding() =
                    topBarPadding.calculateTopPadding()

                override fun calculateRightPadding(layoutDirection: LayoutDirection) =
                    topBarPadding.calculateRightPadding(layoutDirection)

                override fun calculateBottomPadding() =
                    topBarPadding.calculateBottomPadding() + bottomBarHeight + 24.dp
            }
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(innerPadding)
                .testTag(RemindersTags.LIST),
            contentPadding = listContentPadding,
            verticalArrangement = Arrangement.Top
        ) {
            // 常驻 index 0 的顶部锚点：权限横幅与下一条提醒卡异步显隐时不偏移列表锚点，且各自保留独立滚动项
            item(key = "reminders_top_anchor", contentType = "reminders_top_anchor") {
                Spacer(modifier = Modifier.fillMaxWidth())
            }

            if (!state.notificationsEnabled) {
                item(key = "notify_permission_banner", contentType = "banner") {
                    WarningBanner(
                        title = stringResource(MeRes.string.reminders_notify_permission_title),
                        body = stringResource(MeRes.string.reminders_notify_permission_body),
                        onOpenSettings = { onEvent(RemindersEvent.OpenNotificationSettings) },
                        testTag = RemindersTags.NOTIFY_PERMISSION_BANNER
                    )
                }
            }

            if (state.showExactAlarmBanner) {
                item(key = "exact_alarm_banner", contentType = "banner") {
                    WarningBanner(
                        title = stringResource(MeRes.string.reminders_exact_alarm_title),
                        body = stringResource(MeRes.string.reminders_exact_alarm_body),
                        onOpenSettings = { onEvent(RemindersEvent.OpenExactAlarmSettings) },
                        testTag = RemindersTags.EXACT_ALARM_BANNER
                    )
                }
            }

            if (state.reminders.isEmpty()) {
                item(key = "empty_state", contentType = "empty") {
                    EmptyRemindersContent(
                        quickTargets = state.quickTargets,
                        onPickTarget = { pendingTarget = it }
                    )
                }
            } else {
                state.nextTrigger?.let { next ->
                    item(key = "hero_next", contentType = "hero") {
                        NextTriggerHeroCard(
                            info = next,
                            onClick = { onEvent(RemindersEvent.OpenReminder(next.reminder.id)) }
                        )
                    }
                }

                item(key = "section_header", contentType = "section_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 32.dp, end = 32.dp, top = 16.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CouiText(
                            text = stringResource(MeRes.string.reminders_section_all),
                            kind = CouiTextKind.GroupTitle,
                            color = pageColors.summary,
                            textAlign = TextAlign.Start,
                        )
                    }
                }

                items(
                    items = state.reminders,
                    key = { it.id },
                    contentType = { "reminder_card" }
                ) { reminder ->
                    ReminderCard(
                        reminder = reminder,
                        supportsAutoStart = state.supportsAutoStart,
                        onToggle = { enabled -> onEvent(RemindersEvent.ToggleReminder(reminder.id, enabled)) },
                        onClick = { onEvent(RemindersEvent.OpenReminder(reminder.id)) }
                    )
                }

            }
        }
    }

    if (showTargetPicker) {
        PickFavoriteForReminderSheet(
            targets = state.quickTargets,
            onDismiss = { showTargetPicker = false },
            onSelectTarget = { target ->
                showTargetPicker = false
                pendingTarget = target
            }
        )
    }

    pendingTarget?.let { target ->
        val dialogTarget = when (target) {
            is QuickReminderTarget.LineStop -> ReminderDialogTarget(
                badge = target.stop.lineName,
                direction = target.stop.endStop.takeIf { it.isNotBlank() }?.let { "开往 $it" }.orEmpty(),
                stopName = target.stop.targetStopName,
                stopAction = "上车"
            )
            is QuickReminderTarget.RouteGroup -> {
                val firstLeg = target.group.legs.firstOrNull()
                val dir = if (target.isWatchTogether) {
                    firstLeg?.candidateLines.orEmpty().joinToString("、") { it.lineName }
                        .takeIf { it.isNotBlank() && !target.group.name.contains(it) }
                        .orEmpty()
                } else {
                    target.group.destinationStopName
                        .takeIf { it.isNotBlank() && !target.group.name.contains(it) }
                        ?.let { "去往 $it" }
                        .orEmpty()
                }
                ReminderDialogTarget(
                    badge = target.group.name,
                    direction = dir,
                    stopName = firstLeg?.fromStopName.orEmpty(),
                    stopAction = "候车"
                )
            }
        }
        ScheduledReminderDialog(
            target = dialogTarget,
            initialReminder = null,
            supportsAutoStart = state.supportsAutoStart,
            onDismissRequest = { pendingTarget = null },
            onConfirm = { hour, minute, daysOfWeek, autoStart, endHour, endMinute ->
                pendingTarget = null
                onEvent(
                    RemindersEvent.CreateFromTarget(
                        target = target,
                        hour = hour,
                        minute = minute,
                        daysOfWeek = daysOfWeek,
                        autoStartTracking = autoStart,
                        endHour = endHour,
                        endMinute = endMinute
                    )
                )
            }
        )
    }
}

@Composable
private fun WarningBanner(
    title: String,
    body: String,
    onOpenSettings: () -> Unit,
    testTag: String
) {
    Surface(
        shape = CouiPageDefaults.shape,
        color = TrackrTheme.colors.warnContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = vectorResource(Res.drawable.ic_warning),
                contentDescription = null,
                tint = TrackrTheme.colors.warn,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                CouiText(
                    text = title,
                    kind = CouiTextKind.ItemTitle,
                    color = CouiTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Start,
                )
                CouiText(
                    text = body,
                    kind = CouiTextKind.ItemSummary,
                    color = CouiTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                    textAlign = TextAlign.Start,
                )
            }
            Spacer(Modifier.width(8.dp))
            TextButton(onClick = onOpenSettings) {
                Text(
                    text = stringResource(MeRes.string.me_reminder_go_settings),
                    color = TrackrTheme.colors.warn,
                )
            }
        }
    }
}

@Composable
private fun NextTriggerHeroCard(
    info: NextTriggerInfo,
    onClick: () -> Unit
) {
    val reminder = info.reminder
    val pageColors = CouiPageDefaults.themeColors()
    ExpressiveCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag(RemindersTags.HERO_CARD)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_clock),
                        contentDescription = null,
                        tint = pageColors.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    CouiText(
                        text = stringResource(MeRes.string.reminders_next_label),
                        kind = CouiTextKind.GroupTitle,
                        color = pageColors.accent,
                        textAlign = TextAlign.Start,
                    )
                }
                CouiPill(
                    text = formatCountdown(info.minutesUntil),
                    containerColor = CouiTheme.colorScheme.accent.copy(alpha = 0.14f),
                    contentColor = CouiTheme.colorScheme.accent,
                    textKind = CouiTextKind.ItemSummary,
                )
            }

            Text(
                text = formatNextDayAndTime(info),
                style = MaterialTheme.typography.headlineMedium,
                color = CouiTheme.colorScheme.onSurface
            )

            CouiText(
                text = buildReminderTargetSummary(reminder),
                kind = CouiTextKind.ItemSummary,
                color = CouiTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Start,
            )
        }
    }
}

@Composable
private fun ReminderCard(
    reminder: ScheduledReminder,
    supportsAutoStart: Boolean,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    val contentAlpha = if (reminder.enabled) 1f else 0.52f
    val pageColors = CouiPageDefaults.themeColors()
    ExpressiveCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag(RemindersTags.card(reminder.id))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .alpha(contentAlpha),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = reminder.formatTime(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = CouiTheme.colorScheme.onSurface
                    )
                    CouiPill(
                        text = shortRepeatText(reminder.daysOfWeek),
                        containerColor = if (reminder.enabled) {
                            CouiTheme.colorScheme.accent.copy(alpha = 0.14f)
                        } else {
                            CouiTheme.colorScheme.container
                        },
                        contentColor = if (reminder.enabled) {
                            CouiTheme.colorScheme.accent
                        } else {
                            CouiTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }

                CouiText(
                    text = buildReminderLineTitle(reminder),
                    kind = CouiTextKind.ItemTitle,
                    color = CouiTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Start,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (reminder.targetStopName.isNotBlank()) {
                        CouiText(
                            text = if (reminder.isRouteReminder) {
                                "${reminder.targetStopName} 候车"
                            } else {
                                "${reminder.targetStopName} 上车"
                            },
                            kind = CouiTextKind.ItemSummary,
                            color = CouiTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Start,
                        )
                    }
                    if (supportsAutoStart) {
                        val chipText = when {
                            reminder.autoStartLiveTracking && reminder.hasEndTime ->
                                stringResource(MeRes.string.reminders_auto_track_end_chip, reminder.formatEndTime().orEmpty())
                            reminder.autoStartLiveTracking ->
                                stringResource(MeRes.string.reminders_auto_track_chip)
                            else ->
                                stringResource(MeRes.string.reminders_notify_only_chip)
                        }
                        CouiPill(
                            text = chipText,
                            containerColor = if (reminder.autoStartLiveTracking) {
                                TrackrTheme.colors.goContainer
                            } else {
                                CouiTheme.colorScheme.container
                            },
                            contentColor = if (reminder.autoStartLiveTracking) {
                                TrackrTheme.colors.go
                            } else {
                                CouiTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.width(12.dp))
            Switch(
                checked = reminder.enabled,
                onCheckedChange = onToggle
            )
        }
    }
}

@Composable
private fun EmptyRemindersContent(
    quickTargets: List<QuickReminderTarget>,
    onPickTarget: (QuickReminderTarget) -> Unit
) {
    val pageColors = CouiPageDefaults.themeColors()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp)
            .testTag(RemindersTags.EMPTY),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = CouiShape(32.dp, 3f),
            color = CouiTheme.colorScheme.container,
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_clock),
                    contentDescription = null,
                    tint = pageColors.accent,
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        CouiText(
            text = stringResource(MeRes.string.reminders_empty_title),
            kind = CouiTextKind.ItemTitle,
            color = pageColors.title,
            textAlign = TextAlign.Center,
        )

        CouiText(
            text = stringResource(MeRes.string.reminders_empty_body),
            kind = CouiTextKind.ItemSummary,
            color = pageColors.summary,
            textAlign = TextAlign.Center,
        )

        if (quickTargets.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CouiText(
                    text = stringResource(MeRes.string.reminders_empty_from_favorites),
                    kind = CouiTextKind.GroupTitle,
                    color = pageColors.summary,
                    modifier = Modifier.padding(horizontal = 32.dp),
                    textAlign = TextAlign.Start,
                )
                Group {
                    quickTargets.take(4).forEachIndexed { index, target ->
                        if (index > 0) Divider()
                        QuickTargetRow(target = target, onClick = { onPickTarget(target) })
                    }
                }
            }
        } else {
            CouiText(
                text = stringResource(MeRes.string.reminders_picker_empty),
                kind = CouiTextKind.ItemSummary,
                color = pageColors.summary,
                modifier = Modifier.padding(top = 4.dp),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun PickFavoriteForReminderSheet(
    targets: List<QuickReminderTarget>,
    onDismiss: () -> Unit,
    onSelectTarget: (QuickReminderTarget) -> Unit
) {
    val pageColors = CouiPageDefaults.themeColors()
    com.trackr.core.designsystem.component.TrackrBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(MeRes.string.reminders_picker_title),
    ) {
        // 必须在面板内容里取，才能拿到面板提供的退场动画入口
        val dismissThen = com.trackr.core.designsystem.coui.rememberSheetDismissThen()
        Spacer(Modifier.height(4.dp))

        if (targets.isEmpty()) {
            CouiText(
                text = stringResource(MeRes.string.reminders_picker_empty),
                kind = CouiTextKind.ItemSummary,
                color = pageColors.summary,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                textAlign = TextAlign.Start,
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items = targets, key = { it.key }) { target ->
                    Group {
                        QuickTargetRow(target = target, onClick = { dismissThen { onSelectTarget(target) } })
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickTargetRow(
    target: QuickReminderTarget,
    onClick: (() -> Unit)? = null
) {
    val colors = CouiPageDefaults.themeColors()
    val dark = CouiTheme.isDark
    Item(
        onClick = onClick,
        title = {
            CouiText(
                text = target.title,
                kind = CouiTextKind.ItemTitle,
                color = colors.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Start,
            )
        },
        summary = target.subtitle.takeIf { it.isNotBlank() }?.let { text ->
            @Composable {
                CouiText(
                    text = text,
                    kind = CouiTextKind.ItemSummary,
                    color = colors.summary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Start,
                )
            }
        },
        trailing = {
            Icon(
                imageVector = vectorResource(Res.drawable.ic_chevron_right),
                contentDescription = null,
                tint = Color(if (dark) 0x4DFFFFFF else 0x42000000),
                modifier = Modifier.size(20.dp)
            )
        },
    )
}

@Composable
private fun formatNextDayAndTime(info: NextTriggerInfo): String {
    val timeText = info.reminder.formatTime()
    return when (info.dayOffset) {
        0 -> stringResource(MeRes.string.reminders_next_today, timeText)
        1 -> stringResource(MeRes.string.reminders_next_tomorrow, timeText)
        else -> {
            val dayName = when (info.triggerDayOfWeek) {
                1 -> "一"
                2 -> "二"
                3 -> "三"
                4 -> "四"
                5 -> "五"
                6 -> "六"
                7 -> "日"
                else -> ""
            }
            stringResource(MeRes.string.reminders_next_weekday, dayName, timeText)
        }
    }
}

@Composable
private fun formatCountdown(minutesUntil: Int): String = when {
    minutesUntil < 2 -> stringResource(MeRes.string.reminders_countdown_soon)
    minutesUntil < 60 -> stringResource(MeRes.string.reminders_countdown_mins, minutesUntil)
    minutesUntil < 24 * 60 -> stringResource(
        MeRes.string.reminders_countdown_hours_mins,
        minutesUntil / 60,
        minutesUntil % 60
    )
    else -> stringResource(MeRes.string.reminders_countdown_days, minutesUntil / (24 * 60))
}

private fun buildReminderLineTitle(reminder: ScheduledReminder): String =
    if (reminder.isRouteReminder) {
        if (reminder.endStopName.isNotBlank() && !reminder.lineName.contains(reminder.endStopName)) {
            "${reminder.lineName} · ${reminder.endStopName}"
        } else {
            reminder.lineName
        }
    } else if (reminder.endStopName.isNotBlank()) {
        "${reminder.lineName} → ${reminder.endStopName}"
    } else {
        reminder.lineName
    }

private fun buildReminderTargetSummary(reminder: ScheduledReminder): String = buildString {
    append(buildReminderLineTitle(reminder))
    if (reminder.targetStopName.isNotBlank()) {
        append(" · ")
        append(if (reminder.isRouteReminder) "${reminder.targetStopName} 候车" else "${reminder.targetStopName} 上车")
    }
    if (reminder.autoStartLiveTracking) {
        append(" · 到点自动追踪")
    }
}
