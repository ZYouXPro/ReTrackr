package com.trackr.core.designsystem.theme

import com.itos.coui.material3.CouiMaterial3Style
import com.itos.coui.theme.Coui

/**
 * COUI-Kit 全局初始化（幂等）。
 *
 * COUI 组件默认配色 / 字体通过 `CouiMaterial3Style` 跟随当前 `MaterialTheme`：强调色取 `primary` 的 HCT 增强，
 * 页面 / 卡片 / 文字取 `background` / `surfaceBright` / `onSurface` 等角色。策略只能在进程里设置一次，
 * 而 Robolectric 每个用例都会新建 Application，所以这里做幂等包装；`TrackrTheme` 也会兜底调用，
 * 保证只渲染主题、没跑 `Application.onCreate` 的宿主测试同样处于 M3 适配模式。
 */
object CouiSupport {
    @Volatile
    private var initialized = false

    fun initialize() {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            Coui.initialize(defaultStyle = CouiMaterial3Style())
            initialized = true
        }
    }
}
