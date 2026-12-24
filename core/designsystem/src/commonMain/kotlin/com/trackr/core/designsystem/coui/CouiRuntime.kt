package com.trackr.core.designsystem.coui

/**
 * 运行环境探测：Robolectric 的本地图形后端无法编译 COUI 的 AGSL 着色器（运行时模糊 / 轮廓光），
 * 主机测试里退回不含着色器的同色系绘制路径；真机与模拟器始终走完整 COUI-Kit 渲染。
 */
object CouiRuntime {
    val isRobolectric: Boolean by lazy {
        val fingerprint = runCatching { android.os.Build.FINGERPRINT }.getOrNull().orEmpty()
        fingerprint.startsWith("robolectric", ignoreCase = true) ||
            runCatching { Class.forName("org.robolectric.Robolectric") }.isSuccess
    }
}
