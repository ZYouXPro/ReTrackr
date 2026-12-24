package com.trackr.core.model

import kotlinx.serialization.Serializable

/**
 * 数据源标识：全国来乐数据 vs 全国恭交数据
 */
@Serializable
enum class DataSourceType(val displayName: String) {
    CHELAILE("来乐数据"),
    MYGOLBS("恭交数据"),
    LENZ("初心数据")
}

/**
 * 引擎运行模式：来乐数据 / 恭交数据 / 初心数据
 */
@Serializable
enum class EngineMode(val displayName: String, val shortLabel: String) {
    CHELAILE("来乐数据", "来乐数据"),
    MYGOLBS("恭交数据", "恭交数据"),
    LENZ("初心数据", "初心数据")
}

/**
 * 城市实体（聚合车来了 cityId、掌上公交 cityCode 与朗斯掌上出行 Server 信息）
 */
@Serializable
data class TransitCity(
    val cityId: String,
    val cityName: String,
    val pinyin: String = "",
    val supportSubway: Boolean = false,
    val isHot: Boolean = false,
    val mygolbsCityCode: String? = null,
    val province: String = "",
    val lenzServerIp: String? = null,
    val lenzServerPort: Int? = null,
    val lenzAreaCode: String? = null,
    /** 朗斯县级公交的上级地级市（如「范县」→「濮阳」），用于同城县级服务器联查 */
    val lenzRegion: String? = null,
    /** 通用上级地级市（如「北流」→「玉林」、「范县」→「濮阳」），覆盖所有数据源的县级城市层级展示与定位校验 */
    val parentCity: String? = null
) {
    /** 上级地级市（优先通用字段，兼容旧数据的 [lenzRegion]） */
    val effectivePrefecture: String?
        get() = parentCity?.trim()?.takeIf { it.isNotBlank() }
            ?: lenzRegion?.trim()?.takeIf { it.isNotBlank() }

    /** 是否为县级城市（有上级地级市且与自身不同名） */
    val isCountyLevel: Boolean
        get() {
            val pref = effectivePrefecture ?: return false
            val cleanPref = ProvinceCityCatalog.cleanCityName(pref)
            val cleanSelf = ProvinceCityCatalog.cleanCityName(cityName)
            return cleanPref.isNotBlank() && cleanPref != cleanSelf
        }

    /**
     * 城市全局唯一标识（用于 Compose 列表 key，防止仅支持单数据源时 cityId 为空导致 key 重复崩溃）
     */
    val uniqueKey: String
        get() = when {
            cityId.isNotBlank() -> "cl_${cityId}_$cityName"
            !mygolbsCityCode.isNullOrBlank() -> "mg_${mygolbsCityCode}_$cityName"
            !lenzServerIp.isNullOrBlank() -> "lz_${cityName}_$lenzServerIp"
            else -> "name_$cityName"
        }

    /**
     * 判断是否为同一个城市（支持车来了/掌上公交跨数据源聚合匹配）
     */
    fun matchesCity(other: TransitCity?): Boolean {
        if (other == null) return false
        if (this === other) return true

        // 1. 若双方均具备非空的车来了 cityId，优先以严格 cityId 对比
        if (cityId.isNotBlank() && other.cityId.isNotBlank()) {
            return cityId == other.cityId
        }

        // 2. 至少一方缺失 cityId（如仅掌上公交支持的城市、或 GPS 逆地理推断出的城市对象）
        // 核心依据：城市名称必须一致（归一化对比，如 "莆田" 与 "莆田市"）
        val selfClean = ProvinceCityCatalog.cleanCityName(cityName)
        val otherClean = ProvinceCityCatalog.cleanCityName(other.cityName)
        if (selfClean.isBlank() || selfClean != otherClean) {
            return false
        }

        // 3. 若名称归一化一致，且双方均有省份信息，则省份不能冲突（防止跨省同名县区误匹配）
        val selfProv = province.ifBlank { ProvinceCityCatalog.inferProvince(cityName, mygolbsCityCode ?: lenzAreaCode) }
        val otherProv = other.province.ifBlank { ProvinceCityCatalog.inferProvince(other.cityName, other.mygolbsCityCode ?: other.lenzAreaCode) }
        if (selfProv.isNotBlank() && otherProv.isNotBlank() && selfProv != "其他" && otherProv != "其他") {
            return selfProv == otherProv
        }

        return true
    }
}

