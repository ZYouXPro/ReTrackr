package com.trackr.ui.screens.me

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trackr.core.domain.platform.UpdateChecker
import com.trackr.core.model.AppUpdateInfo
import com.trackr.core.model.UpdateCheckResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 关于页版本更新 UI 状态
 */
sealed interface AboutUpdateUiState {
    data object Idle : AboutUpdateUiState
    data object Checking : AboutUpdateUiState
    data class HasUpdate(val updateInfo: AppUpdateInfo) : AboutUpdateUiState
    data class UpToDate(val currentVersionName: String) : AboutUpdateUiState
    data class Error(val message: String) : AboutUpdateUiState
}

/**
 * @param canCheckUpdates 有没有应用内「检查更新」（§2.9）
 * @param showLiveUpdateNote 显示「实时通知支持哪些系统」那段说明（只对 Android 有意义，跟 [canCheckUpdates] 同一个平台条件）
 */
data class AboutUiState(
    val versionName: String = "",
    val canCheckUpdates: Boolean = false,
    val showLiveUpdateNote: Boolean = false,
    val update: AboutUpdateUiState = AboutUpdateUiState.Idle,
    /**
     * 结果弹窗是不是开着。
     *
     * 和 [update] 分开：弹窗关掉之后 [update] 要留住（那一行右边还得显示「有新版本」），
     * 只是不再弹。早先的做法是关窗就把 [update] 重置成 Idle，结果检测完一关窗，
     * 右边的状态文案也跟着没了，看着像没检测过。
     */
    val updateDialogVisible: Boolean = false
)

sealed interface AboutEvent {
    data object CheckForUpdates : AboutEvent

    /** 关闭更新结果弹窗；只关窗，不做其他动作 */
    data object DismissUpdateDialog : AboutEvent
    data object Back : AboutEvent
}

/** 项目主页 */
const val PROJECT_URL: String = "https://github.com/5151561/Trackr"

/** COUI-Kit UI 库主页 */
const val COUI_KIT_URL: String = "https://github.com/ItosEO/COUI-Kit"

/** 爱发电主页 */
const val AFDIAN_URL: String = "https://afdian.com/a/zyoux"

/**
 * @param updateChecker 应用内更新检查；为 null 时页面不显示「检查更新」
 * @param versionProvider 当前安装包的版本号（code to name）；Koin 里由 `AppVersionInfo` 给出
 *   （Android：androidApp 的 `androidAppVersion(context)`，即原 `getDefaultAppVersion`）
 */
class AboutViewModel(
    private val updateChecker: UpdateChecker?,
    private val versionProvider: () -> Pair<Int, String> = { 1 to "0.0.1" }
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AboutUiState(
            versionName = versionProvider().second,
            canCheckUpdates = updateChecker != null,
            showLiveUpdateNote = updateChecker != null
        )
    )
    val uiState: StateFlow<AboutUiState> = _uiState.asStateFlow()

    fun onEvent(event: AboutEvent) {
        when (event) {
            AboutEvent.CheckForUpdates -> checkForUpdates()
            AboutEvent.DismissUpdateDialog -> dismissUpdateDialog()
            AboutEvent.Back -> Unit
        }
    }

    fun checkForUpdates() {
        val checker = updateChecker ?: return
        if (_uiState.value.update is AboutUpdateUiState.Checking) return
        setUpdate(AboutUpdateUiState.Checking)

        viewModelScope.launch {
            val (currentVersionCode, currentVersionName) = versionProvider()
            val result = checker.checkForUpdates(
                currentVersionCode = currentVersionCode,
                currentVersionName = currentVersionName
            )

            setUpdate(
                update = when (result) {
                    is UpdateCheckResult.HasUpdate ->
                        AboutUpdateUiState.HasUpdate(result.updateInfo)
                    is UpdateCheckResult.UpToDate ->
                        AboutUpdateUiState.UpToDate(result.currentVersionName)
                    is UpdateCheckResult.Error ->
                        AboutUpdateUiState.Error(result.message)
                },
                // 有结果就弹一次；关掉之后状态留在行上
                showDialog = true
            )
        }
    }

    /** 只关窗，保留检测结果：那一行右边要继续显示「有新版本 / 已是最新」 */
    fun dismissUpdateDialog() {
        _uiState.update { it.copy(updateDialogVisible = false) }
    }

    private fun setUpdate(update: AboutUpdateUiState, showDialog: Boolean = false) {
        _uiState.update { it.copy(update = update, updateDialogVisible = showDialog) }
    }
}
