package com.trackr.ui.screens.me

import com.trackr.core.model.AppUpdateInfo
import com.trackr.core.model.UpdateCheckResult
import com.trackr.core.testing.FakeUpdateChecker
import com.trackr.core.testing.MainDispatcherHolder
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AboutViewModelTest {

    private val main = MainDispatcherHolder()

    @BeforeTest
    fun setup() {
        main.install()
    }

    @AfterTest
    fun tearDown() {
        main.reset()
    }

    @Test
    fun initialState_isIdle() {
        val fakeChecker = FakeUpdateChecker(UpdateCheckResult.UpToDate("0.0.2"))
        val viewModel = AboutViewModel(
            updateChecker = fakeChecker,
            versionProvider = { 2 to "0.0.2" }
        )

        assertEquals(AboutUpdateUiState.Idle, viewModel.uiState.value.update)
        // Android：有检查更新，版本号来自安装包
        assertTrue(viewModel.uiState.value.canCheckUpdates)
        assertTrue(viewModel.uiState.value.showLiveUpdateNote)
        assertEquals("0.0.2", viewModel.uiState.value.versionName)
    }

    @Test
    fun noUpdateChecker_hidesCheckUpdates_andCheckDoesNothing() = runTest(main.dispatcher) {
        // iOS 没有应用内更新（§2.9）：不显示「检查更新」，调了也不变
        val viewModel = AboutViewModel(updateChecker = null, versionProvider = { 2 to "0.0.2" })

        assertFalse(viewModel.uiState.value.canCheckUpdates)
        assertFalse(viewModel.uiState.value.showLiveUpdateNote)
        viewModel.onEvent(AboutEvent.CheckForUpdates)
        advanceUntilIdle()
        assertEquals(AboutUpdateUiState.Idle, viewModel.uiState.value.update)
    }

    @Test
    fun checkForUpdates_whileChecking_doesNotStartSecondCheck() = runTest(main.dispatcher) {
        val fakeChecker = FakeUpdateChecker(UpdateCheckResult.UpToDate("0.0.2"))
        val viewModel = AboutViewModel(updateChecker = fakeChecker, versionProvider = { 2 to "0.0.2" })

        viewModel.onEvent(AboutEvent.CheckForUpdates)
        viewModel.onEvent(AboutEvent.CheckForUpdates)
        advanceUntilIdle()

        assertEquals(1, fakeChecker.checkCount)
    }

    @Test
    fun checkForUpdates_whenHasUpdate_updatesStateToHasUpdate() = runTest(main.dispatcher) {
        val updateInfo = AppUpdateInfo(
            versionCode = 3,
            versionName = "0.0.3",
            changelog = "全新发布"
        )
        val fakeChecker = FakeUpdateChecker(UpdateCheckResult.HasUpdate(updateInfo))
        val viewModel = AboutViewModel(
            updateChecker = fakeChecker,
            versionProvider = { 2 to "0.0.2" }
        )

        viewModel.checkForUpdates()
        advanceUntilIdle()

        val state = viewModel.uiState.value.update
        assertTrue(state is AboutUpdateUiState.HasUpdate)
        val hasUpdate = state as AboutUpdateUiState.HasUpdate
        assertEquals("0.0.3", hasUpdate.updateInfo.versionName)
        assertEquals(1, fakeChecker.checkCount)
    }

    @Test
    fun checkForUpdates_whenUpToDate_updatesStateToUpToDate() = runTest(main.dispatcher) {
        val fakeChecker = FakeUpdateChecker(UpdateCheckResult.UpToDate("0.0.2"))
        val viewModel = AboutViewModel(
            updateChecker = fakeChecker,
            versionProvider = { 2 to "0.0.2" }
        )

        viewModel.checkForUpdates()
        advanceUntilIdle()

        val state = viewModel.uiState.value.update
        assertTrue(state is AboutUpdateUiState.UpToDate)
        assertEquals("0.0.2", (state as AboutUpdateUiState.UpToDate).currentVersionName)
    }

    @Test
    fun checkForUpdates_whenError_updatesStateToError() = runTest(main.dispatcher) {
        val fakeChecker = FakeUpdateChecker(UpdateCheckResult.Error("网络连接超时"))
        val viewModel = AboutViewModel(
            updateChecker = fakeChecker,
            versionProvider = { 2 to "0.0.2" }
        )

        viewModel.checkForUpdates()
        advanceUntilIdle()

        val state = viewModel.uiState.value.update
        assertTrue(state is AboutUpdateUiState.Error)
        assertEquals("网络连接超时", (state as AboutUpdateUiState.Error).message)
    }

    /** 关掉结果弹窗后，那一行右边的状态文案要留着：不能变回「点击检测」 */
    @Test
    fun dismissUpdateDialog_keepsResultOnTheRow() = runTest(main.dispatcher) {
        val fakeChecker = FakeUpdateChecker(UpdateCheckResult.UpToDate("0.0.2"))
        val viewModel = AboutViewModel(
            updateChecker = fakeChecker,
            versionProvider = { 2 to "0.0.2" }
        )

        viewModel.checkForUpdates()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.update is AboutUpdateUiState.UpToDate)
        assertTrue(viewModel.uiState.value.updateDialogVisible)  // 检查完要弹一次结果

        viewModel.dismissUpdateDialog()

        // 弹窗关了，结果还在
        assertFalse(viewModel.uiState.value.updateDialogVisible)  // 关窗后不该再弹
        assertTrue(viewModel.uiState.value.update is AboutUpdateUiState.UpToDate, "关窗后行上要保留「已是最新」，不能退回 Idle")
    }

    /** 有更新时同理：关掉弹窗，右边还得显示「有新版本」，而且还能再点进去看 */
    @Test
    fun dismissUpdateDialog_keepsHasUpdate_andCanReopen() = runTest(main.dispatcher) {
        val updateInfo = AppUpdateInfo(
            versionCode = 3,
            versionName = "0.0.3",
            changelog = "全新发布"
        )
        val viewModel = AboutViewModel(
            updateChecker = FakeUpdateChecker(UpdateCheckResult.HasUpdate(updateInfo)),
            versionProvider = { 2 to "0.0.2" }
        )

        viewModel.checkForUpdates()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.update is AboutUpdateUiState.HasUpdate)

        viewModel.dismissUpdateDialog()
        assertFalse(viewModel.uiState.value.updateDialogVisible)
        assertTrue(viewModel.uiState.value.update is AboutUpdateUiState.HasUpdate, "关窗后行上要保留「有新版本」")

        // 再点一下还能看到结果
        viewModel.dismissUpdateDialog()
        viewModel.checkForUpdates()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.updateDialogVisible)
    }

}
