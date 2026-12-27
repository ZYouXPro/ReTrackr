package com.trackr.feature.bus.home

import com.trackr.core.model.TransitCity
import com.trackr.core.model.TransitCodeProvider

/** 首页发出的事件。导航类由 [BusHomeRoute] 处理，其余交给 [BusHomeViewModel.onEvent] */
sealed interface BusHomeEvent {

    // ---- 导航（Route 处理）----
    data object OpenSearch : BusHomeEvent
    data class OpenLine(val target: LineTarget) : BusHomeEvent
    data class OpenStop(val target: StopTarget) : BusHomeEvent

    /** 点了收藏的路线（进路线详情） */
    data class OpenRoute(val routeId: String) : BusHomeEvent

    /** 收藏右上角「编辑」 */
    data object EditFavorites : BusHomeEvent

    /** 收藏右上角「新建路线」 */
    data object CreateRoute : BusHomeEvent

    /** 顶栏右上角「设置」（只有长辈版首页有：没有底部页签，从这里进「我的」） */
    data object OpenSettings : BusHomeEvent

    // ---- 交给 ViewModel ----
    data object Refresh : BusHomeEvent
    data object RetryLocation : BusHomeEvent

    /** 「附近」标题旁的排序切换：默认顺序 ↔ 线路名大小顺序（issue #56） */
    data class SetNearbySortByArrival(val enabled: Boolean) : BusHomeEvent

    /** 「收藏」标题旁的按城市筛选：全部城市 ↔ 仅本市（issue #61） */
    data class SetFavoritesCurrentCityOnly(val enabled: Boolean) : BusHomeEvent

    /** 「收藏」标题右侧弹出菜单切换排序：默认排序 ↔ 到达时间先后 */
    data class SetFavoritesSortByArrival(val enabled: Boolean) : BusHomeEvent

    /** 「收藏」标题右侧弹出菜单子菜单选择默认展开条数（1–18，默认 4） */
    data class SetFavoritesExpandLimit(val limit: Int) : BusHomeEvent

    /** 「收藏」列表底部的展开 / 收起（issue #61） */
    data object ToggleFavoritesExpanded : BusHomeEvent

    /** 收藏栏新手提示卡上的「知道了」：这张卡从此不再出现 */
    data object DismissFavoritesHint : BusHomeEvent

    /** 定位提示里的「去开启」：跳系统位置信息页（总开关 / 定位模式在那里） */
    data object OpenLocationSettings : BusHomeEvent

    /** 定位提示里的「去授权」：跳本应用的系统设置页（权限在那里） */
    data object OpenAppSettings : BusHomeEvent

    /**
     * 一张追踪卡上的「结束」：只停这一项。
     * @param watchLineId 一起等里的哪一条线（只去掉这条）；null = 结束整份会话
     */
    data class StopTracking(val sessionId: String, val watchLineId: String? = null) : BusHomeEvent
    data class SelectGroup(val groupId: String?) : BusHomeEvent
    data object TransitCodeClicked : BusHomeEvent
    data class TransitCodeChosen(val provider: TransitCodeProvider, val saveAsDefault: Boolean) : BusHomeEvent
    data object TransitCodeSheetDismissed : BusHomeEvent
    data class SetShowTransitCodeButton(val visible: Boolean) : BusHomeEvent
    data class SetPreferredTransitCodeProvider(val provider: TransitCodeProvider) : BusHomeEvent
    data class MessageShown(val id: Long) : BusHomeEvent

    /** 长辈版卡片上的「读给我听」：[text] 是卡片的朗读整句 */
    data class ReadAloud(val text: String) : BusHomeEvent

    /** 城市选择 */
    data object OpenCityPicker : BusHomeEvent
    data object CloseCityPicker : BusHomeEvent
    data class CitySearchChanged(val query: String) : BusHomeEvent
    data class ProvinceSelected(val province: String) : BusHomeEvent
    data class CitySelected(val city: TransitCity) : BusHomeEvent
    data object RelocateCity : BusHomeEvent

    /**
     * 「附近」上方那张「您似乎在 X，点击此处切换城市」的卡被点了：
     * 把城市切成定位城市（[city] 是当时定位到的那个城市）。
     *
     * 带上城市而不是让 ViewModel 自己再读一遍 `locatedCity`：卡片显示的和点下去切到的必须是同一个，
     * 中间那几秒轮询可能已经把 `locatedCity` 换掉了。
     */
    data class SwitchToLocatedCity(val city: TransitCity) : BusHomeEvent
}
