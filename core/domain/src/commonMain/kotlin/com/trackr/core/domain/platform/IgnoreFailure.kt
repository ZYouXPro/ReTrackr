package com.trackr.core.domain.platform

/**
 * 执行 [block] 并忽略其中抛出的任何异常。
 *
 * 等价于丢弃返回值的 `runCatching`，用于清理、通知、地图 SDK 生命周期等「失败也不影响主流程」的兜底调用；
 * 单独抽出来是为了明确表达「结果不用」的意图（Kotlin 2.5 起直接丢弃 `runCatching` 返回值会有告警）。
 */
inline fun ignoreFailure(block: () -> Unit) {
    try {
        block()
    } catch (_: Throwable) {
        // 有意忽略：兜底逻辑失败不向上传播
    }
}
