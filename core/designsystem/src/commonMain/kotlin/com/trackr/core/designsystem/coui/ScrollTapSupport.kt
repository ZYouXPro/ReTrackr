package com.trackr.core.designsystem.coui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalViewConfiguration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * 补上「滑动收尾阶段第一下点击被吞掉」的一次点击。
 *
 * 列表还在惯性滚动时，滚动容器会在 `PointerEventPass.Initial` 直接消费按下事件（用来停住惯性），
 * 随后连抬起事件一并消费；条目自己的 `clickable` / `selectable` / COUI `Item` 根本收不到按下，
 * 于是这一下只停住滚动、不触发点击，用户必须再点第二下。表现就是「滑完第一次点选项没反应」。
 *
 * 本修饰符叠在已有可点击控件上：
 * - 轻点（位移不超过 touchSlop）才触发，拖拽手势不补点击；
 * - 正常点击由原控件处理时不重复触发：按下未被滚动容器消费时，只有在内层兜底先于原控件拿到
 *   未消费的抬起事件时才补发；若原控件已经消费了抬起事件则跳过；
 * - 惯性滚动中按下已被滚动容器消费：即使抬起事件也被消费，仍补发一次点击；
 * - 嵌套的可点击控件（例如卡片里的开关按钮）用 [ScrollTapArbiter] 保证只有最内层生效。
 */
fun Modifier.tapThroughWhileScrolling(
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier = composed {
    val currentOnClick by rememberUpdatedState(onClick)
    val currentEnabled by rememberUpdatedState(enabled)
    val touchSlop = LocalViewConfiguration.current.touchSlop
    pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val downConsumedByScroll = down.isConsumed
            val start = down.position
            var moved = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) {
                    val shouldHandle = currentEnabled && !moved &&
                        (downConsumedByScroll || !change.isConsumed)
                    if (shouldHandle && ScrollTapArbiter.claim(down.id.value)) {
                        if (!change.isConsumed) change.consume()
                        currentOnClick()
                    }
                    break
                }
                if ((change.position - start).getDistance() > touchSlop) moved = true
            }
        }
    }
}

/**
 * 同一次点击里内层兜底先处理并认领后，外层兜底在极短时间内看到同一个 pointerId 就跳过，
 * 避免卡片和卡片内按钮在惯性中点击时同时触发。
 */
private object ScrollTapArbiter {
    private var claimedPointerId: Long = -1L
    private var claimedAt: TimeMark? = null

    fun claim(pointerId: Long): Boolean {
        val mark = TimeSource.Monotonic.markNow()
        val last = claimedAt
        if (last != null && claimedPointerId == pointerId && last.elapsedNow() < 8.milliseconds) {
            return false
        }
        claimedPointerId = pointerId
        claimedAt = mark
        return true
    }
}
