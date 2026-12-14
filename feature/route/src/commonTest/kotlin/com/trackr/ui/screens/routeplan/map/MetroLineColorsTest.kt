package com.trackr.ui.screens.routeplan.map

import com.trackr.core.model.AmapTransitSchemeResult
import com.trackr.core.model.CandidateLine
import com.trackr.core.model.MetroTransfer
import com.trackr.core.model.TransitGroup
import com.trackr.core.model.TransitLeg
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 地图上给地铁段染线路标志色：哪些段算地铁、怎么把查回来的线名匹配到这一程。
 *
 * 背景：高德公交接口**不返回线路色**，颜色得另外去车来了 / 掌上公交的站点详情里拿
 * （上游 `metros[].color`，「地铁1号线」配「230,0,42」）。这里是那套匹配逻辑的约定。
 */
class MetroLineColorsTest {

    private fun leg(index: Int, lineName: String, from: String = "人民广场") = TransitLeg(
        legIndex = index,
        fromStopName = from,
        // 给坐标：没有坐标时 selectedSchemeOverlays 会跳过这一程（拿不到画线的点）
        fromStopLat = 31.0 + index * 0.01,
        fromStopLng = 121.0 + index * 0.01,
        toStopName = "下一站",
        toStopLat = 31.005 + index * 0.01,
        toStopLng = 121.005 + index * 0.01,
        candidateLines = listOf(
            CandidateLine(cityId = "021", lineId = "l$index", lineName = lineName)
        )
    )

    private fun scheme(vararg legs: TransitLeg) = AmapTransitSchemeResult(
        title = "t",
        durationMinutes = 30,
        walkingMeters = 100,
        costYuan = "4.0",
        transferCount = (legs.size - 1).coerceAtLeast(0),
        group = TransitGroup(id = "g", name = "g", legs = legs.toList())
    )

    // ---- 线名识别 ----

    @Test
    fun metroNames_areRecognized() {
        assertTrue(looksLikeMetroLine("地铁2号线"))
        assertTrue(looksLikeMetroLine("2号线"))
        assertTrue(looksLikeMetroLine("13号线"))
        assertTrue(looksLikeMetroLine("1号线"))
        assertTrue(looksLikeMetroLine("S1号线"))
        assertTrue(looksLikeMetroLine("APM"))
    }

    @Test
    fun busNames_areNotMistakenForMetro() {
        // 公交线名里基本不会出现「N号线」，这里确认不会误判
        listOf("325", "B796", "M123", "松江1路", "机场八线", "快速公交1号线").forEach { name ->
            assertEquals(false, looksLikeMetroLine(name), "「$name」不该被当成地铁")
        }
    }

    // ---- 挑段 ----

    @Test
    fun onlyMetroLegsAreQueried_andLegIndexIsPreserved() {
        val s = scheme(
            leg(0, "325"),            // 公交
            leg(1, "地铁2号线", from = "中山公园"),
            leg(2, "B796")            // 公交
        )
        val queries = metroColorQueriesOf(s)
        assertEquals(1, queries.size)
        assertEquals(1, queries.single().legIndex)
        assertEquals("中山公园", queries.single().stopName)
        assertEquals("地铁2号线", queries.single().lineName)
    }

    @Test
    fun schemeWithoutMetro_hasNoQueries() {
        assertTrue(metroColorQueriesOf(scheme(leg(0, "325"), leg(1, "B796"))).isEmpty())
    }

    // ---- 颜色匹配 ----

    @Test
    fun matchesMetroNameWithOrWithoutPrefix() {
        val transfers = listOf(
            MetroTransfer(name = "地铁1号线", colorHex = "E6002A"),
            MetroTransfer(name = "地铁2号线", colorHex = "8CC220")
        )
        // 高德写「2号线」、上游写「地铁2号线」，要去掉前缀也能对上
        assertEquals(0xFF8CC220.toInt(), matchMetroColor(transfers, "2号线"))
        assertEquals(0xFFE6002A.toInt(), matchMetroColor(transfers, "地铁1号线"))
    }

    @Test
    fun matchesNameWithDirectionSuffix() {
        val transfers = listOf(MetroTransfer(name = "2号线（往浦东国际机场）", colorHex = "8CC220"))
        assertEquals(0xFF8CC220.toInt(), matchMetroColor(transfers, "2号线"))
    }

    @Test
    fun unknownLine_returnsNull() {
        val transfers = listOf(MetroTransfer(name = "1号线", colorHex = "E6002A"))
        assertNull(matchMetroColor(transfers, "9号线"))
    }

    @Test
    fun lineWithoutColor_returnsNull() {
        // 上游没给色（colorHex 空）时不能瞎编一个
        val transfers = listOf(MetroTransfer(name = "1号线", colorHex = ""))
        assertNull(matchMetroColor(transfers, "1号线"))
    }

    @Test
    fun parseColorHex_makesOpaqueArgb() {
        assertEquals(0xFFCC0000.toInt(), parseColorHex("CC0000"))
        assertNull(parseColorHex("xyz"))
        assertNull(parseColorHex("CC00"))
    }

    // ---- 地图覆盖物 ----

    @Test
    fun overlayCarriesMetroColorOnlyForThatLeg() {
        val s = scheme(leg(0, "325"), leg(1, "地铁2号线"))
        val overlays = selectedSchemeOverlays(
            s,
            metroColors = mapOf(1 to 0xFF8CC220.toInt())
        )
        val rides = overlays.filterIsInstance<RouteMapOverlay.Ride>()
        assertEquals(2, rides.size)
        assertNull(rides[0].lineColor, "公交段不该被染色")
        assertEquals(0xFF8CC220.toInt(), rides[1].lineColor)
    }
}
