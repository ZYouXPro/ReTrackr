package com.trackr.ui.platform

/**
 * 平台是否支持多 Activity 系统原生预测性返回转场（Android 14 / API 34+）。
 * 不支持的系统版本隐藏设置页开关并始终使用单 Activity 内转场。
 */
interface NativePredictiveBackAccess {
    val isSupported: Boolean
}
