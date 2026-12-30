package com.trackr

import android.app.Application
import android.util.Log
import com.trackr.core.data.repository.DefaultFavoritesRepository
import com.trackr.core.designsystem.theme.CouiSupport
import com.trackr.core.domain.platform.MapSdkInitializer
import com.trackr.core.domain.platform.ReminderAlarms
import com.trackr.data.local.StorageBackend
import com.trackr.data.remote.amap.AmapSdkKeySync
import com.trackr.data.repository.IScheduledReminderRepository
import com.trackr.data.repository.ITransitRepository
import com.trackr.di.AppScopeQualifier
import com.trackr.di.appModules
import com.trackr.receiver.ScheduledReminderReceiver
import com.trackr.service.ArrivalAlertNotifier
import com.trackr.service.LiveProgressNotifier
import com.trackr.util.ReminderAlarmScheduler
import com.trackr.widget.FavoritesShortcutWidgetSync
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.android.ext.android.get
import org.koin.android.ext.android.getKoin
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import com.trackr.core.domain.platform.ignoreFailure

class TrackrApp : Application() {

    override fun onCreate() {
        super.onCreate()

        // COUI-Kit：启用 Material 3 适配策略，让 COUI 组件跟随 TrackrTheme 的颜色与字体（幂等，可被宿主测试重复调用）
        CouiSupport.initialize()

        // 网络客户端、数据源、存储和仓库由 Koin 懒构建。startKoin 只登记定义，不触发磁盘 I/O
        startKoinOnce()

        // 纯内存记录构建时 Key，不触碰高德 SDK；隐私说明同意后按需初始化。
        get<MapSdkInitializer>().configureBuiltInKeys(BuildConfig.AMAP_ANDROID_KEY, BuildConfig.AMAP_WEB_KEY)

        // 全部通知渠道在启动时就建好，系统通知设置里能直接看到并检查声音/横幅开关
        ScheduledReminderReceiver.ensureChannel(this)
        ArrivalAlertNotifier.ensureChannel(this)
        LiveProgressNotifier.ensureChannel(this)

        // 避免在 Application.onCreate 主线程串行 runBlocking 读盘：
        // 在后台 IO 线程池并行预热存储与核心仓库，与 MainActivity / DecorView / Compose 创建重叠执行；
        // 定时提醒仓库（IScheduledReminderRepository）与路线分组包装器改为首次使用时按需加载。
        val koin = getKoin()
        koin.get<CoroutineScope>(AppScopeQualifier).launch(Dispatchers.IO) {
            try {
                val storage = koin.get<StorageBackend>()
                if (storage.amapKeys.privacyConsent.value == true) {
                    ignoreFailure { koin.get<MapSdkInitializer>().initialize(storage.amapKeys.androidKey.value) }
                }
                koin.get<AmapSdkKeySync>().start()
                // 并发预读设置/搜索历史与收藏 7 张表，随后初始化核心仓库直接命中内存缓存
                storage.preloadCoreStores()
                koin.get<DefaultFavoritesRepository>()
                koin.get<ITransitRepository>()
                // 收藏真变了才同步桌面快捷方式和小组件
                koin.get<FavoritesShortcutWidgetSync>().start()
                rescheduleRemindersOnLaunch(koin)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                Log.w(TAG, "启动后台预热异常（将由首次访问按需加载兜底）", e)
            }
        }
    }

    /**
     * 启动时按仓库里的提醒重排一次闹钟：
     * 被系统清理 / 强制停止 / 某些 ROM 更新后丢失的闹钟，用户打开一次应用就能恢复；
     * 关机或强停期间已过期的一次性提醒沿用开机逻辑直接置为未启用，不再顺延到第二天。
     */
    private suspend fun rescheduleRemindersOnLaunch(koin: org.koin.core.Koin) {
        try {
            val reminderRepository = koin.get<IScheduledReminderRepository>()
            val scheduler = koin.get<ReminderAlarms>()
            val reminders = reminderRepository.reminders.value
            val now = System.currentTimeMillis()
            val expiredIds = ReminderAlarmScheduler.findExpiredOneTimeReminderIds(reminders, now) { id ->
                scheduler.lastScheduledTriggerMillis(id)
            }
            scheduler.rescheduleAll(reminders.filterNot { it.id in expiredIds })
            expiredIds.forEach { id ->
                ignoreFailure { reminderRepository.toggleReminder(id, false) }
            }
        } catch (e: Exception) {
            Log.w(TAG, "启动重排定时提醒失败（下次开机或改时间会再试）", e)
        }
    }

    private fun startKoinOnce() {
        // 生产环境每个进程只会走一次；Robolectric 每个用例都新建 Application，而 Koin 的全局容器跨用例保留，先停掉旧的
        if (GlobalContext.getOrNull() != null) stopKoin()
        startKoin {
            androidContext(this@TrackrApp)
            modules(appModules)
        }
    }

    private companion object {
        const val TAG = "TrackrApp"
    }
}
