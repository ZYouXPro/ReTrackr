package com.trackr.feature.bus.citypicker

import com.trackr.core.model.TransitCity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CityPickerRowsTest {

    private fun chelaile(name: String, province: String) =
        TransitCity(cityId = "id_$name", cityName = name, province = province)

    private fun lenz(name: String, region: String, province: String) = TransitCity(
        cityId = "",
        cityName = name,
        province = province,
        lenzServerIp = "ip_$name",
        lenzServerPort = 8619,
        lenzRegion = region
    )

    @Test
    fun testCountiesNestUnderPrefecture() {
        val rows = buildCityPickerRows(
            listOf(
                chelaile("郑州", "河南"),
                chelaile("濮阳", "河南"),
                lenz("范县", "濮阳", "河南"),
                lenz("清丰", "濮阳", "河南"),
                lenz("台前", "濮阳", "河南")
            )
        )

        // 郑州、濮阳 + 濮阳下面三个县 = 5 行
        assertEquals(5, rows.size)
        val puyang = rows[1] as CityPickerRow.City
        assertEquals("濮阳", puyang.city.cityName)
        assertEquals(3, puyang.countyCount)
        assertEquals(
            listOf("范县", "清丰", "台前"),
            rows.drop(2).filterIsInstance<CityPickerRow.County>().map { it.city.cityName }
        )
    }

    @Test
    fun testCountyWhosePrefectureIsMissingGetsHeader() {
        val rows = buildCityPickerRows(
            listOf(
                chelaile("郑州", "河南"),
                lenz("武夷", "南平", "福建")
            )
        )

        assertEquals(3, rows.size)
        assertTrue(rows[0] is CityPickerRow.City)
        val header = rows[1] as CityPickerRow.PrefectureHeader
        assertEquals("南平", header.name)
        assertEquals("福建", header.province)
        assertEquals("武夷", (rows[2] as CityPickerRow.County).city.cityName)
    }

    @Test
    fun testPrefectureLevelLenzCityStaysAtTopLevel() {
        val rows = buildCityPickerRows(
            listOf(lenz("福州", "福州", "福建"), lenz("武夷", "南平", "福建"))
        )

        val topLevel = rows.filterIsInstance<CityPickerRow.City>().map { it.city.cityName }
        assertEquals(listOf("福州"), topLevel)
        assertEquals("南平", (rows.first { it is CityPickerRow.PrefectureHeader } as CityPickerRow.PrefectureHeader).name)
    }

    @Test
    fun testCitySupportedByTwoSourcesKeepsSingleRow() {
        val merged = TransitCity(
            cityId = "023",
            cityName = "鹤壁",
            province = "河南",
            mygolbsCityCode = "410600"
        )
        val rows = buildCityPickerRows(listOf(merged))
        assertEquals(1, rows.size)
        assertEquals("鹤壁", (rows[0] as CityPickerRow.City).city.cityName)
    }

    @Test
    fun testMygolbsCountiesAlsoNestUnderPrefecture() {
        val yulin = TransitCity(cityId = "440", cityName = "玉林", mygolbsCityCode = "450900", province = "广西")
        val beiliu = TransitCity(cityId = "", cityName = "北流", mygolbsCityCode = "450981", province = "广西", parentCity = "玉林")
        val rongxian = TransitCity(cityId = "", cityName = "容县", mygolbsCityCode = "450921", province = "广西", parentCity = "玉林")

        val rows = buildCityPickerRows(listOf(yulin, beiliu, rongxian))

        assertEquals(3, rows.size)
        val pref = rows[0] as CityPickerRow.City
        assertEquals("玉林", pref.city.cityName)
        assertEquals(2, pref.countyCount)
        assertEquals(
            listOf("北流", "容县"),
            rows.drop(1).filterIsInstance<CityPickerRow.County>().map { it.city.cityName }
        )
    }

    @Test
    fun testQuickCitiesPutXiamenRightAfterShenzhen() {
        val cities = listOf(
            chelaile("北京", "直辖市"),
            chelaile("上海", "直辖市"),
            chelaile("广州", "广东"),
            chelaile("深圳", "广东"),
            chelaile("杭州", "浙江"),
            chelaile("厦门", "福建")
        )
        val quick = buildQuickCities(cities)
        val names = quick.map { it.cityName }
        assertEquals(listOf("北京", "上海", "广州", "深圳", "厦门", "杭州"), names)
    }

    @Test
    fun testQuickCitiesDoNotDuplicateXiamenAlreadyInHotList() {
        val xiamen = chelaile("厦门", "福建")
        val cities = listOf(chelaile("深圳", "广东"), xiamen)
        val hot = listOf(chelaile("深圳", "广东"), chelaile("广州", "广东"), xiamen)
        val quick = buildQuickCities(cities, hot)
        assertEquals(listOf("深圳", "厦门", "广州"), quick.map { it.cityName })
    }

    @Test
    fun testQuickCitiesAppendXiamenWhenShenzhenMissing() {
        val cities = listOf(chelaile("上海", "直辖市"), chelaile("厦门", "福建"))
        val quick = buildQuickCities(listOf(chelaile("上海", "直辖市")), hotCities = listOf(chelaile("上海", "直辖市")))
        assertEquals(listOf("上海"), quick.map { it.cityName })
        val withXiamen = buildQuickCities(cities)
        assertEquals(listOf("上海", "厦门"), withXiamen.map { it.cityName })
    }
}
