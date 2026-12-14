package com.trackr.ui.screens.routeplan.map

import com.trackr.core.model.AmapTransitSchemeResult
import com.trackr.core.model.MetroTransfer
import com.trackr.core.model.TransitLeg

/**
 * 一次规划里需要查颜色的地铁段：上车站名 + 它属于第几程（legIndex）。
 *
 * 为什么要单独抽出来：高德的公交接口**不返回线路标志色**，颜色只能去车来了 / 掌上公交的
 * 站点详情里拿（那边的 `metros[]` 带 `color`）。所以这里只负责把「哪一段是地铁、去哪个站查」
 * 算清楚，查询本身在 ViewModel 里做。
 *
 * @param legIndex 第几程（0 开始），和 [RouteMapOverlay.Ride.legIndex] 对齐
 * @param stopName 这一程的上车站名（拿它去查这一站经过哪些地铁线）
 * @param lineName 这一程选中的线路名（如「地铁2号线」「2号线」），用来从查到的一堆线里挑出它
 */
internal data class MetroColorQuery(
    val legIndex: Int,
    val stopName: String,
    val lineName: String
)

/** 一程算不算地铁：线名里带「地铁」，或者形如「1号线」「13号线」 */
internal fun TransitLeg.isMetroLeg(): Boolean = primaryLine?.lineName?.let(::looksLikeMetroLine) == true

/**
 * 线名像不像地铁。
 *
 * 高德给的地铁线名有两种写法：「地铁2号线」（多数城市）和「2号线」。公交线名里基本不会出现
 * 单独的「N号线」，但为了不误伤，只在**确实带「地铁」**或**整串就是 N号线**时才认。
 */
internal fun looksLikeMetroLine(name: String): Boolean {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return false
    if (trimmed.contains("地铁")) return true
    return Regex("""^(\d{1,2}|[一二三四五六七八九十]{1,2}|S\d{1,2})号线$""").matches(trimmed) ||
        trimmed == "APM" || trimmed.startsWith("磁浮")
}

/**
 * 从方案里挑出要查颜色的地铁段。
 *
 * 同一站可能被多程用到（换乘站），按站名去重，避免重复请求同一个站的详情。
 */
internal fun metroColorQueriesOf(scheme: AmapTransitSchemeResult): List<MetroColorQuery> =
    scheme.group.legs
        .mapIndexedNotNull { index, leg ->
            val lineName = leg.primaryLine?.lineName ?: return@mapIndexedNotNull null
            if (!leg.isMetroLeg()) return@mapIndexedNotNull null
            val stopName = leg.fromStopName.trim()
            if (stopName.isEmpty()) return@mapIndexedNotNull null
            MetroColorQuery(legIndex = index, stopName = stopName, lineName = lineName)
        }

/**
 * 把查回来的地铁线列表按线名匹配到这一程，返回它的标志色（`AARRGGBB`）；匹配不上返回 null。
 *
 * 匹配规则放宽一点：两边都去掉「地铁」和空格再比，「地铁2号线」和「2号线」要能对上；
 * 也认「2号线（往XX方向）」这种带后缀的写法。
 */
internal fun matchMetroColor(
    transfer: List<MetroTransfer>,
    lineName: String
): Int? {
    val want = normalizeLineName(lineName)
    if (want.isEmpty()) return null
    val hit = transfer.firstOrNull { normalizeLineName(it.name) == want }
        ?: transfer.firstOrNull { normalizeLineName(it.name).startsWith(want) }
        ?: return null
    return parseColorHex(hit.colorHex)
}

/** 「地铁2号线」「2号线（往东）」→「2号线」 */
private fun normalizeLineName(raw: String): String =
    raw.replace("地铁", "")
        .substringBefore("（")
        .substringBefore("(")
        .replace(" ", "")
        .trim()

/** `RRGGBB` → 不透明的 ARGB Int；解析不出来返回 null */
internal fun parseColorHex(hex: String): Int? {
    if (hex.length != 6) return null
    val rgb = hex.toLongOrNull(16) ?: return null
    return (0xFF000000L or rgb).toInt()
}