/**
 * 只由朗斯「掌上出行」支撑的县级城市（车来了与掌上公交都没有这个城市）
 */
val TransitCity.isLenzOnlyCity: Boolean
    get() = cityId.isBlank() &&
        mygolbsCityCode.isNullOrBlank() &&
        !lenzServerIp.isNullOrBlank()

/**
 * 这个城市能被哪些数据源查到，顺序即优先顺位：来乐 > 恭交 > 初心。
 *
 * 各数据源的覆盖范围是重叠 + 互补的：地级市三家大多都有，县级城市往往只有一家。
 */
fun TransitCity.supportedEngineModes(): List<EngineMode> = buildList {
    if (cityId.isNotBlank()) add(EngineMode.CHELAILE)
    if (!mygolbsCityCode.isNullOrBlank()) add(EngineMode.MYGOLBS)
    if (!lenzServerIp.isNullOrBlank()) add(EngineMode.LENZ)
}

/**
 * 这个城市**这一次**该用哪个数据源。
 *
 * [preferred] 是用户在「我的」里选的默认数据源，支持这个城市就用它；不支持就临时借这个城市
 * 能用的第一顺位源。之所以只在查询时按城市算、不回写设置，是因为回写会让用户在别的城市的
 * 选择被悄悄改掉：出差到只支持初心的县城一次，回上海后就一直在用初心数据了。
 *
 * 一个源都不支持时仍用 [preferred]，让请求照常发出并按上游的失败 / 空结果处理，
 * 而不是把「查不到」伪装成别的问题。
 */
fun TransitCity.effectiveEngineMode(preferred: EngineMode): EngineMode {
    val supported = supportedEngineModes()
    return if (preferred in supported) preferred else supported.firstOrNull() ?: preferred
}

/**
 * 线路运营状态
 */
@Serializable
enum class LineOperatingState(val code: Int, val defaultLabel: String) {
    RUNNING(0, "运营中"),
    WAITING(-1, "等待发车"),
    SUSPENDED(-2, "临时停运"),
    ENDED(-3, "末班已过"),
    NO_REALTIME(1, "未开通实时")
}

/**
 * 公交线路方向摘要
 */
@Serializable
data class BusLineDirection(
    val lineId: String,
    val name: String,
    val lineNo: String = "",
    val direction: Int = 0,
    val startStop: String,
    val endStop: String,
    val firstTime: String = "",
    val lastTime: String = "",
    val price: String = "",
    val source: DataSourceType = DataSourceType.CHELAILE,
    val mygolbsCityCode: String = "",
    val mygolbsCityName: String = "",
    /** 线路级标签（如「敬老专线」）：车来了 lineDisplayTags / 掌上公交按线路名识别 */
    val lineTags: List<String> = emptyList()
)

/**
 * 聚合了正反两个方向的公交线路（用于搜索结果或列表展示）
 */
@Serializable
data class BusLineSummary(
    val name: String,
    val lineNo: String,
    val isSubway: Boolean = false,
    val directions: List<BusLineDirection>,
    val source: DataSourceType = DataSourceType.CHELAILE
) {
    val primaryDirection: BusLineDirection?
        get() = directions.firstOrNull { it.direction == 0 } ?: directions.firstOrNull()
}

