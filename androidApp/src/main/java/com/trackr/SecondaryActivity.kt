package com.trackr

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.trackr.app.TrackrSecondaryRoot
import com.trackr.core.domain.platform.TrackingController
import com.trackr.core.navigation.ScreenKey
import kotlinx.serialization.json.Json
import org.koin.android.ext.android.get

/**
 * 二级页宿主 Activity（对齐 SoftwareUpdate / COUI-Kit Demo 的 DemoSecondaryActivity）：
 * 普通不透明 Activity，不覆盖 Window 转场、不截获根级返回，标准启动/结束完全交由 ColorOS / Android 14+
 * 执行系统原生预测性返回动画。
 */
class SecondaryActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialKey = decodeScreenKey(intent.getStringExtra(EXTRA_SCREEN_KEY))
        if (initialKey == null) {
            finish()
            return
        }
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        setContent {
            TrackrSecondaryRoot(
                initialKey = initialKey,
                onOpenSecondaryPage = { key -> open(this, key) },
                onFinish = { finish() },
            )
        }
    }

    override fun onStart() {
        super.onStart()
        get<TrackingController>().resumeInterrupted()
    }

    companion object {
        private const val EXTRA_SCREEN_KEY = "com.trackr.SECONDARY_SCREEN_KEY"
        private val screenKeyJson = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        fun encodeScreenKey(key: ScreenKey): String =
            screenKeyJson.encodeToString(ScreenKey.serializer(), key)

        fun decodeScreenKey(raw: String?): ScreenKey? =
            raw?.takeIf { it.isNotBlank() }?.let { encoded ->
                runCatching { screenKeyJson.decodeFromString(ScreenKey.serializer(), encoded) }.getOrNull()
            }

        fun open(activity: Activity, key: ScreenKey) {
            activity.startActivity(
                Intent(activity, SecondaryActivity::class.java)
                    .putExtra(EXTRA_SCREEN_KEY, encodeScreenKey(key)),
            )
        }
    }
}
