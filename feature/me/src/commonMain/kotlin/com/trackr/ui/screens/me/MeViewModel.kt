package com.trackr.ui.screens.me

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trackr.core.data.repository.AmapKeyRepository
import com.trackr.core.data.repository.SettingsRepository
import com.trackr.core.domain.platform.Announcer
import com.trackr.core.domain.platform.BoardingTraceLog
import com.trackr.core.domain.platform.LocationSource
import com.trackr.core.domain.math.NearbyLocationPolicy
import com.trackr.core.domain.error.UserFacingError
import com.trackr.core.model.EngineMode
import com.trackr.core.model.ScheduledReminder
import com.trackr.core.model.TransitCodeProvider
import com.trackr.core.model.RailMode
import com.trackr.core.model.ThemeMode
import com.trackr.core.model.UiMode
import com.trackr.data.repository.IScheduledReminderRepository
import com.trackr.ui.platform.BatteryOptimizationAccess
import com.trackr.ui.platform.BatteryOptimizationStatus
import com.trackr.ui.platform.LiveUpdateAccess
import com.trackr.ui.platform.LiveUpdateStatus
import com.trackr.ui.platform.NativePredictiveBackAccess
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 「设置」页状态（v3 分组：出行、通知、地图、关于）。
 *
 * @param alertThresholdStops 到站前提醒：车离上车站还有几站时提醒（1–3）
 * @param remindersSubtitle 「定时提醒」那一行的副标题（最早一条开着的提醒）；没有提醒为 null
 * @param liveUpdate 实时活动通知支持没支持、开没开；实时通知关着时为 null，不显示那一行
 * @param amapKeyStatus 「高德 Key」那一行的状态文字
 * @param versionName 「关于」那一行显示的版本号；读不到为 null
 * @param showTransitCodeButton 「乘车码」按钮显不显示：首页悬浮按钮和线路页、站点页底栏的圆钮都听它（`SettingsRepository.showTransitCodeButton`）
 * @param autoStopAfterBoarding 上车后自动结束追踪（issue #32）：单线路和一起等判出已上车就结束，路线不受影响
 * @param canExportBoardingTrace 有没有「导出上车判定记录」那一行（issue #49）：没有判定记录时不显示
 * @param voiceAlerts 语音播报提醒（issue #52）：追踪提醒同时朗读出来
 * @param elderMode 长辈版开关（`SettingsRepository.uiMode` 是不是 Elder）
 */
data class MeUiState(
    val engineMode: EngineMode = EngineMode.MYGOLBS,
    val preferredTransitCode: TransitCodeProvider = TransitCodeProvider.ASK_ALWAYS,
    val showBottomSearchButton: Boolean = true,
    val showTransitCodeButton: Boolean = true,
    val autoStopAfterBoarding: Boolean = true,
    /** 首页「自动刷新定位」（issue #71）：关掉后首页不再定时刷新附近站 */
    val autoRefreshLocation: Boolean = true,
    /** 附近站发给第三方的坐标精度（issue #71） */
    val nearbyLocationPolicy: NearbyLocationPolicy = NearbyLocationPolicy.DEFAULT,
    /** 后台定位（「始终允许」）：true = 已开启，false = 未开启，null = 不需要显示（未开自动结束或平台不需要） */
    val backgroundLocationGranted: Boolean? = null,
    /** 首页定位状态提示（未开定位 / 定位不可用 / 城市不符提示条）：默认开 */
    val showLocationStatusHint: Boolean = true,
    val canExportBoardingTrace: Boolean = false,
    val voiceAlerts: Boolean = false,
    /** 是否支持在设置页直接试听语音播报 */
    val canTestVoiceAlerts: Boolean = false,
    val alertThresholdStops: Int = 2,
    val reminders: List<ScheduledReminder> = emptyList(),
    val remindersSubtitle: String? = null,
    val isLiveNotificationEnabled: Boolean = true,
    val showOnLockScreen: Boolean = true,
    val liveUpdate: LiveUpdateStatus? = null,
    /** 允许后台运行入口（含 ColorOS 耗电管理引导与标准取消电池优化）；null = 平台不支持 */
    val batteryOptimization: BatteryOptimizationStatus? = null,
    val amapKeyStatus: String = amapKeyStatusText(hasMapKey = false, canShowMap = false),
    val versionName: String? = null,
    val elderMode: Boolean = false,
    val railMode: RailMode = RailMode.Horizontal,
    val themeMode: ThemeMode = ThemeMode.System,
    val nativePredictiveBackSupported: Boolean = false,
    val nativePredictiveBack: Boolean = true,
    val userMessages: List<UserMessage> = emptyList()
)