/**
 * 公交站可换乘的一条地铁线路。
 *
 * 两个数据源给的字段名和颜色写法都不一样，解析时已经统一到这里：
 *
 * | 来源 | 名字 | 颜色 | 其他 |
 * | --- | --- | --- | --- |
 * | 车来了 `metros[]` | `fullName`「地铁1号线」 | `color`「230,0,42」(R,G,B) | `lineId` / `lineNo` |
 * | 车来了 `subwayV2Lines[].line` | `lineName` | `bgColor`「230,0,42」 | `sublines[]` 有方向和首末班 |
 * | 掌上公交 `StationRelatedRouteName[]` | `routename`「1号线」 | `route_color`「cc0000」(hex) | `route_stationname` 地铁站名 |
 */
@Serializable
data class MetroTransfer(
    /** 上游原样给的名字，如「地铁1号线」「1号线」 */
    val name: String,
    /** 线路色，统一成 `RRGGBB`（不带 `#`）；上游没给就是空串 */
    val colorHex: String = "",
    /** 上游的地铁线路 id（只有车来了给） */
    val lineId: String = "",
    /** 换乘方向（只有车来了附近站给，如「富锦路」） */
    val destName: String = "",
    /** 换乘的地铁站名（只有掌上公交给，如「人民广场（地铁站）」） */
    val stationName: String = "",
) {
    /**
     * 界面用的短名：去掉「地铁」前缀和空格，「地铁1号线」→「1号线」。
     *
     * 两个数据源一个带前缀一个不带，不归一的话走向条里会一条「地铁1号线」一条「2号线」，
     * 宽度参差不齐。配上线路色块之后，「1号线」本身已经说明是地铁了。
     */
    val shortName: String
        get() = name.replace("地铁", "").replace(" ", "").trim().ifBlank { name }
}

/**
 * 把上游各种写法的线路色归一成 `RRGGBB`（不带 `#`）。解析不出来返回空串。
 *
 * 见过的两种写法：车来了的 `"230,0,42"`（十进制 R,G,B）、掌上公交的 `"cc0000"`（hex）。
 * 也可能带 `#` 前缀或不足 6 位，这里一并兜住。
 */
fun normalizeMetroColor(raw: String): String {
    val text = raw.trim().removePrefix("#")
    if (text.isEmpty()) return ""
    if (text.contains(',')) {
        val parts = text.split(',').map { it.trim().toIntOrNull() }
        if (parts.size < 3 || parts.any { it == null }) return ""
        val (r, g, b) = parts
        if (r == null || g == null || b == null) return ""
        if (r !in 0..255 || g !in 0..255 || b !in 0..255) return ""
        return hex2(r) + hex2(g) + hex2(b)
    }
    // 纯 hex：可能是 RRGGBB / AARRGGBB / RGB
    return when (text.length) {
        6 -> if (text.all { it.isHexDigit() }) text.uppercase() else ""
        8 -> if (text.all { it.isHexDigit() }) text.takeLast(6).uppercase() else ""
        3 -> if (text.all { it.isHexDigit() }) text.map { "$it$it" }.joinToString("").uppercase() else ""
        else -> ""
    }
}

private fun Char.isHexDigit(): Boolean = this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'

private fun hex2(value: Int): String = value.toString(16).padStart(2, '0').uppercase()

/**
 * 线路上的站点实体
 */
@Serializable
data class BusStop(
    val stopId: String,
    val name: String,
    val order: Int, // 1-based 站序
    val wgsLat: Double = 0.0,
    val wgsLng: Double = 0.0,
    val physicalStId: String? = null,
    val namesakeStId: String? = null,
    val statusNote: String? = null, // 如掌上公交“响应式停靠”、“临时不停靠”
    /**
     * 该站本轮**暂时不停靠**（车来了「该站不停靠」、掌上公交 stationsStatus=0）。
     *
     * 和 [statusNote] 的区别：`statusNote` 是给用户看的说明文字（还有「只上不下」「响应式停靠」等），
     * 这个标记是给界面判断用的——走向条要单独标出来、不能和「条件停靠」混成一个样式。
     */
    val isSuspended: Boolean = false,
    val metroTransfers: List<MetroTransfer> = emptyList()
) {
    companion object {
        /**
         * 「暂时不停靠」的说明文字：车来了、掌上公交两个数据源共用一套说法，
         * 用户看到的就是官方 App 里那句「该站不停靠」。
         */
        const val SUSPENDED_NOTE: String = "该站不停靠"
    }
}

