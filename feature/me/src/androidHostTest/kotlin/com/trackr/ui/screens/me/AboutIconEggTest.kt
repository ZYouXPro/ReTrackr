package com.trackr.ui.screens.me

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.trackr.core.designsystem.theme.TrackrTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/**
 * 关于页图标的彩蛋：点一下从终帧走到空板（倒放），再点一下走回来（正放），两端都停住，单程 1000ms。
 *
 * 指标用「两张截图的平均像素差」而不是数墨迹像素 —— 图标底下垫了 squircle 白底，
 * 数深色像素会把白底也算进去，判不出「停住」。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w412dp-h915dp-420dpi", sdk = [34])
class AboutIconEggTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun shot(): Bitmap =
        composeTestRule.onNodeWithTag("icon").captureToImage().asAndroidBitmap()

    /** 两张图的平均通道差（0..255），完全一样就是 0。 */
    private fun diff(a: Bitmap, b: Bitmap): Double {
        check(a.width == b.width && a.height == b.height) {
            "尺寸不一致 ${a.width}x${a.height} vs ${b.width}x${b.height}"
        }
        val pa = IntArray(a.width * a.height).also { a.getPixels(it, 0, a.width, 0, 0, a.width, a.height) }
        val pb = IntArray(b.width * b.height).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) }
        var sum = 0L
        for (i in pa.indices) {
            val p = pa[i]
            val q = pb[i]
            sum += abs(((p shr 16) and 0xFF) - ((q shr 16) and 0xFF)).toLong()
            sum += abs(((p shr 8) and 0xFF) - ((q shr 8) and 0xFF)).toLong()
            sum += abs((p and 0xFF) - (q and 0xFF)).toLong()
        }
        return sum.toDouble() / (pa.size * 3)
    }

    @Test
    fun tapReversesAndPlaysBack() {
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            TrackrTheme(darkTheme = false) {
                AppIconBadge(size = 104.dp, modifier = Modifier.testTag("icon"))
            }
        }
        composeTestRule.mainClock.advanceTimeBy(100)

        val idle = shot()

        // ── 第一次点击：倒放 1000ms ──
        composeTestRule.onNodeWithTag("icon").performClick()

        composeTestRule.mainClock.advanceTimeBy(500)
        val halfDown = shot()

        composeTestRule.mainClock.advanceTimeBy(400) // 累计 900ms，还没到
        val nearEnd = shot()

        composeTestRule.mainClock.advanceTimeBy(200) // 累计 1100ms，已过终点
        val reversed = shot()

        // 不再点击，再推 600ms，应该纹丝不动
        composeTestRule.mainClock.advanceTimeBy(600)
        val held = shot()

        // ── 第二次点击：正放 1000ms ──
        composeTestRule.onNodeWithTag("icon").performClick()

        composeTestRule.mainClock.advanceTimeBy(500)
        val halfUp = shot()

        composeTestRule.mainClock.advanceTimeBy(600) // 累计 1100ms
        val back = shot()

        composeTestRule.mainClock.advanceTimeBy(600)
        val heldBack = shot()

        val dHalfDown = diff(idle, halfDown)
        val dNearEnd = diff(idle, nearEnd)
        val dDownEnd = diff(idle, reversed)
        val dMidToEnd = diff(halfDown, reversed)
        val dHeld = diff(reversed, held)
        val dHalfUp = diff(reversed, halfUp)
        val dBack = diff(idle, back)
        val dHeldBack = diff(back, heldBack)

        // 倒放确实在动，而且是单调往前推（900ms 比 500ms 更接近终点）
        assertTrue("点了之后没动", dHalfDown > 1.0)
        assertTrue("倒放 900ms 应比 500ms 更接近终点", dNearEnd > dHalfDown)
        assertTrue("倒放 500ms 应离终点还有距离", dMidToEnd > 1.0)
        // 到 1000ms 就停住了
        assertTrue("倒放结束后没有停住，diff=$dHeld", dHeld < 0.001)
        // 再点一次能正放回来，且复原到和初始逐像素一致
        assertTrue("第二次点击没有正放", dHalfUp > 1.0)
        assertTrue("正放结束后没有回到初始帧，diff=$dBack", dBack < 0.001)
        assertEquals("正放结束后不该再动", 0.0, dHeldBack, 0.001)
    }
}
