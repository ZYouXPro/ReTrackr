package com.trackr.core.navigation

import com.trackr.core.model.DataSourceType
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NavigationKeyTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun testScreenKey_homeSerialization() {
        val key: ScreenKey = ScreenKey.Home
        val serialized = json.encodeToString(key)
        val deserialized = json.decodeFromString<ScreenKey>(serialized)
        assertEquals(ScreenKey.Home, deserialized)
    }

    @Test
    fun testScreenKey_routePlanSerialization() {
        val key: ScreenKey = ScreenKey.RoutePlan
        val serialized = json.encodeToString(key)
        val deserialized = json.decodeFromString<ScreenKey>(serialized)
        assertEquals(ScreenKey.RoutePlan, deserialized)
    }

    @Test
    fun testScreenKey_searchSerialization() {
        val key: ScreenKey = ScreenKey.Search
        val serialized = json.encodeToString(key)
        val deserialized = json.decodeFromString<ScreenKey>(serialized)
        assertEquals(ScreenKey.Search, deserialized)
    }

    @Test
    fun testScreenKey_moreSerialization() {
        val key: ScreenKey = ScreenKey.More
        val serialized = json.encodeToString(key)
        val deserialized = json.decodeFromString<ScreenKey>(serialized)
        assertEquals(ScreenKey.More, deserialized)
    }

    @Test
    fun testScreenKey_aboutSerialization() {
        val key: ScreenKey = ScreenKey.About
        val serialized = json.encodeToString(key)
        val deserialized = json.decodeFromString<ScreenKey>(serialized)
        assertEquals(ScreenKey.About, deserialized)
    }

    @Test
    fun testScreenKey_lineDetailSerialization_preservesFields() {
        val key: ScreenKey = ScreenKey.LineDetail(
            cityId = "021",
            lineId = "line_999",
            targetOrder = 8,
            stopId = "stop_123",
            source = DataSourceType.MYGOLBS,
            lineName = "49路"
        )
        val serialized = json.encodeToString(key)
        val deserialized = json.decodeFromString<ScreenKey>(serialized)
        assertTrue(deserialized is ScreenKey.LineDetail)
        assertEquals("021", deserialized.cityId)
        assertEquals("line_999", deserialized.lineId)
        assertEquals(8, deserialized.targetOrder)
        assertEquals("stop_123", deserialized.stopId)
        assertEquals(DataSourceType.MYGOLBS, deserialized.source)
        assertEquals("49路", deserialized.lineName)
    }

    @Test
    fun testScreenKey_stopDetailSerialization_preservesFields() {
        val key: ScreenKey = ScreenKey.StopDetail(
            cityId = "021",
            stopId = "stop_555",
            stopName = "陕西南路",
            physicalStId = "pst_001",
            namesakeStId = "nst_001",
            lat = 31.22,
            lng = 121.45
        )
        val serialized = json.encodeToString(key)
        val deserialized = json.decodeFromString<ScreenKey>(serialized)
        assertTrue(deserialized is ScreenKey.StopDetail)
        assertEquals("021", deserialized.cityId)
        assertEquals("stop_555", deserialized.stopId)
        assertEquals("陕西南路", deserialized.stopName)
        assertEquals("pst_001", deserialized.physicalStId)
        assertEquals("nst_001", deserialized.namesakeStId)
        assertEquals(31.22, deserialized.lat, 0.0001)
        assertEquals(121.45, deserialized.lng, 0.0001)
    }
}