/**
 * 车内拥挤度（两个数据源归一后的语义等级）。
 *
 * 掌上公交 CMD=104 `list[].crowdStatus`：0=不拥挤、1=适中、2=拥挤、3=满载、空=未知；
 * 车来了 `capacity` / `busTagList` 的「拥挤度_N」：1=不拥挤、2=适中、3=拥挤。
 */
@Serializable
enum class BusCrowdLevel(val label: String) {
    UNKNOWN(""),
    COMFORTABLE("不拥挤"),
    MODERATE("适中"),
    CROWDED("拥挤"),
    FULL("满载")
}

/** 站间路段路况（掌上公交 CMD=104 `speedlist[].co`：green / orange / red） */
@Serializable
enum class SegmentTrafficLevel(val label: String) {
    UNKNOWN(""),
    SMOOTH("畅通"),
    SLOW("缓行"),
    CONGESTED("拥堵")
}

/** 一段站间路况：从 [fromOrder] 站到 [toOrder] 站 */
@Serializable
data class RouteSegmentTraffic(
    val fromOrder: Int,
    val toOrder: Int,
    val level: SegmentTrafficLevel = SegmentTrafficLevel.UNKNOWN,
    val speedKmh: Double? = null,
    val distanceMeters: Int? = null
)

/**
 * 实时在途公交车实体
 * @param order 正在接近（或已停靠）的目标站点 1-based 站序
 * @param segmentProgress 车辆在 (order-1) -> order 之间的插值比例 [0.0, 1.0]；已到站时恒为 1.0
 * @param isArrived true = 已到站停靠 (state == 1)，false = 在途行驶 (state == 0)
 * @param etaSeconds 距离当前查询目标站（或终点站）的剩余秒数，<=0 表示无预测或已过站
 */
@Serializable
data class LiveBus(
    val busId: String,
    val plateOrFleetNo: String,
    val order: Int,
    val segmentProgress: Float = 1.0f,
    val isArrived: Boolean = false,
    val wgsLat: Double = 0.0,
    val wgsLng: Double = 0.0,
    val speedKmh: Double = 0.0,
    val capacityLevel: Int = 0, // 0=舒适, 1=适中, 2=拥挤, -1=未知（旧字段，保留兼容）
    val distanceToTargetMeters: Int? = null,
    val etaSeconds: Int = -1,
    val expectedArrivalTimeText: String? = null, // 如 "21:03"
    val nextStopName: String? = null,
    /** 车内拥挤度（归一后的语义等级；UNKNOWN 不展示） */
    val crowdLevel: BusCrowdLevel = BusCrowdLevel.UNKNOWN,
    /** 车辆标签：无障碍 / 铛铛车 / 空调 等（上游原始标签文案） */
    val vehicleTags: List<String> = emptyList()
) {
    /** 无障碍车辆 */
    val isAccessible: Boolean
        get() = vehicleTags.any { it.contains("无障碍") }

    /**
     * 过滤系统内部机器哈希（如 40 位 SHA-1）后的友好展示名称
     */
    val friendlyPlate: String
        get() = sanitizePlateOrFleetNo(plateOrFleetNo).ifBlank {
            if (isArrived) "已到站车辆" else "在途车辆"
        }

    /**
     * [segmentProgress] 是否可信：上游已到站，或车辆坐标有效。
     * 车辆坐标缺失时上游投影默认返回 1.0，只能用于 UI 展示，不能作为到站判定依据。
     */
    val hasValidProgress: Boolean
        get() = isArrived || (wgsLat != 0.0 && wgsLng != 0.0)
}

