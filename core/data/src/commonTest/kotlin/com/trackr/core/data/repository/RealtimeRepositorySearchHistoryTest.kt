package com.trackr.core.data.repository

import com.trackr.core.data.provider.TransitProviderCoordinator
import com.trackr.core.model.BusLineDetail
import com.trackr.core.model.BusLineDirection
import com.trackr.core.model.BusLineSummary
import com.trackr.core.model.DataSourceType
import com.trackr.core.model.LineTimetable
import com.trackr.core.model.NearbyStop
import com.trackr.core.model.TransitCity
import com.trackr.core.model.TransitSearchResult
import com.trackr.core.network.provider.BaseTransitProvider
import com.trackr.core.network.provider.model.LineDetailRequest
import com.trackr.core.network.provider.model.StopDetailRequest
import com.trackr.core.testing.FakeFavoritesRepository
import com.trackr.core.testing.FakeSearchHistoryRepository
import com.trackr.core.testing.FakeSettingsRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 联想搜索不应自动写历史记录：防止打字停顿超过防抖时间时把中间词（如「7」「71」）逐条记入最近搜过。 */
class RealtimeRepositorySearchHistoryTest {

    @Test
    fun search_withResults_doesNotRecordHistoryAutomatically() = runTest {
        val city = TransitCity(cityId = "034", cityName = "上海", province = "直辖市")
        val history = FakeSearchHistoryRepository()
        val provider = object : BaseTransitProvider() {
            override val sourceType: DataSourceType = DataSourceType.CHELAILE
            override fun ownsId(id: String): Boolean = true
            override suspend fun loadSupportedCities(): List<TransitCity> = listOf(city)
            override suspend fun resolveCityByLocation(wgsLat: Double, wgsLng: Double): String? = null
            override suspend fun getNearbyStops(city: TransitCity, wgsLat: Double, wgsLng: Double, limit: Int): List<NearbyStop> = emptyList()
            override suspend fun getStopDetail(city: TransitCity, request: StopDetailRequest): List<NearbyStop> = emptyList()
            override suspend fun search(city: TransitCity, keyword: String, userLat: Double?, userLng: Double?): TransitSearchResult =
                TransitSearchResult(
                    keyword = keyword,
                    lines = listOf(
                        BusLineSummary(
                            name = "71路",
                            lineNo = "71",
                            directions = listOf(BusLineDirection(lineId = "l71", name = "71路", startStop = "A", endStop = "B"))
                        )
                    ),
                    stops = listOf(NearbyStop(stopId = "s1", name = "人民广场", distanceMeters = 120, lines = emptyList()))
                )
            override suspend fun getLineDetail(city: TransitCity, request: LineDetailRequest): BusLineDetail = error("unused")
            override suspend fun getTimetable(city: TransitCity, line: BusLineDirection, atTimeHHMM: String?): LineTimetable = error("unused")
        }
        val repo = DefaultRealtimeRepository(
            coordinator = TransitProviderCoordinator(mapOf(DataSourceType.CHELAILE to provider)),
            settings = FakeSettingsRepository(initialCity = city),
            favoritesRepository = FakeFavoritesRepository(),
            searchHistory = history,
            userLocation = { null }
        )

        val r1 = repo.search(city, "7", null, null).getOrThrow()
        val r2 = repo.search(city, "71", null, null).getOrThrow()
        val r3 = repo.search(city, "71路", null, null).getOrThrow()

        assertEquals(1, r1.lines.size)
        assertEquals(1, r2.lines.size)
        assertEquals(1, r3.lines.size)
        assertTrue(history.searchHistory.value.isEmpty())
    }
}
