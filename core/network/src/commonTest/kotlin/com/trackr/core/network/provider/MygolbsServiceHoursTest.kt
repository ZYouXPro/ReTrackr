package com.trackr.core.network.provider

import com.trackr.core.model.BusCrowdLevel
import com.trackr.core.model.LineOperatingState
import com.trackr.core.model.SegmentTrafficLevel
import com.trackr.core.network.remote.mygolbs.MygolbsApiClient
import com.trackr.core.network.testing.mockHttpClient
import com.trackr.core.network.testing.mockResponse
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * 掌上公交的运营时段文案：末班之后不再跟着上游说「等待发车」。
 */
class MygolbsServiceHoursTest {

    /** 北京时间 2026-11-03 23:50 */
    private val afterLastClock = object : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(1_793_721_000_000L)
    }

    /** 北京时间 2026-11-03 05:00 */
    private val beforeFirstClock = object : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(1_793_653_200_000L)
    }

    private val stopLinesJson = """
    {
      "status": 1,
      "data": [
        {
          "lineName": "414路",
          "upperOrDown": "1",
          "from": "A",
          "to": "B",
          "neartext": "等待发车",
          "routeBean": {
            "hasReal": 1,
            "suTime": "06:30",
            "euTime": "22:00",
            "seutimes": [{"first": "06:30", "last": "22:00"}],
            "sedtimes": [{"first": "07:00", "last": "22:00"}]
          }
        },
        {
          "lineName": "夜1",
          "upperOrDown": "2",
          "from": "C",
          "to": "D",
          "neartext": "等待发车",
          "routeBean": {
            "hasReal": 1,
            "seutimes": [{"first": "04:30", "last": "05:40"}, {"first": "22:40", "last": "01:30"}],
            "sedtimes": [{"first": "04:30", "last": "05:40"}, {"first": "22:40", "last": "01:30"}]
          }
        }
      ]
    }
    """.trimIndent()

    private val lineStaticJson = """
    {
      "status": 1,
      "routeId": 17,
      "firstLast": [{"first": "06:45", "last": "21:35"}],
      "commonts": "票价2元",
      "data": [
        {"stationName": "A站", "stationOrder": 1, "station_lat": 22.0, "station_lng": 110.0, "stationsStatus": 1},
        {"stationName": "B站", "stationOrder": 2, "station_lat": 22.001, "station_lng": 110.001, "stationsStatus": 1}
      ]
    }
    """.trimIndent()

    private val lineRealtimeJson = """
    {"status": 1, "runState": 0, "hasReal": 1, "list": [], "routeOnStationRTimeInfoList": []}
    """.trimIndent()

    private fun client(clock: Clock, stopJson: String = stopLinesJson) = MygolbsApiClient(
        mockHttpClient { request ->
            if (request.body.contains("CMD=105")) {
                mockResponse(request, stopJson)
            } else {
                mockResponse(request, """{"status":1,"data":[]}""")
            }
        },
        wallClock = clock
    )

    @Test
    fun afterLastBus_waitingBecomesEnded() = runBlocking {
        val stop = client(afterLastClock).getStopLines("玉林市", "市政广场")
        val normal = stop.lines.first { it.line.name == "414路" }
        assertEquals("末班已过", normal.statusText)
        assertEquals("06:30", normal.line.firstTime)
        assertEquals("22:00", normal.line.lastTime)

        // 夜班跨零点，23:50 还在运营，保留上游文案
        val night = stop.lines.first { it.line.name == "夜1" }
        assertEquals("等待发车", night.statusText)
        assertEquals("04:30", night.line.firstTime)
        assertEquals("01:30", night.line.lastTime)
    }

    @Test
    fun beforeFirstBus_keepsWaiting() = runBlocking {
        val stop = client(beforeFirstClock).getStopLines("玉林市", "市政广场")
        val normal = stop.lines.first { it.line.name == "414路" }
        assertEquals("等待发车", normal.statusText)
    }

    @Test
    fun lineDetail_afterLastBus_isEnded() = runBlocking {
        val detail = detailClient(afterLastClock).getLineDetail("mg:450900:玉林市:17路:2", targetOrder = 2)
        assertEquals(LineOperatingState.ENDED, detail.operatingState)
        assertEquals("末班已过", detail.statusDescription)
    }

    @Test
    fun lineDetail_beforeFirstBus_isWaiting() = runBlocking {
        val detail = detailClient(beforeFirstClock).getLineDetail("mg:450900:玉林市:17路:2", targetOrder = 2)
        assertEquals(LineOperatingState.WAITING, detail.operatingState)
        assertEquals("等待发车", detail.statusDescription)
    }

    private fun detailClient(clock: Clock) = MygolbsApiClient(
        mockHttpClient { request ->
            val body = request.body
            when {
                body.contains("CMD=103") -> mockResponse(request, lineStaticJson)
                body.contains("CMD=104") -> mockResponse(request, lineRealtimeJson)
                else -> mockResponse(request, """{"status":1,"data":[]}""")
            }
        },
        wallClock = clock
    )

    @Test
    fun searchLines_keepsMetroFeederBusLines() = runBlocking {
        val json = """
        {
          "status": 1,
          "buslines": [
            {
              "lineName": "地铁接驳3号专线",
              "upperOrDown": "1",
              "from": "金山金桔站",
              "to": "洪塘公交总站",
              "routeBean": { "routeType": "1", "suTime": "06:30", "euTime": "22:00" }
            },
            {
              "lineName": "长乐地铁接驳1号线",
              "upperOrDown": "1",
              "from": "A",
              "to": "B",
              "routeBean": { "routeType": "1" }
            },
            {
              "lineName": "地铁1号线",
              "upperOrDown": "1",
              "from": "象峰",
              "to": "三江口",
              "routeBean": { "routeType": "3" }
            }
          ]
        }
        """.trimIndent()
        val client = MygolbsApiClient(mockHttpClient { request -> mockResponse(request, json) })

        val names = client.searchLines(cityCode = "350100", cityName = "福州市", keyword = "地铁接驳").map { it.name }

        assertEquals(listOf("地铁接驳3号专线", "长乐地铁接驳1号线"), names)
    }

    @Test
    fun stopLines_keepsMetroFeederBusLines() = runBlocking {
        val json = """
        {
          "status": 1,
          "data": [
            {
              "lineName": "地铁接驳3号专线",
              "upperOrDown": "1",
              "from": "金山金桔站",
              "to": "洪塘公交总站",
              "stationID": "4",
              "neartext": "2站",
              "routeBean": { "routeType": "1", "hasReal": 1, "seutimes": [{"first": "06:30", "last": "22:00"}] }
            },
            {
              "lineName": "地铁1号线",
              "upperOrDown": "1",
              "from": "象峰",
              "to": "三江口",
              "stationID": "2",
              "routeBean": { "routeType": "3", "hasReal": 1 }
            }
          ]
        }
        """.trimIndent()
        val client = MygolbsApiClient(
            mockHttpClient { request ->
                when {
                    request.body.contains("CMD=105") -> mockResponse(request, json)
                    else -> mockResponse(request, """{"status":1,"data":[]}""")
                }
            }
        )

        val names = client.getStopLines("福州市", "梅花楼路南站").lines.map { it.line.name }

        assertEquals(listOf("地铁接驳3号专线"), names)
    }

    @Test
    fun searchLines_takesFirstLastByDirection() = runBlocking {
        val json = """
        {
          "status": 1,
          "buslines": [
            {
              "lineName": "17路",
              "upperOrDown": "2",
              "from": "A",
              "to": "B",
              "comments": "2元",
              "routeBean": {
                "routeType": "1",
                "suTime": "06:30",
                "euTime": "18:00",
                "sdTime": "06:35",
                "edTime": "19:05",
                "seutimes": [{"first": "06:30", "last": "18:00"}],
                "sedtimes": [{"first": "07:00", "last": "19:00"}]
              }
            }
          ]
        }
        """.trimIndent()
        val client = MygolbsApiClient(mockHttpClient { request -> mockResponse(request, json) })

        val dirs = client.searchLines(cityCode = "450900", cityName = "玉林市", keyword = "17").single().directions

        val up = dirs.first { it.direction == 0 }
        assertEquals("06:30", up.firstTime)
        assertEquals("18:00", up.lastTime)
        val down = dirs.first { it.direction == 1 }
        assertEquals("07:00", down.firstTime)
        assertEquals("19:00", down.lastTime)
    }

    @Test
    fun lineDetail_parsesCrowdStatusBusTypeAndSegmentTraffic() = runBlocking {
        val staticJson = """
        {
          "status": 1,
          "routeName": "快2路",
          "routeId": 324,
          "firstLast": [{"first": "06:10", "last": "21:15"}],
          "data": [
            {"stationId": 0, "stationName": "A站", "stationOrder": 1, "station_lat": 24.70, "station_lon": 118.14, "stationsStatus": 1},
            {"stationId": 1, "stationName": "B站", "stationOrder": 2, "station_lat": 24.69, "station_lon": 118.14, "stationsStatus": 1},
            {"stationId": 2, "stationName": "C站", "stationOrder": 3, "station_lat": 24.68, "station_lon": 118.14, "stationsStatus": 1}
          ]
        }
        """.trimIndent()
        val realtimeJson = """
        {
          "status": 1,
          "hasReal": 1,
          "runState": 0,
          "planTime": "06:10",
          "list": [
            {"busNumber": "闽D00001", "index": 1, "statusType": "2", "bus_lat": 24.695, "bus_lng": 118.14, "stationName": "B站", "crowdStatus": "2", "busType": "无障碍"},
            {"busNumber": "闽D00002", "index": 0, "statusType": "0", "bus_lat": 24.70, "bus_lng": 118.14, "stationName": "A站", "crowdStatus": "0", "busType": ""},
            {"busNumber": "闽D00003", "index": 2, "statusType": "2", "bus_lat": 24.68, "bus_lng": 118.14, "stationName": "C站", "crowdStatus": "1", "busType": "铛铛车"}
          ],
          "speedlist": [
            {"co": "red", "speed": 300.0},
            {"co": "green", "speed": 900.0}
          ],
          "dislist": [
            {"d": 600.0},
            {"d": 500.0},
            {"d": 0.0}
          ],
          "routeOnStationRTimeInfoList": []
        }
        """.trimIndent()
        val client = MygolbsApiClient(mockHttpClient { request ->
            if (request.body.contains("CMD=103")) mockResponse(request, staticJson)
            else mockResponse(request, realtimeJson)
        })

        val detail = client.getLineDetail("mg:350200:厦门市:快2路:1")

        val crowded = detail.buses.first { it.busId == "闽D00001" }
        assertEquals(BusCrowdLevel.CROWDED, crowded.crowdLevel)
        assertEquals(listOf("无障碍"), crowded.vehicleTags)
        val comfortable = detail.buses.first { it.busId == "闽D00002" }
        assertEquals(BusCrowdLevel.COMFORTABLE, comfortable.crowdLevel)
        val moderate = detail.buses.first { it.busId == "闽D00003" }
        assertEquals(BusCrowdLevel.MODERATE, moderate.crowdLevel)
        assertEquals(listOf("铛铛车"), moderate.vehicleTags)

        assertEquals(2, detail.segmentTraffic.size)
        assertEquals(1, detail.segmentTraffic[0].fromOrder)
        assertEquals(2, detail.segmentTraffic[0].toOrder)
        assertEquals(SegmentTrafficLevel.CONGESTED, detail.segmentTraffic[0].level)
        assertEquals(600, detail.segmentTraffic[0].distanceMeters)
        assertEquals(SegmentTrafficLevel.SMOOTH, detail.segmentTraffic[1].level)
        assertEquals(54.0, detail.segmentTraffic[1].speedKmh!!, 0.01)
    }
}
