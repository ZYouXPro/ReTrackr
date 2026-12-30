package com.trackr.ui.platform

/**
 * 后台运行权限的引导模式：
 * - [STANDARD]：类原生 / 其他系统，可查询 AOSP 忽略电池优化状态并直接拉起一键放行弹窗；
 * - [COLOR_OS]：ColorOS（OPPO / 一加 / 真我）由「耗电管理 → 允许完全后台行为」单独控制墓碑放行，
 *   AOSP 忽略电池优化不阻止日常切后台冻结，且该开关无公开查询 API，因此固定引导至应用详情页。
 */
enum class BatteryOptimizationMode {
    STANDARD,
    COLOR_OS
}

data class BatteryOptimizationStatus(
    val mode: BatteryOptimizationMode = BatteryOptimizationMode.STANDARD,
    /** 仅 [BatteryOptimizationMode.STANDARD] 有效；[BatteryOptimizationMode.COLOR_OS] 为 null（不误报状态） */
    val ignoring: Boolean? = null
)

/**
 * 系统后台运行 / 电池优化设置入口。
 * Android 实现在 `:androidApp` 的 `PlatformBridgeModule`。
 */
interface BatteryOptimizationAccess {
    /** 当前平台模式与放行状态 */
    fun status(): BatteryOptimizationStatus

    /**
     * 打开对应后台运行授权入口：
     * - [BatteryOptimizationMode.COLOR_OS]：直达应用详情页，引导在「耗电管理」中开启「允许完全后台行为」；
     * - [BatteryOptimizationMode.STANDARD]：未放行时直弹系统一键授权框，已放行或受限时回落系统设置页。
     */
    fun openSettings(): Boolean
}
