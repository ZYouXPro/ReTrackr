package com.trackr.feature.bus.citypicker

import androidx.compose.runtime.Immutable
import com.trackr.core.model.ProvinceCityCatalog
import com.trackr.core.model.TransitCity
import kotlin.concurrent.Volatile

/**
 * 城市选择器右侧列表的一行：省 → 地级市 → 县级市/县 三级。
 *
 * 三个数据源均包含县级城市（掌上公交带 6 位国标区划码、朗斯自带上级地级市）。
 * 这里把所有县级条目统一挂到所属地级市下面，地级市本身不在列表里时补一个不可点的分组标题，保证层级不乱。
 */
sealed interface CityPickerRow {
    val key: String

    /** 地级市本级（可选中）；[countyCount] > 0 时下面会跟县级条目 */
    data class City(val city: TransitCity, val countyCount: Int = 0) : CityPickerRow {
        override val key: String get() = "city_${city.uniqueKey}"
    }

    /** 县级城市（可选中，缩进一级显示） */
    data class County(val city: TransitCity) : CityPickerRow {
        override val key: String get() = "county_${city.uniqueKey}"
    }

    /** 上级地级市本身不在城市列表里时的分组标题（不可选，展开县级市用）；[countyCount] 为其下县级市数量 */
    data class PrefectureHeader(val name: String, val province: String, val countyCount: Int = 0) : CityPickerRow {
        override val key: String get() = "header_$name"
    }
}

/** 县级城市：有上级地级市且与自身不同名（覆盖车来了 / 掌上公交 / 朗斯全部数据源） */
fun TransitCity.isCountyLevel(): Boolean = isCountyLevel

/** 展示用的「所属地级市」；地级市本级返回空串 */
fun TransitCity.prefectureTrail(): String = if (isCountyLevel) effectivePrefecture.orEmpty() else ""

/**
 * 把一个省下的城市摊平成带层级的行。
 *
 * 顺序：按传入顺序遍历城市——遇到县先跳过，等父级出现时紧跟其后再补上；
 * 父级不在列表里的县，在末尾按地级市名归组，前面加一个分组标题。
 */
fun buildCityPickerRows(cities: List<TransitCity>): List<CityPickerRow> {
    val countiesByPrefKey = linkedMapOf<String, MutableList<TransitCity>>()
    val prefDisplayNameByKey = HashMap<String, String>()
    val countyKeys = HashSet<String>()

    for (city in cities) {
        if (!city.isCountyLevel) continue
        val prefRaw = city.effectivePrefecture.orEmpty()
        val prefKey = ProvinceCityCatalog.cleanCityName(prefRaw)
        if (prefKey.isBlank()) continue
        countiesByPrefKey.getOrPut(prefKey) { mutableListOf() }.add(city)
        if (prefKey !in prefDisplayNameByKey) prefDisplayNameByKey[prefKey] = prefRaw
        countyKeys.add(city.uniqueKey)
    }

    val rows = ArrayList<CityPickerRow>(cities.size)
    val handledPrefKeys = HashSet<String>()

    for (city in cities) {
        if (city.uniqueKey in countyKeys) continue
        val cityKey = ProvinceCityCatalog.cleanCityName(city.cityName)
        val counties = countiesByPrefKey[cityKey].orEmpty()
        rows.add(CityPickerRow.City(city, counties.size))
        if (counties.isNotEmpty() && handledPrefKeys.add(cityKey)) {
            counties.forEach { rows.add(CityPickerRow.County(it)) }
        }
    }

    for ((prefKey, counties) in countiesByPrefKey) {
        if (prefKey in handledPrefKeys) continue
        val displayPref = prefDisplayNameByKey[prefKey] ?: prefKey
        val province = counties.firstOrNull()?.province.orEmpty()
        rows.add(CityPickerRow.PrefectureHeader(displayPref, province, counties.size))
        counties.forEach { rows.add(CityPickerRow.County(it)) }
    }

    return rows
}

/**
 * 快捷选城（城市选择器顶部的热门城市 Chip 行）的最终顺序。
 *
 * 在热门城市的基础上固定把「厦门」放在「深圳」后面一位（用户常驻厦门，方便一键切城）；
 * 按 uniqueKey 去重，避免同一个城市出现两个 Chip 导致 LazyRow key 冲突。
 */
fun buildQuickCities(cities: List<TransitCity>, hotCities: List<TransitCity>? = null): List<TransitCity> {
    val base = if (hotCities != null) {
        hotCities
    } else {
        val hot = cities.filter { it.isHot }
        if (hot.isNotEmpty()) hot.take(8) else cities.take(8)
    }
    val distinct = base.distinctBy { it.uniqueKey }
    val xiamen = cities.firstOrNull { ProvinceCityCatalog.cleanCityName(it.cityName) == "厦门" }
        ?: return distinct
    val rest = distinct.filterNot { it.uniqueKey == xiamen.uniqueKey }
    val shenzhenIndex = rest.indexOfFirst { ProvinceCityCatalog.cleanCityName(it.cityName) == "深圳" }
    val insertAt = if (shenzhenIndex >= 0) shenzhenIndex + 1 else rest.size
    return rest.toMutableList().apply { add(insertAt, xiamen) }
}

