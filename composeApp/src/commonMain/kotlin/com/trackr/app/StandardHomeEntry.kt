package com.trackr.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.trackr.core.navigation.ScreenKey
import com.trackr.core.navigation.TrackrNavigator
import com.trackr.core.navigation.TrackrTransitions
import com.trackr.feature.bus.home.BusHomeRoute
import com.trackr.feature.bus.home.BusHomeViewModel
import com.trackr.feature.bus.home.HomeInlineSearch
import com.trackr.feature.search.InlineSearchResults
import com.trackr.ui.navigation.LocalAppViewModelStoreOwner
import com.trackr.ui.screens.search.SearchViewModel
import org.koin.compose.viewmodel.koinViewModel

/**
 * 标准版首页导航入口（位于 `:composeApp`，同时衔接 `:feature:bus` 与 `:feature:search`）：
 * 取消独立搜索页，改用 COUI-Kit 大标题折叠 + 顶栏常驻悬浮搜索条在首页原地展开搜索。
 * - 展开搜索时暂停首页轮询，收起搜索后恢复；
 * - 搜索关键词存放在 Home entry 级的 [SearchViewModel]（带 `SavedStateHandle`），进程重建可恢复查询；
 * - 退出搜索（点「取消」/ 按返回 / 切页签 / 收到 DeepLink）时自动清空查询词。
 */
internal fun EntryProviderScope<NavKey>.standardBusHomeEntry(
    navigator: TrackrNavigator,
    isSearching: () -> Boolean,
    onSearchingChange: (Boolean) -> Unit,
) {
    entry<ScreenKey.Home>(metadata = TrackrTransitions.tabMetadata) {
        val homeViewModel: BusHomeViewModel = koinViewModel(viewModelStoreOwner = LocalAppViewModelStoreOwner.current)
        val searchViewModel: SearchViewModel = koinViewModel()
        val searching = isSearching()

        // 进程重建后若 SavedStateHandle 恢复了非空搜索词，自动展开顶栏搜索态
        LaunchedEffect(searchViewModel) {
            if (searchViewModel.queryText.isNotEmpty() && !isSearching()) {
                onSearchingChange(true)
            }
        }
        // 外部（切页签 / DeepLink）关闭搜索态时，同步清空输入词，下次进入搜索为空
        LaunchedEffect(searching) {
            if (!searching && searchViewModel.queryText.isNotEmpty()) {
                searchViewModel.updateSearchQuery("")
            }
        }

        val inlineSearch = remember(searching, searchViewModel.queryText, searchViewModel, navigator) {
            HomeInlineSearch(
                expanded = searching,
                query = searchViewModel.queryText,
                onExpandedChange = { target ->
                    onSearchingChange(target)
                    if (!target) {
                        searchViewModel.updateSearchQuery("")
                    }
                },
                onQueryChange = { q -> searchViewModel.updateSearchQuery(q) },
                onSearch = {
                    val q = searchViewModel.queryText.trim()
                    if (q.isNotEmpty()) searchViewModel.addSearchHistory(q)
                },
                content = { padding ->
                    InlineSearchResults(
                        viewModel = searchViewModel,
                        navigator = navigator,
                        innerPadding = padding,
                    )
                },
            )
        }

        BusHomeRoute(
            viewModel = homeViewModel,
            navigator = navigator,
            inlineSearch = inlineSearch,
            pollingEnabled = !searching,
        )
    }
}