/**
 * 车牌/自编号有效性过滤与清洗：
 * 过滤掉系统内部生成的机器标识（如车来了的 32 位 MD5、40 位 SHA-1 内部 busId、UUID 等），
 * 仅保留人类可读的真实车牌（如“沪A·D8866”）或车辆自编号（如“417”、“K102”）。
 */
fun sanitizePlateOrFleetNo(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    val trimmed = raw.trim()
    val hasChinese = trimmed.any { it in '\u4e00'..'\u9fa5' }
    if (hasChinese) {
        return if (trimmed.length <= 12) trimmed else ""
    }
    // 无汉字时：判定是否为长机器标识（如 40 位 SHA-1、32 位 MD5、UUID、或长数字串）
    val isMachineId = trimmed.length >= 10 || (trimmed.contains('-') && trimmed.length >= 8)
    if (isMachineId) {
        return ""
    }
    // 纯英文/数字/常见符号的自编号，控制在合理长度内
    return if (trimmed.all { it.isLetterOrDigit() || it in "·- " }) trimmed else ""
}

/**
 * 完整线路详情（含站点序列、全线车辆、反向线路信息、运营状态）
 */
@Serializable
data class BusLineDetail(
    val line: BusLineDirection,
    val reverseDirection: BusLineDirection? = null,
    val stops: List<BusStop>,
    val buses: List<LiveBus>,
    val operatingState: LineOperatingState = LineOperatingState.RUNNING,
    val statusDescription: String = "",
    val nextDepartureFromStart: String? = null,
    val targetOrder: Int = 0,
    val updatedAtMillis: Long = defaultNowMillis(),
    /** 站间路况分段（掌上公交 CMD=104 speedlist/dislist；车来了暂无，为空） */
    val segmentTraffic: List<RouteSegmentTraffic> = emptyList()
)

/**
 * 附近站点卡片中的单条途经线路实时状态
 */
@Serializable
data class NearbyStopLineStatus(
    val line: BusLineDirection,
    val targetOrder: Int,
    val targetStopId: String,
    val targetStopName: String,
    val statusText: String = "",
    val preArrivalTime: String? = null,
    val approachingBuses: List<LiveBus> = emptyList()
)

/**
 * 附近公交站实体
 */
@Serializable
data class NearbyStop(
    val stopId: String,
    val name: String,
    val distanceMeters: Int? = null,
    val wgsLat: Double = 0.0,
    val wgsLng: Double = 0.0,
    val physicalStId: String? = null,
    val namesakeStId: String? = null,
    val isSubway: Boolean = false,
    val lines: List<NearbyStopLineStatus> = emptyList(),
    val subwayLineNames: List<String> = emptyList(),
    /**
     * 这一站经过的地铁线（含**线路标志色**）。
     *
     * [subwayLineNames] 只有名字，颜色在上游 `metros[]` 里，以前解析出来就扔了。
     * 路线规划页要给地图上的地铁段染上线路色，只能从这里拿。
     */
    val metroTransfers: List<MetroTransfer> = emptyList(),
    val source: DataSourceType = DataSourceType.CHELAILE,
    /**
     * 同名站台数：这个站名下一共有几个站台。
     * 车来了取上游的 `namesakeStSize`；掌上公交按 CMD=103 站表里同名站的坐标聚类数。
     * 首页卡片用它写「2 个同名站台」；站点页用它决定要不要画「换向」。1 = 只有一个，不写。
     */
    val platformCount: Int = 1
)

