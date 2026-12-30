package com.trackr.ui.screens.me

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider as CouiDivider
import com.itos.coui.layout.Item
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.trackr.core.designsystem.coui.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.trackr.core.designsystem.coui.DropdownMenuGroup
import com.trackr.core.designsystem.coui.DropdownMenuPopup
import com.trackr.core.designsystem.coui.MenuDefaults
import com.trackr.core.designsystem.coui.SelectableDropdownMenuItem
import com.trackr.core.designsystem.component.TrackrMenuTheme
import com.trackr.core.designsystem.coui.ModalBottomSheet
import com.trackr.core.designsystem.coui.Scaffold
import com.trackr.core.designsystem.coui.SheetValue
import com.trackr.core.designsystem.coui.Surface
import androidx.compose.material3.Text
import com.trackr.core.designsystem.coui.TopAppBarDefaults
import com.trackr.core.designsystem.coui.rememberBottomSheetState
import com.trackr.ui.bottombar.LocalBottomBarHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.trackr.core.designsystem.component.CouiPill
import com.trackr.core.designsystem.component.CouiPopupPreference
import com.trackr.core.designsystem.component.CouiSwitchPreference
import com.trackr.core.designsystem.component.LocalSegmentedShape
import com.trackr.core.designsystem.component.SegmentedGroup
import com.trackr.core.designsystem.component.SegmentedGroupScope
import com.trackr.core.designsystem.component.TrackrSwitch
import com.trackr.core.designsystem.component.clipContentTo
import com.trackr.core.designsystem.resources.Res
import com.trackr.core.designsystem.resources.ic_arrow_drop_down
import com.trackr.core.designsystem.resources.ic_chevron_right
import com.trackr.core.designsystem.resources.ic_clock
import com.trackr.core.designsystem.resources.transit_code
import com.trackr.core.designsystem.theme.TrackrShape
import com.trackr.core.designsystem.theme.TrackrTheme
import com.trackr.core.designsystem.theme.kicker
import com.trackr.core.domain.math.NearbyLocationPolicy
import com.trackr.core.model.EngineMode
import com.trackr.core.model.RailMode
import com.trackr.core.model.ThemeMode
import com.trackr.feature.me.resources.theme_title
import com.trackr.feature.me.resources.me_theme_system
import com.trackr.feature.me.resources.me_theme_light
import com.trackr.feature.me.resources.me_theme_dark
import com.trackr.core.model.ScheduledReminder
import com.trackr.core.model.TransitCodeProvider
import com.trackr.ui.icons.TrackrIcons
import com.trackr.ui.platform.BatteryOptimizationMode
import com.trackr.feature.me.resources.Res as MeRes
import com.trackr.feature.me.resources.me_about_app
import com.trackr.feature.me.resources.me_about_title
import com.trackr.feature.me.resources.me_amap_title
import com.trackr.feature.me.resources.me_arrival_alert
import com.trackr.feature.me.resources.me_arrival_alert_desc
import com.trackr.feature.me.resources.me_auto_stop_after_boarding
import com.trackr.feature.me.resources.me_auto_stop_after_boarding_desc
import com.trackr.feature.me.resources.me_auto_refresh_location
import com.trackr.feature.me.resources.me_auto_refresh_location_desc
import com.trackr.feature.me.resources.me_location_accuracy
import com.trackr.feature.me.resources.me_location_accuracy_desc
import com.trackr.feature.me.resources.me_background_location
import com.trackr.feature.me.resources.me_background_location_desc_off
import com.trackr.feature.me.resources.me_background_location_desc_on
import com.trackr.feature.me.resources.me_location_status_hint
import com.trackr.feature.me.resources.me_location_status_hint_desc
import com.trackr.feature.me.resources.me_export_boarding_trace
import com.trackr.feature.me.resources.me_export_boarding_trace_desc
import com.trackr.feature.me.resources.me_voice_alerts
import com.trackr.feature.me.resources.me_voice_alerts_desc
import com.trackr.feature.me.resources.me_voice_alerts_test
import com.trackr.feature.me.resources.me_voice_alerts_test_desc
import com.trackr.feature.me.resources.me_battery_opt
import com.trackr.feature.me.resources.me_battery_opt_desc_coloros
import com.trackr.feature.me.resources.me_battery_opt_desc_off
import com.trackr.feature.me.resources.me_battery_opt_desc_on
import com.trackr.feature.me.resources.me_battery_opt_go_settings
import com.trackr.feature.me.resources.me_data_source
import com.trackr.feature.me.resources.me_data_source_desc
import com.trackr.feature.me.resources.me_elder_mode
import com.trackr.feature.me.resources.me_elder_mode_desc
import com.trackr.feature.me.resources.me_group_display
import com.trackr.feature.me.resources.me_rail_mode
import com.trackr.feature.me.resources.me_rail_mode_desc
import com.trackr.feature.me.resources.me_native_predictive_back
import com.trackr.feature.me.resources.me_native_predictive_back_desc
import com.trackr.feature.me.resources.me_group_map
import com.trackr.feature.me.resources.me_group_notify
import com.trackr.feature.me.resources.me_group_travel
import com.trackr.feature.me.resources.me_live_notify
import com.trackr.feature.me.resources.me_live_notify_desc
import com.trackr.feature.me.resources.me_lockscreen
import com.trackr.feature.me.resources.me_lockscreen_full
import com.trackr.feature.me.resources.me_lockscreen_hidden
import com.trackr.feature.me.resources.me_notify_fix
import com.trackr.feature.me.resources.me_live_update_desc
import com.trackr.feature.me.resources.me_live_update_name
import com.trackr.feature.me.resources.me_status_chip_off
import com.trackr.feature.me.resources.me_status_chip_on
import com.trackr.feature.me.resources.me_status_chip_settings
import com.trackr.feature.me.resources.me_status_chip_unsupported
import com.trackr.feature.me.resources.me_title
import com.trackr.feature.me.resources.me_bottom_search_button
import com.trackr.feature.me.resources.me_bottom_search_button_desc
import com.trackr.feature.me.resources.me_transit_code_button
import com.trackr.feature.me.resources.me_transit_code_button_desc
import com.trackr.feature.me.resources.me_version
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * 「设置」页（v3）：分组「显示」（长辈版开关）「出行」「通知」「地图」「关于」。
 * 无状态，只有提醒 Sheet 和实时活动说明弹窗开着是本地状态；选项类设置都就地弹下拉菜单。
 */
