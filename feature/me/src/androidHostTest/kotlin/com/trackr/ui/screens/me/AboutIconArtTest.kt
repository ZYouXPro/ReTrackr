package com.trackr.ui.screens.me

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.trackr.core.designsystem.R
import com.trackr.core.designsystem.theme.TrackrTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/**
 * 关于页图标的几何：同一帧在任意画布尺寸下必须长得一样，两端必须干净。
 *
 * 这条测试守的是一个真出过的 bug —— `drawSplashIcon` 里「把底板放大到铺满」那层缩放
 * 一开始拿画布中心当枢轴，可那层还在 viewport 坐标里，枢轴应该是 viewport 中心。
 * 画布正好 1024 时两者相等，看起来一切正常；到关于页的 104dp（273px）图案就整体窜到右下角被裁掉。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w412dp-h915dp-420dpi", sdk = [34])
class AboutIconArtTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private var side by mutableStateOf(390.dp)
    private var progress by mutableFloatStateOf(1f)

    @Before
    fun setUp() {
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            TrackrTheme(darkTheme = false) {
                // 不要 Surface：它会铺主题底色，圆角外面就不是透明的了，量不出图案 bbox
                val image = ImageVector.vectorResource(R.drawable.ic_splash_route)
                val cache = remember { SplashPathCache() }
                Box(Modifier.size(side)) {
                    Canvas(Modifier.size(side).testTag("icon")) {
                        drawSplashIcon(image = image, t = progress, cache = cache)
                    }
                }
            }
        }
        composeTestRule.mainClock.advanceTimeBy(50)
    }

    /** 画一帧并截屏。 */
    private fun shot(side: Dp, t: Float): Bitmap {
        this.side = side
        progress = t
        composeTestRule.mainClock.advanceTimeBy(50)
        return composeTestRule.onNodeWithTag("icon").captureToImage().asAndroidBitmap()
    }

    private inline fun forEachPatternPixel(bmp: Bitmap, onHit: (x: Int, y: Int) -> Unit): Int {
        val w = bmp.width
        val h = bmp.height
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        var n = 0
        for (y in 0 until h) for (x in 0 until w) {
            val p = px[y * w + x]
            if (((p ushr 24) and 0xFF) < 8) continue
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            // 跳过底板 #F5F5F5
            if (abs(r - 0xF5) <= 6 && abs(g - 0xF5) <= 6 && abs(b - 0xF5) <= 6) continue
            n++
            onHit(x, y)
        }
        return n
    }

    /** 图案 bbox，按画布宽度归一化： [左, 上, 右, 下]。 */
    private fun patternBox(bmp: Bitmap): FloatArray {
        var minX = bmp.width; var minY = bmp.height; var maxX = -1; var maxY = -1
        forEachPatternPixel(bmp) { x, y ->
            if (x < minX) minX = x
            if (x > maxX) maxX = x
            if (y < minY) minY = y
            if (y > maxY) maxY = y
        }
        val k = 1f / bmp.width
        return floatArrayOf(minX * k, minY * k, maxX * k, maxY * k)
    }

    @Test
    fun geometryIsSizeIndependent() {
        val big = patternBox(shot(390.dp, 1f))
        val small = patternBox(shot(104.dp, 1f))

        // 归一化后应当重合，容差留给抗锯齿（273px 下 1px ≈ 0.4%）
        for (i in 0..3) {
            assertEquals("bbox[$i] 在两个尺寸下不一致", big[i], small[i], 0.006f)
        }
        // 也和桌面图标的参考框对齐（车身略偏下，是设计稿如此）
        val reference = floatArrayOf(0.162f, 0.293f, 0.864f, 0.770f)
        val names = arrayOf("左", "上", "右", "下")
        for (i in 0..3) {
            assertEquals("图案${names[i]}边和桌面图标不一致", reference[i], small[i], 0.006f)
        }
    }

    @Test
    fun endFramesAreClean() {
        // t=1：图案占底板 70.3% × 47.8%，和桌面图标一致
        val done = patternBox(shot(390.dp, 1f))
        assertEquals("图案宽度不对", 0.703f, done[2] - done[0], 0.01f)
        assertEquals("图案高度不对", 0.478f, done[3] - done[1], 0.01f)

        // t=0：只剩启动动画第 0 帧自带的一条 1px 接缝，肉眼不可见
        val residue = forEachPatternPixel(shot(390.dp, 0f)) { _, _ -> }
        assertTrue("t=0 应该几乎全空，实测残留 $residue 像素", residue < 40)
    }
}
