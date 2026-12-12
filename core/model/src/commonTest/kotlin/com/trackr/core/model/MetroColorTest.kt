package com.trackr.core.model

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * 地铁线路色的归一化。
 *
 * 两个数据源写法完全不同：车来了给 `"230,0,42"`（十进制 R,G,B），
 * 掌上公交给 `"cc0000"`（hex）。界面上要统一按 `RRGGBB` 解析成 Color。
 */
class MetroColorTest {

    @Test
    fun chelaileRgbTriplet() {
        // 上海 1 号线（红）、2 号线（黄绿）、8 号线（蓝），取自真实响应
        assertEquals("E6002A", normalizeMetroColor("230,0,42"))
        assertEquals("8CC220", normalizeMetroColor("140,194,32"))
        assertEquals("009EDB", normalizeMetroColor("0,158,219"))
    }

    @Test
    fun mygolbsHex() {
        // 掌上公交 CMD=103 的 route_color，取自真实响应
        assertEquals("CC0000", normalizeMetroColor("cc0000"))
        assertEquals("86B81C", normalizeMetroColor("86b81c"))
        assertEquals("0785F2", normalizeMetroColor("0785f2"))
    }

    @Test
    fun toleratesFormatNoise() {
        // 带 # / 带空格 / 大写
        assertEquals("CC0000", normalizeMetroColor("#cc0000"))
        assertEquals("E6002A", normalizeMetroColor(" 230 , 0 , 42 "))
        assertEquals("CC0000", normalizeMetroColor("#CC0000"))
        // 三位简写
        assertEquals("CC0000", normalizeMetroColor("c00"))
        // 带 alpha 的 8 位取后 6 位
        assertEquals("CC0000", normalizeMetroColor("FFCC0000"))
    }

    @Test
    fun rejectsGarbage() {
        assertEquals("", normalizeMetroColor(""))
        assertEquals("", normalizeMetroColor("   "))
        assertEquals("", normalizeMetroColor("not-a-color"))
        // 分量越界
        assertEquals("", normalizeMetroColor("300,0,0"))
        assertEquals("", normalizeMetroColor("1,2"))
        assertEquals("", normalizeMetroColor("12"))
    }

    @Test
    fun shortNameDropsMetroPrefix() {
        // 车来了带「地铁」前缀，掌上公交不带，界面统一显示成「1号线」
        assertEquals("1号线", MetroTransfer(name = "地铁1号线").shortName)
        assertEquals("1号线", MetroTransfer(name = "1号线").shortName)
        assertEquals("2号线", MetroTransfer(name = "地铁 2 号线").shortName)
        // 去掉前缀后什么都不剩时退回原名
        assertEquals("地铁", MetroTransfer(name = "地铁").shortName)
    }
}