/** 省列表里的一张卡片：地级市（或其缺失时的地级市标题）与其下县级市合并成一张卡，中间用分割线隔开 */
@Immutable
internal data class ProvinceCitySection(
    val key: String,
    val city: TransitCity? = null,
    val headerName: String? = null,
    val headerProvince: String = "",
    val counties: List<TransitCity> = emptyList(),
)

/** 把摊平的 City / County 行收敛成「一张卡 = 地级市 + 其下县级市」的分组 */
internal fun buildProvinceSections(rows: List<CityPickerRow>): List<ProvinceCitySection> {
    val sections = ArrayList<ProvinceCitySection>(rows.size)
    var i = 0
    while (i < rows.size) {
        when (val row = rows[i]) {
            is CityPickerRow.City -> {
                val counties = ArrayList<TransitCity>()
                if (row.countyCount > 0) {
                    var j = i + 1
                    while (j < rows.size && rows[j] is CityPickerRow.County && counties.size < row.countyCount) {
                        counties.add((rows[j] as CityPickerRow.County).city)
                        j++
                    }
                }
                sections.add(
                    ProvinceCitySection(
                        key = "section_${row.key}",
                        city = row.city,
                        counties = counties,
                    )
                )
                i += 1 + counties.size
            }

            is CityPickerRow.PrefectureHeader -> {
                val counties = ArrayList<TransitCity>()
                var j = i + 1
                while (j < rows.size && rows[j] is CityPickerRow.County) {
                    counties.add((rows[j] as CityPickerRow.County).city)
                    j++
                }
                sections.add(
                    ProvinceCitySection(
                        key = "section_${row.key}",
                        headerName = row.name,
                        headerProvince = row.province,
                        counties = counties,
                    )
                )
                i += 1 + counties.size
            }

            is CityPickerRow.County -> {
                // 兜底：孤立的县级市也渲染成卡片，不丢条目
                sections.add(
                    ProvinceCitySection(
                        key = "section_${row.key}",
                        counties = listOf(row.city),
                    )
                )
                i++
            }
        }
    }
    return sections
}

@Immutable
internal data class IndexedCity(
    val city: TransitCity,
    val nameLower: String,
    val pinyinLower: String,
    val prefectureLower: String,
    val province: String,
    val provinceLower: String,
)

/**
 * 城市选择器完整不可变索引：一次性在后台线程预构建去重表、搜索小写索引、按省分组、各省卡片分组与默认热城列表，
 * 打开城市选择器首帧直接 O(1) 命中，主线程零遍历、零分组计算。
 */
@Immutable
internal class CityPickerIndex(
    val effectiveCities: List<TransitCity>,
    val searchEntries: List<IndexedCity>,
    val provinceMap: Map<String, List<TransitCity>>,
    val availableProvinces: List<String>,
    val sectionsByProvince: Map<String, List<ProvinceCitySection>>,
    val defaultQuickCities: List<TransitCity>,
) {
    fun sectionsFor(province: String): List<ProvinceCitySection> = sectionsByProvince[province].orEmpty()
}

internal fun buildCityPickerIndex(cities: List<TransitCity>): CityPickerIndex {
    val effectiveCities = cities.distinctBy { it.uniqueKey }
    val searchEntries = ArrayList<IndexedCity>(effectiveCities.size)
    val map = linkedMapOf<String, MutableList<TransitCity>>()
    for (p in ProvinceCityCatalog.PROVINCE_ORDER) {
        map[p] = mutableListOf()
    }
    for (city in effectiveCities) {
        val prov = city.province.ifBlank {
            ProvinceCityCatalog.inferProvince(city.cityName, city.mygolbsCityCode ?: city.lenzAreaCode)
        }
        map.getOrPut(prov) { mutableListOf() }.add(city)
        searchEntries.add(
            IndexedCity(
                city = city,
                nameLower = city.cityName.lowercase(),
                pinyinLower = city.pinyin.lowercase(),
                prefectureLower = city.effectivePrefecture.orEmpty().lowercase(),
                province = prov,
                provinceLower = prov.lowercase(),
            )
        )
    }
    val nonEmptyMap = map.filterValues { it.isNotEmpty() }
    val sectionsByProvince = HashMap<String, List<ProvinceCitySection>>(nonEmptyMap.size * 2)
    for ((prov, list) in nonEmptyMap) {
        sectionsByProvince[prov] = buildProvinceSections(buildCityPickerRows(list))
    }
    return CityPickerIndex(
        effectiveCities = effectiveCities,
        searchEntries = searchEntries,
        provinceMap = nonEmptyMap,
        availableProvinces = nonEmptyMap.keys.toList(),
        sectionsByProvince = sectionsByProvince,
        defaultQuickCities = buildQuickCities(effectiveCities, null),
    )
}

/** 进程级引用缓存：关窗后不销毁索引，配合 ViewModel 启动后台预热让开窗首帧耗时归零。 */
internal object CityPickerIndexCache {
    @Volatile
    private var cached: Pair<List<TransitCity>, CityPickerIndex>? = null

    fun getOrBuild(cities: List<TransitCity>): CityPickerIndex {
        val hit = cached
        if (hit != null && hit.first === cities) return hit.second
        val built = buildCityPickerIndex(cities)
        cached = cities to built
        return built
    }
}