/** 「设置」页的事件。`Open*` 由 Route 处理（导航），其余交给 [MeViewModel.onEvent] */
sealed interface MeEvent {
    data class SetEngineMode(val mode: EngineMode) : MeEvent
    data class SetTransitCode(val provider: TransitCodeProvider) : MeEvent
    data class SetShowBottomSearchButton(val visible: Boolean) : MeEvent
    data class SetShowTransitCodeButton(val visible: Boolean) : MeEvent
    data class SetAutoStopAfterBoarding(val enabled: Boolean) : MeEvent
    data class SetAutoRefreshLocation(val enabled: Boolean) : MeEvent
    data class SetShowLocationStatusHint(val enabled: Boolean) : MeEvent
    data class SetNearbyLocationPolicy(val policy: NearbyLocationPolicy) : MeEvent
    /** 申请「始终允许」后台定位权限（issue #49） */
    data object RequestBackgroundLocation : MeEvent
    /** 把判上车的判定记录交给系统分享面板（issue #49） */
    data object ExportBoardingTrace : MeEvent
    data class SetVoiceAlerts(val enabled: Boolean) : MeEvent
    /** 立即试听一句语音播报，检查系统 TTS 引擎是否可用 */
    data object TestVoiceAlerts : MeEvent
    data class SetAlertThresholdStops(val stops: Int) : MeEvent
    data class ToggleReminder(val id: String, val enabled: Boolean) : MeEvent
    data class SetLiveNotificationEnabled(val enabled: Boolean) : MeEvent
    data class SetShowOnLockScreen(val enabled: Boolean) : MeEvent
    data object OpenLiveUpdateSettings : MeEvent
    /** 请求取消电池优化（一键弹窗或跳转系统电池优化设置） */
    data object RequestIgnoreBatteryOptimizations : MeEvent
    data class SetElderMode(val enabled: Boolean) : MeEvent
    data class SetRailMode(val mode: RailMode) : MeEvent
    data class SetThemeMode(val mode: ThemeMode) : MeEvent
    data class SetNativePredictiveBack(val enabled: Boolean) : MeEvent
    data class MessageShown(val id: Long) : MeEvent

    data class OpenReminder(val id: String) : MeEvent
    data object OpenAmapKey : MeEvent
    data object OpenAbout : MeEvent
    data object OpenThemeSettings : MeEvent
}

/** 点了「导出上车判定记录」但还没有记录（或分享面板打不开）时的提示 */
const val NO_BOARDING_TRACE_MESSAGE = "还没有判定记录：开着「上车后自动结束追踪」追一次车之后再导出"

/** 语音引擎不可用时的提示 */
const val VOICE_ALERT_UNAVAILABLE_MESSAGE = "当前手机没有可用的中文语音引擎，请在系统「文字转语音」设置中启用"

/** 设置页试听语音播报的示例句子 */
const val VOICE_ALERT_TEST_SENTENCE = "语音播报正常，车辆即将到站时会为你朗读提醒"

/** 到站前提醒能选的站数（和通知上「切换」按钮的 1 → 2 → 3 一致） */
val ALERT_THRESHOLD_CHOICES: List<Int> = listOf(1, 2, 3)