/**
 * 判断是否为纯地铁站点（仅用于剔除无法提供地面实时公交追踪的独立地铁站，绝不误伤同名地面公交站）。
 *
 * 识别规则：
 * 1. 结构化标记：[NearbyStop.isSubway] 为 true。
 * 2. 车来了地铁站标记：站点名称以 "（M）" 或 "(M)" 结尾（如 "湖滨中路站（M）"）。
 * 3. 掌上公交地铁站标记：站点名称包含 "（地铁站）" 或 "(地铁站)"（如 "湖滨中路（地铁站）"）。
 *
 * 注意：不使用模糊的 "地铁" 匹配或 "endsWith(\"地铁站\")"，以防误伤名称以地铁站命名的普通地面公交站（如 "高新园地铁站" 公交停靠站）。
 */
val NearbyStop.isPureSubwayStation: Boolean
    get() {
        if (isSubway) return true
        val trimmed = name.trim()
        return trimmed.endsWith("（M）", ignoreCase = true) ||
                trimmed.endsWith("(M)", ignoreCase = true) ||
                trimmed.contains("（地铁站）") ||
                trimmed.contains("(地铁站)")
    }

/**
 * 判断线路名是否为纯地铁线路（仅用于剔除第三方数据源无法提供实时在途数据的地铁线）。
 *
 * 不能用 `name.contains("地铁")`：福州「地铁接驳3号专线」「长乐地铁接驳1号线」是公交接驳线，
 * 按关键词一刀切会把它们连同地铁站里的实时线路一起过滤掉。
 * 只认「地铁/轨道交通 + 编号 + 号线」或「编号 + 号线」，并排除接驳、专线等公交特征词。
 */
fun isSubwayLineName(name: String): Boolean {
    val normalized = name
        .replace(" ", "")
        .replace("\u3000", "")
        .substringBefore('(')
        .substringBefore('（')
        .trim()
    if (normalized.isBlank()) return false
    if (SUBWAY_EXCLUDE_KEYWORDS.any { normalized.contains(it) }) return false
    return SUBWAY_LINE_NAME_REGEX.matches(normalized) || BARE_NUMBER_LINE_NAME_REGEX.matches(normalized)
}

private val SUBWAY_EXCLUDE_KEYWORDS = listOf("接驳", "专线", "公交", "巴士", "快线", "环线", "班车", "社区", "高峰")

private val SUBWAY_LINE_NAME_REGEX = Regex("""^(?:地铁|轨道交通)[A-Za-z]?\d+号线$""")

private val BARE_NUMBER_LINE_NAME_REGEX = Regex("""^[A-Za-z]?\d+号线$""")

/**
 * 混合搜索结果
 */
@Serializable
data class TransitSearchResult(
    val keyword: String,
    val lines: List<BusLineSummary> = emptyList(),
    val stops: List<NearbyStop> = emptyList()
)

/**
 * 发车时刻表时段分块
 */
@Serializable
data class TimetableSegment(
    val fromTime: String,
    val toTime: String,
    val intervalMinutes: Int = -1,
    val intervalTips: String = "",
    val departures: List<String> = emptyList()
)

/**
 * 始发站发车时刻表（含今日预测与昨日实际班次回落）
 */
@Serializable
data class LineTimetable(
    val lineId: String,
    val lineName: String,
    val nextDeparture: String? = null,
    val nextDepartureSource: String? = null, // "今日发车预测" | "昨日实际班次"
    val todayDepartures: List<String> = emptyList(),
    val yesterdayDepartures: List<String> = emptyList(),
    val segments: List<TimetableSegment> = emptyList(),
    val depDesc: String = ""
)

/**
 * 收藏的「线路 + 候车站」组合（用于首页通勤卡、桌面小组件、一键通知栏追踪）
 */
@Serializable
data class FavoriteStationLine(
    val id: String, // "${cityId}_${lineId}_${targetOrder}"
    val cityId: String,
    val cityName: String,
    val lineId: String,
    val lineName: String,
    val lineNo: String = "",
    val direction: Int = 0,
    val startStop: String,
    val endStop: String,
    val targetStopId: String,
    val targetStopName: String,
    val targetOrder: Int,
    val totalStops: Int = 0,
    val wgsLat: Double = 0.0,
    val wgsLng: Double = 0.0,
    val source: DataSourceType = DataSourceType.CHELAILE,
    val mygolbsCityCode: String = "",
    val addedAtMillis: Long = defaultNowMillis()
)

