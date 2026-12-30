package com.trackr.platform.speech

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.trackr.core.domain.platform.Announcer
import com.trackr.core.domain.platform.ignoreFailure
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

/**
 * 「读给我听」的 Android 实现（重构计划 §8.6）：系统 TextToSpeech，不加新依赖。
 *
 * - 懒初始化：第一次 [speak] 才创建引擎（不在 `Application.onCreate` 里建，构造是异步回调，不挡主线程）。
 *   初始化失败、不支持中文或 [initTimeoutMillis] 内没回调，就当读不了，[speak] 返回 false，引擎随即释放；
 *   下次再点会重新试（用户可能刚装了朗读引擎）。
 * - 音频焦点：读之前申请 `AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE`（播报时暂停音乐与其他音频并抑制杂音干扰），读完、出错或 [stop] 时归还让音乐恢复。
 * - 释放：最后一次读完 [idleShutdownMillis]（5 分钟）没再用就 `shutdown()`；Koin 关闭时调 [shutdown]。
 *
 * 引擎和焦点只在 [mainDispatcher] 上读写；[stop]、[shutdown] 要在主线程调（ViewModel.onCleared、Koin 关闭都在主线程）。
 */
class AndroidTtsAnnouncer(
    context: Context,
    /** 进程级作用域（Koin 的 app scope），放空闲释放的计时 */
    private val scope: CoroutineScope,
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
    private val initTimeoutMillis: Long = INIT_TIMEOUT_MILLIS,
    private val idleShutdownMillis: Long = IDLE_SHUTDOWN_MILLIS,
    /** 建引擎（测试可替换）；默认用系统默认引擎 */
    private val createEngine: (Context, TextToSpeech.OnInitListener) -> TextToSpeech = { ctx, listener ->
        TextToSpeech(ctx, listener)
    }
) : Announcer {

    private val appContext: Context = context.applicationContext ?: context
    private val audioManager: AudioManager? = appContext.getSystemService(AudioManager::class.java)

    private var engine: TextToSpeech? = null
    private var ready: CompletableDeferred<Boolean>? = null
    private var focusRequest: AudioFocusRequest? = null
    private var idleJob: Job? = null
    private var focusTimeoutJob: Job? = null
    private var utteranceSeq = 0
    private var activeUtteranceId: String? = null

    /** 当前引擎已经设好中文、挂好进度回调与音频属性 */
    private var languageReady = false

    /** 语音导航提示音属性：TTS 输出与独占短暂焦点申请共用同一份属性，播报时暂停音乐/视频确保清晰可听 */
    private val speechAudioAttributes: AudioAttributes by lazy {
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
    }

    /** 显式满音量输出（相对当前媒体/导航音量），避免部分引擎默认偏小声 */
    private val speechParams: Bundle by lazy {
        Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }
    }

    /** 当前引擎（测试用）；没建或已释放为 null */
    internal val currentEngine: TextToSpeech? get() = engine

    override suspend fun speak(text: String): Boolean = withContext(mainDispatcher) {
        val sentence = text.trim()
        if (sentence.isEmpty()) return@withContext true
        idleJob?.cancel()
        val tts = awaitEngine()
        if (tts == null) {
            release()
            return@withContext false
        }
        requestFocus()
        val id = "trackr_say_${++utteranceSeq}"
        activeUtteranceId = id
        if (tts.speak(sentence, TextToSpeech.QUEUE_FLUSH, speechParams, id) != TextToSpeech.SUCCESS) {
            Log.w(TAG, "TextToSpeech.speak failed for utterance=$id")
            activeUtteranceId = null
            abandonFocus()
            scheduleIdleShutdown()
            return@withContext false
        }
        scheduleFocusTimeout(id)
        true
    }

    override fun stop() {
        activeUtteranceId = null
        engine?.stop()
        abandonFocus()
        if (engine != null) scheduleIdleShutdown()
    }

    /** 立即释放引擎和音频焦点（Koin 关闭时调）；之后再 [speak] 会重新初始化 */
    fun shutdown() {
        idleJob?.cancel()
        idleJob = null
        release()
    }

    /** 拿到能用的引擎；读不了返回 null */
    private suspend fun awaitEngine(): TextToSpeech? {
        val pending = ready ?: CompletableDeferred<Boolean>().also { deferred ->
            ready = deferred
            // 初始化回调可能在构造函数里同步回来（绑定失败时），所以先把 deferred 放好再建
            engine = createEngine(appContext) { status -> deferred.complete(status == TextToSpeech.SUCCESS) }
        }
        val initialized = withTimeoutOrNull(initTimeoutMillis) { pending.await() } ?: false
        val tts = engine ?: return null
        if (!initialized) {
            Log.w(TAG, "TextToSpeech initialization failed or timed out")
            return null
        }
        if (!languageReady) {
            val supported = CHINESE_LOCALES.any { locale ->
                val result = tts.setLanguage(locale)
                result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
            }
            if (!supported) {
                Log.w(TAG, "TextToSpeech does not support Chinese locales")
                return null
            }
            ignoreFailure { tts.setAudioAttributes(speechAudioAttributes) }
            tts.setOnUtteranceProgressListener(progressListener)
            languageReady = true
        }
        return tts
    }

    /** 读完 / 出错时归还焦点并开始空闲计时；回调在引擎的线程上，切回主线程再动 */
    private val progressListener = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) = Unit

        override fun onDone(utteranceId: String?) = onUtteranceFinished(utteranceId)

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String?) = onUtteranceFinished(utteranceId)

        override fun onError(utteranceId: String?, errorCode: Int) {
            Log.w(TAG, "TextToSpeech utterance error id=$utteranceId code=$errorCode")
            onUtteranceFinished(utteranceId)
        }

        // 被下一句打断（QUEUE_FLUSH）或 stop()：焦点由新的一句或 stop() 处理
        override fun onStop(utteranceId: String?, interrupted: Boolean) = Unit
    }

    private fun onUtteranceFinished(utteranceId: String?) {
        scope.launch(mainDispatcher) {
            // 已经被新的一句顶掉：旧句子的晚到回调不能把新句子的音频焦点撤掉
            if (utteranceId != null && activeUtteranceId != null && utteranceId != activeUtteranceId) {
                return@launch
            }
            activeUtteranceId = null
            abandonFocus()
            scheduleIdleShutdown()
        }
    }

    private fun requestFocus() {
        val manager = audioManager ?: return
        val request = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
            .setAudioAttributes(speechAudioAttributes)
            .build()
            .also { focusRequest = it }
        manager.requestAudioFocus(request)
    }

    private fun scheduleFocusTimeout(utteranceId: String) {
        focusTimeoutJob?.cancel()
        focusTimeoutJob = scope.launch(mainDispatcher) {
            delay(FOCUS_TIMEOUT_MILLIS)
            if (activeUtteranceId == utteranceId) {
                Log.w(TAG, "TextToSpeech utterance timed out without callback, releasing focus: $utteranceId")
                activeUtteranceId = null
                abandonFocus()
                scheduleIdleShutdown()
            }
        }
    }

    private fun abandonFocus() {
        focusTimeoutJob?.cancel()
        focusTimeoutJob = null
        val request = focusRequest ?: return
        focusRequest = null
        audioManager?.abandonAudioFocusRequest(request)
    }

    private fun scheduleIdleShutdown() {
        idleJob?.cancel()
        idleJob = scope.launch(mainDispatcher) {
            delay(idleShutdownMillis)
            idleJob = null
            release()
        }
    }

    private fun release() {
        activeUtteranceId = null
        abandonFocus()
        engine?.let { tts ->
            tts.stop()
            tts.shutdown()
        }
        engine = null
        languageReady = false
        ready = null
    }

    companion object {
        private const val TAG = "AndroidTtsAnnouncer"

        /** 按优先级尝试的中文 Locale：兼容只声明 zh 或 zh_CN 的不同厂商 TTS 引擎 */
        private val CHINESE_LOCALES = listOf(Locale.CHINA, Locale.SIMPLIFIED_CHINESE, Locale.CHINESE)

        /** 等引擎初始化回调最多这么久 */
        const val INIT_TIMEOUT_MILLIS: Long = 5_000L

        /** 兜底归还音频焦点的最长等待时间（防引擎在后台卡死不回调 onDone，导致背景音乐一直被占住） */
        const val FOCUS_TIMEOUT_MILLIS: Long = 15_000L

        /** 读完后这么久没再用就释放引擎 */
        const val IDLE_SHUTDOWN_MILLIS: Long = 5 * 60_000L
    }
}