class MeViewModel(
    private val settings: SettingsRepository,
    private val reminderRepository: IScheduledReminderRepository,
    private val amapKeys: AmapKeyRepository,
    private val notices: MeNotices,
    private val liveUpdateAccess: LiveUpdateAccess? = null,
    private val versionName: String? = null,
    private val boardingTrace: BoardingTraceLog? = null,
    private val locationSource: LocationSource? = null,
    private val nativePredictiveBackAccess: NativePredictiveBackAccess? = null,
    private val announcer: Announcer? = null,
    private val batteryOptimizationAccess: BatteryOptimizationAccess? = null
) : ViewModel() {

    private val liveUpdateStatus = MutableStateFlow(liveUpdateAccess?.status())

    private val backgroundLocationGranted = MutableStateFlow(locationSource?.hasBackgroundLocationPermission())

    private val batteryOptimizationStatus = MutableStateFlow(batteryOptimizationAccess?.status())

    /** 平台状态合流：`combine` 的 5 参数重载已经用满，先把这几个并成一个 */
    private val platformStatus = combine(
        liveUpdateStatus,
        backgroundLocationGranted,
        batteryOptimizationStatus
    ) { live, bgLoc, batteryOpt -> PlatformStatus(live, bgLoc, batteryOpt) }

    private val settingsPart = combine(
        settings.engineMode,
        settings.preferredTransitCodeProvider,
        settings.alertThresholdStops,
        settings.isLiveNotificationEnabled,
        settings.showOnLockScreen
    ) { engine, code, stops, live, lock -> SettingsPart(engine, code, stops, live, lock) }
        .combine(settings.showBottomSearchButton) { part, visible -> part.copy(showBottomSearchButton = visible) }
        .combine(settings.showTransitCodeButton) { part, visible -> part.copy(showTransitCodeButton = visible) }
        .combine(settings.autoStopAfterBoarding) { part, enabled -> part.copy(autoStopAfterBoarding = enabled) }
        .combine(settings.voiceAlerts) { part, enabled -> part.copy(voiceAlerts = enabled) }
        .combine(settings.uiMode) { part, mode -> part.copy(elderMode = mode == UiMode.Elder) }
        .combine(settings.railMode) { part, mode -> part.copy(railMode = mode) }
        .combine(settings.themeMode) { part, mode -> part.copy(themeMode = mode) }
        .combine(settings.autoRefreshLocation) { part, enabled -> part.copy(autoRefreshLocation = enabled) }
        .combine(settings.showLocationStatusHint) { part, enabled -> part.copy(showLocationStatusHint = enabled) }
        .combine(settings.nearbyLocationPolicy) { part, policy -> part.copy(nearbyLocationPolicy = policy) }
        .combine(settings.nativePredictiveBack) { part, enabled -> part.copy(nativePredictiveBack = enabled) }

    private val mapKeyStatus = combine(amapKeys.hasMapKey, amapKeys.canShowMap) { has, canShow ->
        amapKeyStatusText(has, canShow)
    }

    val uiState: StateFlow<MeUiState> = combine(
        settingsPart,
        reminderRepository.reminders,
        platformStatus,
        mapKeyStatus,
        notices.messages
    ) { part, reminders, platform, keyStatus, messages ->
        buildState(part, reminders, platform, keyStatus, messages)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = buildState(
            SettingsPart(
                engineMode = settings.engineMode.value,
                transitCode = settings.preferredTransitCodeProvider.value,
                alertThresholdStops = settings.alertThresholdStops.value,
                liveNotification = settings.isLiveNotificationEnabled.value,
                showOnLockScreen = settings.showOnLockScreen.value,
                showBottomSearchButton = settings.showBottomSearchButton.value,
                showTransitCodeButton = settings.showTransitCodeButton.value,
                elderMode = settings.uiMode.value == UiMode.Elder,
                railMode = settings.railMode.value,
                autoStopAfterBoarding = settings.autoStopAfterBoarding.value,
                themeMode = settings.themeMode.value,
                voiceAlerts = settings.voiceAlerts.value,
                autoRefreshLocation = settings.autoRefreshLocation.value,
                showLocationStatusHint = settings.showLocationStatusHint.value,
                nearbyLocationPolicy = settings.nearbyLocationPolicy.value,
                nativePredictiveBack = settings.nativePredictiveBack.value
            ),
            reminderRepository.reminders.value,
            PlatformStatus(
                liveUpdateStatus.value,
                backgroundLocationGranted.value,
                batteryOptimizationStatus.value
            ),
            amapKeyStatusText(amapKeys.hasMapKey.value, amapKeys.canShowMap.value),
            notices.messages.value
        )
    )

    fun onEvent(event: MeEvent) {
        when (event) {
            is MeEvent.SetEngineMode -> settings.setEngineMode(event.mode)
            is MeEvent.SetTransitCode -> viewModelScope.launch {
                settings.setPreferredTransitCodeProvider(event.provider)
            }
            is MeEvent.SetAlertThresholdStops -> settings.setAlertThresholdStops(event.stops)
            is MeEvent.SetShowBottomSearchButton -> settings.setShowBottomSearchButton(event.visible)
            is MeEvent.SetShowTransitCodeButton -> settings.setShowTransitCodeButton(event.visible)
            is MeEvent.SetAutoStopAfterBoarding -> settings.setAutoStopAfterBoarding(event.enabled)
            is MeEvent.SetAutoRefreshLocation -> settings.setAutoRefreshLocation(event.enabled)
            is MeEvent.SetShowLocationStatusHint -> settings.setShowLocationStatusHint(event.enabled)
            is MeEvent.SetNearbyLocationPolicy -> settings.setNearbyLocationPolicy(event.policy)
            MeEvent.ExportBoardingTrace -> viewModelScope.launch {
                if (boardingTrace?.share() != true) notices.post(NO_BOARDING_TRACE_MESSAGE)
            }
            is MeEvent.SetVoiceAlerts -> {
                settings.setVoiceAlerts(event.enabled)
                if (event.enabled && announcer != null) {
                    viewModelScope.launch {
                        if (!announcer.speak("语音播报提醒已开启")) {
                            notices.post(VOICE_ALERT_UNAVAILABLE_MESSAGE)
                        }
                    }
                }
            }
            MeEvent.TestVoiceAlerts -> viewModelScope.launch {
                if (announcer?.speak(VOICE_ALERT_TEST_SENTENCE) != true) {
                    notices.post(VOICE_ALERT_UNAVAILABLE_MESSAGE)
                }
            }
            is MeEvent.ToggleReminder -> viewModelScope.launch {
                try {
                    reminderRepository.toggleReminder(event.id, event.enabled)
                } catch (error: Exception) {
                    if (error is kotlinx.coroutines.CancellationException) throw error
                    notices.post(UserFacingError.message(error, action = "更新提醒"))
                }
            }
            is MeEvent.SetLiveNotificationEnabled -> settings.setLiveNotificationEnabled(event.enabled)
            is MeEvent.SetShowOnLockScreen -> settings.setShowOnLockScreen(event.enabled)
            MeEvent.OpenLiveUpdateSettings -> liveUpdateAccess?.openSettings()
            MeEvent.RequestIgnoreBatteryOptimizations -> {
                batteryOptimizationAccess?.openSettings()
            }
            // 第 30 步只换主题；长辈版导航和页面在第 31–34 步
            is MeEvent.SetElderMode -> settings.setUiMode(if (event.enabled) UiMode.Elder else UiMode.Standard)
            is MeEvent.SetRailMode -> settings.setRailMode(event.mode)
            is MeEvent.SetThemeMode -> settings.setThemeMode(event.mode)
            is MeEvent.SetNativePredictiveBack -> settings.setNativePredictiveBack(event.enabled)
            is MeEvent.MessageShown -> notices.consume(event.id)
            // 导航与系统权限申请由 Route 处理
            is MeEvent.OpenReminder,
            MeEvent.OpenAmapKey,
            MeEvent.OpenAbout,
            MeEvent.OpenThemeSettings,
            MeEvent.RequestBackgroundLocation -> Unit
        }
    }

    /** 回到前台时重查实时活动通知、后台定位与电池优化状态（用户可能刚从系统设置/弹窗回来） */
    fun onScreenResumed() {
        liveUpdateStatus.value = liveUpdateAccess?.status()
        backgroundLocationGranted.value = locationSource?.hasBackgroundLocationPermission()
        batteryOptimizationStatus.value = batteryOptimizationAccess?.status()
    }

    private fun buildState(
        part: SettingsPart,
        reminders: List<ScheduledReminder>,
        platform: PlatformStatus,
        keyStatus: String,
        messages: List<UserMessage>
    ) = MeUiState(
        engineMode = part.engineMode,
        preferredTransitCode = part.transitCode,
        showBottomSearchButton = part.showBottomSearchButton,
        showTransitCodeButton = part.showTransitCodeButton,
        autoStopAfterBoarding = part.autoStopAfterBoarding,
        autoRefreshLocation = part.autoRefreshLocation,
        nearbyLocationPolicy = part.nearbyLocationPolicy,
        backgroundLocationGranted = platform.backgroundLocationGranted.takeIf { part.autoStopAfterBoarding },
        showLocationStatusHint = part.showLocationStatusHint,
        canExportBoardingTrace = boardingTrace != null,
        voiceAlerts = part.voiceAlerts,
        canTestVoiceAlerts = announcer != null,
        alertThresholdStops = part.alertThresholdStops,
        reminders = reminders,
        remindersSubtitle = remindersRowSubtitle(reminders),
        isLiveNotificationEnabled = part.liveNotification,
        showOnLockScreen = part.showOnLockScreen,
        elderMode = part.elderMode,
        railMode = part.railMode,
        themeMode = part.themeMode,
        nativePredictiveBackSupported = nativePredictiveBackAccess?.isSupported == true,
        nativePredictiveBack = part.nativePredictiveBack,
        // 和原来一样：实时通知关着时不显示胶囊权限
        liveUpdate = platform.liveUpdate?.takeIf { part.liveNotification },
        batteryOptimization = platform.batteryOptimization,
        amapKeyStatus = keyStatus,
        versionName = versionName,
        userMessages = messages
    )

    private data class PlatformStatus(
        val liveUpdate: LiveUpdateStatus?,
        val backgroundLocationGranted: Boolean?,
        val batteryOptimization: BatteryOptimizationStatus?
    )

    private data class SettingsPart(
        val engineMode: EngineMode,
        val transitCode: TransitCodeProvider,
        val alertThresholdStops: Int,
        val liveNotification: Boolean,
        val showOnLockScreen: Boolean,
        val showBottomSearchButton: Boolean = true,
        val showTransitCodeButton: Boolean = true,
        val elderMode: Boolean = false,
        val railMode: RailMode = RailMode.Horizontal,
        val autoStopAfterBoarding: Boolean = true,
        val themeMode: ThemeMode = ThemeMode.System,
        val voiceAlerts: Boolean = false,
        val autoRefreshLocation: Boolean = true,
        val showLocationStatusHint: Boolean = true,
        val nearbyLocationPolicy: NearbyLocationPolicy = NearbyLocationPolicy.DEFAULT,
        val nativePredictiveBack: Boolean = true
    )
}
