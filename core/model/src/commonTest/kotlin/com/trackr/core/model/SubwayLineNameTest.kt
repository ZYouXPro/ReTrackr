package com.trackr.core.model

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 纯地铁线路名的识别：不能再用 `name.contains("地铁")` 误删公交接驳线。
 */
class SubwayLineNameTest {

    @Test
    fun realSubwayLinesAreRecognized() {
        assertTrue(isSubwayLineName("地铁1号线"))
        assertTrue(isSubwayLineName("地铁 2 号线"))
        assertTrue(isSubwayLineName("轨道交通3号线"))
        assertTrue(isSubwayLineName("地铁S1号线"))
        assertTrue(isSubwayLineName("1号线"))
        assertTrue(isSubwayLineName("地铁1号线（往象峰）"))
    }

    @Test
    fun metroFeederBusLinesAreNotSubway() {
        // 福州掌上公交实测：地铁接驳1~31号专线、长乐地铁接驳1~4号线，routeType 都是 1（公交）
        assertFalse(isSubwayLineName("地铁接驳3号专线"))
        assertFalse(isSubwayLineName("地铁接驳18号专线敬老"))
        assertFalse(isSubwayLineName("长乐地铁接驳1号线"))
        assertFalse(isSubwayLineName("地铁1号线接驳线"))
    }

    @Test
    fun ordinaryBusLinesAreNotSubway() {
        assertFalse(isSubwayLineName("1路"))
        assertFalse(isSubwayLineName("机场1号线"))
        assertFalse(isSubwayLineName(""))
    }
}
