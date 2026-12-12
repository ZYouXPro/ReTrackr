package com.trackr.feature.bus.citypicker

import com.trackr.core.model.ProvinceCityCatalog
import com.trackr.core.model.TransitCity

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

    /** 上级地级市本身不在城市列表里时的分组标题（不可点） */
    data class PrefectureHeader(val name: String, val province: String) : CityPickerRow {
        override val key: String get() = "header_$name"
    }
}

/** 县级城市：有上级地级市且与自身不同名（覆盖车来了 / 掌上公交 / 朗斯全部数据源） */
fun TransitCity.isCountyLevel(): Boolean = isCountyLevel

/** 展示用的「所属地级市」；地级市本级返回空串 */
fun TransitCity.prefectureTrail(): String = if (isCountyLevel) effectivePrefecture.orEmpty() else ""

/**
 * 句子里的城市名（「您当前定位在**厦门市**」）。
 *
 * 城市表里存的是「厦门」「上海」这种短名，单独摆在标题或列表里没问题（顶栏就那么大），
 * 但嵌进句子里读着别扭。县 / 区不能补「市」：范县、浦东新区补上就错了。
 */
fun TransitCity.inSentenceCityName(): String {
    val clean = ProvinceCityCatalog.cleanCityName(cityName)
    // 短名已经把后缀剥掉了，用原名判断原本是不是县 / 区 / 盟这类非「市」建制
    val isNonCityDivision = cityName.endsWith("县") || cityName.endsWith("区") ||
        cityName.endsWith("旗") || cityName.endsWith("盟") || cityName.endsWith("州") ||
        isCountyLevel
    return when {
        isNonCityDivision -> cityName
        cityName.endsWith("市") -> cityName
        clean.isBlank() -> cityName
        else -> "${clean}市"
    }
}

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
        rows.add(CityPickerRow.PrefectureHeader(displayPref, province))
        counties.forEach { rows.add(CityPickerRow.County(it)) }
    }

    return rows
}