/**
 * 分组换乘单程的追踪阶段：
 * - [WAITING_BOARD] 等车阶段，目标是上车站（fromStopOrder），只考虑未过上车站的车
 * - [ON_BOARD] 已上车阶段，锁定具体车辆，目标是下车站（toStopOrder）
 * - [SINGLE] 单线路（非分组）追踪，保留原有“车到我所在站”语义
 */
@Serializable
enum class LegPhase {
    SINGLE,
    WAITING_BOARD,
    ON_BOARD
}

/**
 * 实时乘车/候车通知栏追踪会话状态
 */
@Serializable
data class TrackingSessionState(
    val isActive: Boolean = false,
    val cityId: String = "",
    val lineId: String = "",
    val lineName: String = "",
    val endStopName: String = "",
    val targetStopId: String = "",
    val targetStopName: String = "",
    val targetOrder: Int = 0,
    val totalStops: Int = 0,
    val startTrackingOrder: Int = 1,
    val currentBusId: String? = null,
    val currentBusOrder: Int = 0,
    val currentBusProgress: Float = 0f,
    val isBusArrivedAtStop: Boolean = false,
    /**
     * 车只是**即将进站**：已经走到本站这一格、还没停靠，ETA 落在进站区间。
     *
     * 必须和 [isBusArrivedAtStop] 分开：[isBusArrivedAtStop] 为上车判定故意放宽（含「马上进站」，
     * 宁可早提醒也别让人错过车），拿它做显示就会把「即将进站」写成「到站了」——车还在站前几百米，
     * 通知已经让人「快去上车」。显示一律用 [com.trackr.core.domain.arrival.ArrivalText.stateForSession]，
     * 它会先看这个字段。
     */
    val isBusImminent: Boolean = false,
    val stopsRemaining: Int = -1,
    val etaSeconds: Int = -1,
    val expectedArrivalTime: String? = null,
    val alertThresholdStops: Int = 2,
    val hasTriggeredApproachingAlert: Boolean = false,
    val hasTriggeredArrivedAlert: Boolean = false,
    /**
     * 这辆车已经发过「即将到站」提醒。
     *
     * 和 [hasTriggeredApproachingAlert] 分开：那一条是「提前 N 站」的提醒，车还在两三站外就发了；
     * 这一条要等到车真的走到本站这一格（剩 0 站、还没停靠）才发。两个时刻差着几分钟，
     * 共用一个标志的话第二个永远不会发出来。
     */
    val hasTriggeredImminentAlert: Boolean = false,
    val groupId: String? = null,
    val groupName: String? = null,
    val currentLegIndex: Int = 0,
    val totalLegs: Int = 1,
    val statusSummary: String = "正在连接实时公交数据…",
    val updatedAtMillis: Long = defaultNowMillis(),
    /** 整次追踪开始时间；用于限制网络异常或停运时的最长追踪时长。 */
    val startedAtMillis: Long = updatedAtMillis,
    /** 定时提醒设定的自动结束时刻（墙钟毫秒，issue #82）；仅在未上车等车阶段生效，null = 不设 */
    val autoStopAtMillis: Long? = null,
    // 分组换乘两阶段追踪字段
    val legPhase: LegPhase = LegPhase.SINGLE,
    /** 上车站站序（WAITING_BOARD 阶段目标；ON_BOARD 阶段锁定车辆的 fromStopOrder） */
    val boardStopOrder: Int = 0,
    /** 上车站名称 */
    val boardStopName: String = "",
    /** 已上车后锁定的车辆 busId */
    val lockedBusId: String? = null,
    /** 锁定车辆当前是否信号丢失（从实时数据中消失） */
    val isSignalLost: Boolean = false,
    /** 单线路模式：正在追踪的车辆连续从数据里消失的轮询次数（短暂消失时保持原车） */
    val missingBusPolls: Int = 0,
    // 定位上车检测（路线、一起等始终使用；单线路只在开着「上车后自动结束追踪」时使用）
    /** 待确认的车：WAITING_BOARD 里车已到上车站，或 SINGLE 里车已停到候车站；null 表示没有待确认的车 */
    val boardingCandidateBusId: String? = null,
    /** 进入待确认的时刻（墙钟毫秒），用于超时兜底 */
    val boardingCandidateSinceMillis: Long = 0L,
    /** 连续满足“已上车”条件的轮询次数 */
    val boardingConfirmStreak: Int = 0,
    /** 连续满足“没赶上”条件的轮询次数 */
    val boardingMissStreak: Int = 0,
    /** 最近一次用于判上车的定位单调时钟时间；同一定位只计一次 */
    val boardingLastFixElapsedMillis: Long = -1L,
    /**
     * 判上车：第一次「看着像上了车」的那个定位的单调时刻（和 [boardingLastFixElapsedMillis] 同一时基）；-1 = 还没有。
     * 要隔一段时间之后的另一个定位也这么说、且人确实往前移动了，才算真上了车
     */
    val boardingPositiveFixElapsedMillis: Long = -1L,
    /** 第一次「看着像上了车」的定位坐标（WGS-84），用来核对两次定位之间人真的在跟着走、不是原地不动 */
    val boardingPositiveLat: Double = 0.0,
    val boardingPositiveLng: Double = 0.0,
    /** 手动确认上车后尚未锁到车的补查次数 */
    val boardingLockAttempts: Int = 0,
    /** ON_BOARD：疑似锁错车时，离用户更近的那辆车 */
    val relockCandidateBusId: String? = null,
    /** 连续满足“应改锁 [relockCandidateBusId]”条件的轮询次数 */
    val relockStreak: Int = 0,
    /** 单线路：刚从候车站开走但当轮尚无可用定位的车辆 busId，供定位随后到达时追回 */
    val recentDepartedBusId: String? = null,
    /** 记录 [recentDepartedBusId] 的墙钟毫秒 */
    val recentDepartedAtMillis: Long = 0L,
    /**
     * 单线路判上车：最近一次定位落在候车站附近的墙钟毫秒（站旁记忆，issue #49）。
     * 车到站 / 过站那一轮恰好没定位时，凭它照样开始确认；0 = 没在站旁出现过
     */
    val nearWaitStopAtMillis: Long = 0L,
    /**
     * 单线路判上车：开始「补判」的墙钟毫秒（issue #49）。人在站旁时有车到站 / 过站就记下，之后一段时间里
     * 待确认放掉了也照样看定位，一旦人沿线过了站就判上车；0 = 没在补判
     */
    val boardWatchSinceMillis: Long = 0L,
    /** 单线路：候车站坐标（WGS-84，线路详情给的），0 = 还不知道；用来区分同名的对向站 */
    val targetStopLat: Double = 0.0,
    val targetStopLng: Double = 0.0,
    /** 单线路「追这辆车」（issue #52）：只追这一辆，不换车；null = 不指定 */
    val pinnedBusId: String? = null,
    /** [pinnedBusId] 的车牌 */
    val pinnedPlate: String = ""
) {
    /** 单线路只追指定的一辆车（issue #52） */
    val isPinnedBus: Boolean
        get() = legPhase == LegPhase.SINGLE && pinnedBusId != null

    /** 车已到上车站，正在用定位确认用户是否上车 */
    val isAwaitingBoardingConfirmation: Boolean
        get() = (legPhase == LegPhase.WAITING_BOARD || legPhase == LegPhase.SINGLE) && boardingCandidateBusId != null
}