@Composable
fun MeScreen(
    state: MeUiState,
    onEvent: (MeEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    // 状态栏胶囊「去开启」的说明弹窗：只有用户自己点进来时才出现，开始追踪时不弹（issue #29）
    var showLiveUpdateGuide by rememberSaveable { mutableStateOf(false) }


    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val density = LocalDensity.current
    val bottomBarHeight = LocalBottomBarHeight.current
    val themeModeLabels = mapOf(
        ThemeMode.System to stringResource(MeRes.string.me_theme_system),
        ThemeMode.Light to stringResource(MeRes.string.me_theme_light),
        ThemeMode.Dark to stringResource(MeRes.string.me_theme_dark)
    )

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { MeMessageHost(state.userMessages, Modifier.padding(bottom = LocalBottomBarHeight.current)) { onEvent(MeEvent.MessageShown(it)) } },
        topBar = {
            LargeTopAppBar(
                title = {
                    Text(
                        text = stringResource(MeRes.string.me_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CouiTheme.colorScheme.background,
                    scrolledContainerColor = CouiTheme.colorScheme.background,
                    titleContentColor = CouiTheme.colorScheme.onSurface,
                    navigationIconContentColor = CouiTheme.colorScheme.onSurface,
                    actionIconContentColor = CouiTheme.colorScheme.onSurface
                )
            )
        }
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
                    topBarPadding.calculateBottomPadding() + bottomBarHeight + 16.dp
            }
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(innerPadding),
            contentPadding = listContentPadding,
            verticalArrangement = Arrangement.Top
        ) {
            // 长辈版开关（SettingsRepository.uiMode）
            item(key = "group_display", contentType = "settings_group") {
                SettingsGroup(title = stringResource(MeRes.string.me_group_display)) {
                    item {
                        SwitchRow(
                            title = stringResource(MeRes.string.me_elder_mode),
                            subtitle = stringResource(MeRes.string.me_elder_mode_desc),
                            checked = state.elderMode,
                            onCheckedChange = { onEvent(MeEvent.SetElderMode(it)) }
                        )
                    }
                    item {
                        DropdownSettingRow(
                            title = stringResource(MeRes.string.me_rail_mode),
                            subtitle = stringResource(MeRes.string.me_rail_mode_desc),
                            value = railModeLabel(state.railMode),
                            options = RailMode.entries,
                            selected = state.railMode,
                            label = ::railModeLabel,
                            onSelect = { onEvent(MeEvent.SetRailMode(it)) }
                        )
                    }
                    item {
                        SettingRow(
                            title = stringResource(MeRes.string.theme_title),
                            value = themeModeLabels.getValue(state.themeMode),
                            onClick = { onEvent(MeEvent.OpenThemeSettings) }
                        )
                    }
                    item(visible = state.nativePredictiveBackSupported) {
                        SwitchRow(
                            title = stringResource(MeRes.string.me_native_predictive_back),
                            subtitle = stringResource(MeRes.string.me_native_predictive_back_desc),
                            checked = state.nativePredictiveBack,
                            onCheckedChange = { onEvent(MeEvent.SetNativePredictiveBack(it)) }
                        )
                    }
                }
            }

            item(key = "group_trip", contentType = "settings_group") {
                SettingsGroup(title = stringResource(MeRes.string.me_group_travel)) {
                    // 默认数据源排在「出行」分组第一条
                    item {
                        DropdownSettingRow(
                            title = stringResource(MeRes.string.me_data_source),
                            subtitle = stringResource(MeRes.string.me_data_source_desc),
                            value = engineModeLabel(state.engineMode),
                            options = ENGINE_MODE_CHOICES,
                            selected = state.engineMode,
                            label = ::engineModeLabel,
                            onSelect = { onEvent(MeEvent.SetEngineMode(it)) }
                        )
                    }
                    // 定位相关（issue #71）：先给「要不要自动刷新」，再给「刷新时发多准的坐标」
                    item {
                        SwitchRow(
                            title = stringResource(MeRes.string.me_auto_refresh_location),
                            subtitle = stringResource(MeRes.string.me_auto_refresh_location_desc),
                            checked = state.autoRefreshLocation,
                            onCheckedChange = { onEvent(MeEvent.SetAutoRefreshLocation(it)) }
                        )
                    }
                    item {
                        DropdownSettingRow(
                            title = stringResource(MeRes.string.me_location_accuracy),
                            subtitle = stringResource(MeRes.string.me_location_accuracy_desc),
                            value = nearbyLocationPolicyLabel(state.nearbyLocationPolicy),
                            options = LOCATION_POLICY_CHOICES,
                            selected = state.nearbyLocationPolicy,
                            label = ::nearbyLocationPolicyLabel,
                            onSelect = { onEvent(MeEvent.SetNearbyLocationPolicy(it)) }
                        )
                    }
                    item {
                        SwitchRow(
                            title = stringResource(MeRes.string.me_bottom_search_button),
                            subtitle = stringResource(MeRes.string.me_bottom_search_button_desc),
                            checked = state.showBottomSearchButton,
                            onCheckedChange = { onEvent(MeEvent.SetShowBottomSearchButton(it)) }
                        )
                    }
                    item {
                        SwitchRow(
                            title = stringResource(MeRes.string.me_transit_code_button),
                            subtitle = stringResource(MeRes.string.me_transit_code_button_desc),
                            checked = state.showTransitCodeButton,
                            onCheckedChange = { onEvent(MeEvent.SetShowTransitCodeButton(it)) }
                        )
                    }
                    item {
                        DropdownSettingRow(
                            title = stringResource(Res.string.transit_code),
                            value = transitCodeLabel(state.preferredTransitCode),
                            options = TransitCodeProvider.entries,
                            selected = state.preferredTransitCode,
                            label = ::transitCodeLabel,
                            onSelect = { onEvent(MeEvent.SetTransitCode(it)) }
                        )
                    }
                    item {
                        DropdownSettingRow(
                            title = stringResource(MeRes.string.me_arrival_alert),
                            subtitle = stringResource(MeRes.string.me_arrival_alert_desc),
                            value = alertThresholdLabel(state.alertThresholdStops),
                            options = ALERT_THRESHOLD_CHOICES,
                            selected = state.alertThresholdStops,
                            label = ::alertThresholdLabel,
                            onSelect = { onEvent(MeEvent.SetAlertThresholdStops(it)) }
                        )
                    }
                    item {
                        SwitchRow(
                            title = stringResource(MeRes.string.me_auto_stop_after_boarding),
                            subtitle = stringResource(MeRes.string.me_auto_stop_after_boarding_desc),
                            checked = state.autoStopAfterBoarding,
                            onCheckedChange = { onEvent(MeEvent.SetAutoStopAfterBoarding(it)) }
                        )
                    }
                    item(visible = state.backgroundLocationGranted != null) {
                        state.backgroundLocationGranted?.let { granted ->
                            SettingRow(
                                title = stringResource(MeRes.string.me_background_location),
                                subtitle = stringResource(
                                    if (granted) MeRes.string.me_background_location_desc_on
                                    else MeRes.string.me_background_location_desc_off
                                ),
                                value = stringResource(
                                    if (granted) MeRes.string.me_status_chip_on else MeRes.string.me_notify_fix
                                ),
                                valueColor = if (granted) null else TrackrTheme.colors.warn,
                                onClick = { if (!granted) onEvent(MeEvent.RequestBackgroundLocation) }
                            )
                        }
                    }
                    item {
                        SwitchRow(
                            title = stringResource(MeRes.string.me_location_status_hint),
                            subtitle = stringResource(MeRes.string.me_location_status_hint_desc),
                            checked = state.showLocationStatusHint,
                            onCheckedChange = { onEvent(MeEvent.SetShowLocationStatusHint(it)) }
                        )
                    }
                    item(visible = state.canExportBoardingTrace) {
                        SettingRow(
                            title = stringResource(MeRes.string.me_export_boarding_trace),
                            subtitle = stringResource(MeRes.string.me_export_boarding_trace_desc),
                            onClick = { onEvent(MeEvent.ExportBoardingTrace) }
                        )
                    }
                    item {
                        SwitchRow(
                            title = stringResource(MeRes.string.me_voice_alerts),
                            subtitle = stringResource(MeRes.string.me_voice_alerts_desc),
                            checked = state.voiceAlerts,
                            onCheckedChange = { onEvent(MeEvent.SetVoiceAlerts(it)) }
                        )
                    }
                    item(visible = state.voiceAlerts && state.canTestVoiceAlerts) {
                        SettingRow(
                            title = stringResource(MeRes.string.me_voice_alerts_test),
                            subtitle = stringResource(MeRes.string.me_voice_alerts_test_desc),
                            onClick = { onEvent(MeEvent.TestVoiceAlerts) }
                        )
                    }
                }
            }

            item(key = "group_notification", contentType = "settings_group") {
                SettingsGroup(title = stringResource(MeRes.string.me_group_notify)) {
                    item {
                        SwitchRow(
                            title = stringResource(MeRes.string.me_live_notify),
                            subtitle = stringResource(MeRes.string.me_live_notify_desc),
                            checked = state.isLiveNotificationEnabled,
                            onCheckedChange = { onEvent(MeEvent.SetLiveNotificationEnabled(it)) }
                        )
                    }
                    item {
                        SwitchRow(
                            title = stringResource(MeRes.string.me_lockscreen),
                            subtitle = if (state.showOnLockScreen) {
                                stringResource(MeRes.string.me_lockscreen_full)
                            } else {
                                stringResource(MeRes.string.me_lockscreen_hidden)
                            },
                            checked = state.showOnLockScreen,
                            onCheckedChange = { onEvent(MeEvent.SetShowOnLockScreen(it)) }
                        )
                    }
                    item(visible = state.batteryOptimization != null) {
                        state.batteryOptimization?.let { batteryOpt ->
                            val isColorOs = batteryOpt.mode == BatteryOptimizationMode.COLOR_OS
                            val granted = batteryOpt.ignoring == true
                            SettingRow(
                                title = stringResource(MeRes.string.me_battery_opt),
                                subtitle = stringResource(
                                    when {
                                        isColorOs -> MeRes.string.me_battery_opt_desc_coloros
                                        granted -> MeRes.string.me_battery_opt_desc_on
                                        else -> MeRes.string.me_battery_opt_desc_off
                                    }
                                ),
                                value = stringResource(
                                    when {
                                        isColorOs -> MeRes.string.me_battery_opt_go_settings
                                        granted -> MeRes.string.me_status_chip_on
                                        else -> MeRes.string.me_notify_fix
                                    }
                                ),
                                valueColor = if (!isColorOs && !granted) TrackrTheme.colors.warn else null,
                                onClick = { onEvent(MeEvent.RequestIgnoreBatteryOptimizations) }
                            )
                        }
                    }
                    item(visible = state.liveUpdate != null) {
                        state.liveUpdate?.let { liveUpdate ->
                            SettingRow(
                                title = stringResource(MeRes.string.me_live_update_name),
                                subtitle = if (liveUpdate.supported) {
                                    stringResource(MeRes.string.me_live_update_desc)
                                } else {
                                    stringResource(MeRes.string.me_status_chip_unsupported)
                                },
                                value = when {
                                    !liveUpdate.supported -> stringResource(MeRes.string.me_status_chip_settings)
                                    liveUpdate.allowed -> stringResource(MeRes.string.me_status_chip_on)
                                    else -> stringResource(MeRes.string.me_status_chip_off)
                                },
                                valueColor = if (liveUpdate.supported && !liveUpdate.allowed) {
                                    TrackrTheme.colors.warn
                                } else {
                                    null
                                },
                                // 支持但没开：先说明开了有什么用，再去系统设置；已开 / 不支持直接跳设置
                                onClick = {
                                    if (liveUpdate.supported && !liveUpdate.allowed) {
                                        showLiveUpdateGuide = true
                                    } else {
                                        onEvent(MeEvent.OpenLiveUpdateSettings)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            item(key = "group_map", contentType = "settings_group") {
                SettingsGroup(title = stringResource(MeRes.string.me_group_map)) {
                    item {
                        SettingRow(
                            title = stringResource(MeRes.string.me_amap_title),
                            subtitle = state.amapKeyStatus,
                            onClick = { onEvent(MeEvent.OpenAmapKey) },
                            modifier = Modifier.testTag("row_amap_key"),
                            subtitleModifier = Modifier.testTag("text_amap_key_status")
                        )
                    }
                }
            }

            item(key = "group_about", contentType = "settings_group") {
                SettingsGroup(title = stringResource(MeRes.string.me_about_title)) {
                    item {
                        SettingRow(
                            title = stringResource(MeRes.string.me_about_app),
                            value = state.versionName?.let { stringResource(MeRes.string.me_version, it) },
                            onClick = { onEvent(MeEvent.OpenAbout) }
                        )
                    }
                }
            }
        }
    }

    val liveUpdateStatus = state.liveUpdate
    if (showLiveUpdateGuide && liveUpdateStatus != null) {
        LiveUpdateGuideDialog(
            onDismissRequest = { showLiveUpdateGuide = false },
            onGoToSettings = {
                showLiveUpdateGuide = false
                onEvent(MeEvent.OpenLiveUpdateSettings)
            }
        )
    }

}

private fun transitCodeLabel(provider: TransitCodeProvider): String = when (provider) {
    TransitCodeProvider.ASK_ALWAYS -> "每次询问"
    TransitCodeProvider.ALIPAY -> "支付宝"
    TransitCodeProvider.UNIONPAY -> "云闪付"
}

private fun alertThresholdLabel(stops: Int): String = "提前 $stops 站"

private fun railModeLabel(mode: RailMode): String = when (mode) {
    RailMode.Horizontal -> "横排"
    RailMode.Vertical -> "竖排"
}

/**
 * 附近站出网坐标的精度档位（issue #71）。文案和 `NearbyLocationPolicy` 的注释对齐：
 * 说的是**发出去**的坐标，不是本地用的那份。
 */
private fun nearbyLocationPolicyLabel(policy: NearbyLocationPolicy): String = when (policy) {
    NearbyLocationPolicy.PRECISE -> "精确"
    NearbyLocationPolicy.NEIGHBORHOOD -> "模糊"
    NearbyLocationPolicy.CITY_CENTER -> "仅城市中心"
}

/**
 * 设置里能选的档位。`CITY_CENTER` 不在里面：它要城市中心点，而 ApiClient 这一层只拿得到城市 id / 名字，
 * 拿不到中心坐标，放出来就成了「写着仅城市中心、实际还是百米网格」的假选项。等中心点接通再放。
 */
private val LOCATION_POLICY_CHOICES = listOf(
    NearbyLocationPolicy.PRECISE,
    NearbyLocationPolicy.NEIGHBORHOOD
)

private fun engineModeLabel(mode: EngineMode): String = mode.displayName

/**
 * 「默认数据源」下拉的选项顺序：恭交数据在最前（它同时也是默认值），来乐数据其次，初心最后。
 * 不用 `EngineMode.entries`——枚举本身是 来乐 / 恭交 / 初心，摆进菜单里读着不顺。
 */
private val ENGINE_MODE_CHOICES = listOf(
    EngineMode.MYGOLBS,
    EngineMode.CHELAILE,
    EngineMode.LENZ
)

/**
 * 一组设置（COUI Demo 风格）：卡片上方 GroupTitle + 24dp 连续曲率分组卡片，
 * 组内条目用细分隔线隔开，水平边距 / 组间距沿用 COUI `CouiPageDefaults`。
 */
@Composable
internal fun SettingsGroup(
    title: String,
    value: String? = null,
    content: SegmentedGroupScope.() -> Unit,
) {
    val items = SegmentedGroupScope().apply(content).items
    val colors = CouiPageDefaults.themeColors()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = CouiPageDefaults.groupSpacing)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CouiText(
                text = title,
                kind = CouiTextKind.GroupTitle,
                color = colors.summary,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Start,
            )
            if (value != null) {
                CouiPill(
                    text = value,
                    containerColor = colors.card,
                    contentColor = colors.accent,
                )
            }
        }
        Column(
            modifier = Modifier
                .padding(horizontal = CouiPageDefaults.horizontalMargin)
                .fillMaxWidth()
                .clip(CouiPageDefaults.shape)
                .background(colors.card)
        ) {
            items.forEachIndexed { index, item ->
                item()
                if (index != items.lastIndex) CouiDivider()
            }
        }
    }
}

/** 行的左边：标题 + 可选副标题（COUI 列表项排版） */
@Composable
internal fun RowTexts(
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    subtitleModifier: Modifier = Modifier
) {
    val colors = CouiPageDefaults.themeColors()
    Column(modifier = modifier) {
        CouiText(
            text = title,
            kind = CouiTextKind.ItemTitle,
            color = colors.title,
            textAlign = TextAlign.Start,
        )
        if (subtitle != null) {
            CouiText(
                text = subtitle,
                kind = CouiTextKind.ItemSummary,
                color = colors.summary,
                modifier = subtitleModifier.padding(top = 2.dp),
                textAlign = TextAlign.Start,
            )
        }
    }
}

/** 可点的行：COUI 列表项（标题、摘要、右侧值 + 跳转 / 下拉箭头） */
@Composable
internal fun SettingRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    value: String? = null,
    valueColor: Color? = null,
    subtitleModifier: Modifier = Modifier,
    dropdown: Boolean = false,
    trailing: (@Composable () -> Unit)? = null
) {
    val dark = CouiTheme.isDark
    val colors = CouiPageDefaults.themeColors(dark)
    Item(
        modifier = modifier,
        onClick = onClick,
        title = {
            CouiText(
                text = title,
                kind = CouiTextKind.ItemTitle,
                color = colors.title,
                textAlign = TextAlign.Start,
            )
        },
        summary = subtitle?.let { text ->
            @Composable {
                CouiText(
                    text = text,
                    kind = CouiTextKind.ItemSummary,
                    color = colors.summary,
                    modifier = subtitleModifier,
                    textAlign = TextAlign.Start,
                )
            }
        },
        trailing = {
            if (trailing != null) {
                trailing()
            } else {
                if (value != null) {
                    CouiText(
                        text = value,
                        kind = CouiTextKind.ItemValue,
                        color = valueColor ?: colors.summary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier.padding(start = 16.dp),
                    )
                }
                CouiIcon(
                    modifier = Modifier.padding(start = 4.dp).size(width = if (dropdown) 14.dp else 12.dp, height = 24.dp),
                    imageVector = if (dropdown) CouiIcons.Outlined.Popup else CouiIcons.Filled.Next,
                    contentDescription = null,
                    tint = Color(if (dark) 0x4DFFFFFF else 0x42000000),
                )
            }
        },
    )
}

/**
 * 选项行 + 就地下拉菜单：点击弹出 COUI `Menu`（贴着触点弹出），选中即写回并关闭，当前项带选中态。
 */
@Composable
private fun <T> DropdownSettingRow(
    title: String,
    value: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    CouiPopupPreference(
        title = title,
        value = value,
        options = options,
        selected = selected,
        optionLabel = label,
        onSelect = onSelect,
        modifier = modifier.fillMaxWidth(),
        summary = subtitle,
    )
}

/** 开关行（COUI Demo 风格）：整行可点 + 右侧 COUI 开关 */
@Composable
private fun SwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    CouiSwitchPreference(
        title = title,
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier.fillMaxWidth(),
        summary = subtitle,
    )
}
