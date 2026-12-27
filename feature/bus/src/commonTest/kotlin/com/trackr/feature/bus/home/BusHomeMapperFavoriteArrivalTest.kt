package com.trackr.feature.bus.home

import com.trackr.core.domain.arrival.ArrivalText
import com.trackr.core.model.BusLineDirection
import com.trackr.core.model.DataSourceType
import com.trackr.core.model.FavoriteItem
import com.trackr.core.model.FavoriteStation
import com.trackr.core.model.FavoriteStationLine
import com.trackr.core.model.LiveBus
import com.trackr.core.model.NearbyStop
import com.trackr.core.model.NearbyStopLineStatus
import com.trackr.core.model.TransitGroup
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * 收藏卡的到站时间（issue #33）。
 *
 * 收藏走线路详情接口，`buses` 是按出场顺序给的，第一条可能是刚出场的头班车（还有几十站，
 * 算出来「89 分钟」），而线路页显示的是最近那辆（7 分钟）。收藏卡和线路页必须挑同一辆车。
 */
class BusHomeMapperFavoriteArrivalTest {

    private val fav = FavoriteStationLine(
        id = "034_cl_line_1_10",
        cityId = "034",
        cityName = "上海",
        lineId = "cl_line_1",
        lineName = "71路",
        lineNo = "71",
        startStop = "申昆路枢纽站",
        endStop = "延安东路外滩",
        targetStopId = "stn_10",
        targetStopName = "西藏中路",
        targetOrder = 10,
        source = DataSourceType.CHELAILE
    )

    /** 头班车（刚出场，还有十几站）排在最近那辆前面——线路详情接口就是这么给的 */
    private val headBus = LiveBus(busId = "bus_head", plateOrFleetNo = "沪A·71001", order = 1, etaSeconds = 89 * 60)
    private val nearBus = LiveBus(busId = "bus_near", plateOrFleetNo = "沪A·71002", order = 9, etaSeconds = 7 * 60)

    private fun stateOf(buses: List<LiveBus>) = BusHomeUiState(
        favoriteItems = listOf(FavoriteItem.Stop(fav, groupId = null, sortOrder = 0)),
        favoritesRealtime = mapOf(
            fav.id to NearbyStop(
                stopId = "stn_10",
                name = "西藏中路",
                lines = listOf(
                    NearbyStopLineStatus(
                        line = BusLineDirection(
                            lineId = fav.lineId,
                            name = "71路",
                            lineNo = "71",
                            startStop = fav.startStop,
                            endStop = fav.endStop,
                            source = DataSourceType.CHELAILE
                        ),
                        targetOrder = fav.targetOrder,
                        targetStopId = fav.targetStopId,
                        targetStopName = fav.targetStopName,
                        approachingBuses = buses
                    )
                )
            )
        )
    )

    private fun BusHomeUiState.stopRow(): FavoriteRowUi.Stop =
        BusHomeMapper.favoriteRows(this).filterIsInstance<FavoriteRowUi.Stop>().single()

    @Test
    fun favoriteRow_usesNearestBusNotFirstInList() {
        val row = stateOf(listOf(headBus, nearBus)).stopRow()

        assertEquals("7 分钟", row.arrival.big)
        assertEquals("还有 1 站", row.arrival.small)
    }

    @Test
    fun favoriteRow_sameMinutesAsLinePage() {
        // 线路页（ArrivalText.stateFor）对同一份数据的结论，收藏卡必须一致
        val page = ArrivalText.format(
            ArrivalText.stateFor(targetOrder = fav.targetOrder, buses = listOf(headBus, nearBus))
        )
        val row = stateOf(listOf(headBus, nearBus)).stopRow()

        assertEquals(page.headline, row.arrival.big)
        assertEquals(page.detail, row.arrival.small)
    }

    @Test
    fun favoriteRow_fallsBackToFirstBusWhenTargetOrderUnknown() {
        // 站序拿不到时没法比远近，只能照上游顺序取第一条
        val status = NearbyStopLineStatus(
            line = BusLineDirection(
                lineId = "cl_line_1",
                name = "71路",
                startStop = fav.startStop,
                endStop = fav.endStop,
                source = DataSourceType.CHELAILE
            ),
            targetOrder = 0,
            targetStopId = fav.targetStopId,
            targetStopName = fav.targetStopName,
            approachingBuses = listOf(
                LiveBus(busId = "b1", plateOrFleetNo = "", order = 3, etaSeconds = 5 * 60),
                LiveBus(busId = "b2", plateOrFleetNo = "", order = 5, etaSeconds = 40 * 60)
            )
        )

        val arrival = BusHomeMapper.arrivalFor(status, nextDepartureIsFromStart = false)

        assertEquals("5 分钟", arrival.big)
    }

    @Test
    fun favoriteRows_sortByArrival_ordersSoonestFirstAndKeepsNoBusAfter() {
        val slowStop = fav.copy(id = "stop_slow", lineId = "l_slow", lineName = "10路")
        val fastStop = fav.copy(id = "stop_fast", lineId = "l_fast", lineName = "2路")
        val station = FavoriteStation(
            id = "stn_hub",
            cityId = "034",
            cityName = "上海",
            stopName = "人民广场",
            stopId = "s_hub"
        )
        val route = TransitGroup(id = "route_1", name = "通勤路线")
        val items = listOf(
            FavoriteItem.Route(route, groupId = null, sortOrder = 0),
            FavoriteItem.Stop(slowStop, groupId = null, sortOrder = 1),
            FavoriteItem.Station(station, groupId = null, sortOrder = 2),
            FavoriteItem.Stop(fastStop, groupId = null, sortOrder = 3),
        )
        fun stopRealtime(lineId: String, minutes: Int) = NearbyStop(
            stopId = "stn_10",
            name = "西藏中路",
            lines = listOf(
                NearbyStopLineStatus(
                    line = BusLineDirection(
                        lineId = lineId,
                        name = lineId,
                        startStop = "起点",
                        endStop = "终点",
                        source = DataSourceType.CHELAILE
                    ),
                    targetOrder = 10,
                    targetStopId = "stn_10",
                    targetStopName = "西藏中路",
                    approachingBuses = listOf(
                        LiveBus(busId = "b_$lineId", plateOrFleetNo = "", order = 8, etaSeconds = minutes * 60)
                    )
                )
            )
        )
        val realtime = mapOf(
            slowStop.id to stopRealtime(slowStop.lineId, 12),
            FavoriteItem.stationKey(station.id) to stopRealtime("l_hub", 5),
            fastStop.id to stopRealtime(fastStop.lineId, 2),
        )

        val defaultState = BusHomeUiState(
            favoriteItems = items,
            favoritesRealtime = realtime,
            sortFavoritesByArrival = false
        )
        assertEquals(
            items.map { it.key },
            BusHomeMapper.favoriteRows(defaultState).map { it.key }
        )

        val arrivalState = defaultState.copy(sortFavoritesByArrival = true)
        assertEquals(
            listOf(
                FavoriteItem.stopKey(fastStop.id),
                FavoriteItem.stationKey(station.id),
                FavoriteItem.stopKey(slowStop.id),
                FavoriteItem.routeKey(route.id),
            ),
            BusHomeMapper.favoriteRows(arrivalState).map { it.key }
        )
    }
}
