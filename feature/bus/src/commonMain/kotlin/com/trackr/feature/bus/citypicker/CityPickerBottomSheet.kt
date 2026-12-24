package com.trackr.feature.bus.citypicker

import com.itos.coui.icons.CouiIcons
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import com.trackr.core.designsystem.coui.IconButton
import androidx.compose.material3.MaterialTheme
import com.trackr.core.designsystem.coui.OutlinedTextField
import com.trackr.core.designsystem.coui.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.theme.CouiTheme
import com.trackr.core.designsystem.component.DataSourceBadgeStyle
import com.trackr.core.designsystem.component.TrackrBottomSheet
import com.trackr.core.designsystem.component.couiPressScale
import com.trackr.core.designsystem.component.rememberToggleHaptic
import com.trackr.core.designsystem.coui.HorizontalDivider
import com.trackr.core.designsystem.coui.rememberSheetDismissThen
import com.trackr.core.designsystem.coui.tapThroughWhileScrolling
import com.trackr.core.designsystem.resources.Res
import com.trackr.core.designsystem.resources.action_relocate
import com.trackr.core.designsystem.resources.ic_close
import com.trackr.core.designsystem.resources.ic_my_location
import com.trackr.core.designsystem.resources.ic_search
import com.trackr.core.model.DataSourceType
import com.trackr.core.model.ProvinceCityCatalog
import com.trackr.core.model.TransitCity
import com.trackr.feature.bus.resources.Res as BusRes
import com.trackr.feature.bus.resources.bus_city_clear
import com.trackr.feature.bus.resources.bus_city_collapse_counties
import com.trackr.feature.bus.resources.bus_city_current
import com.trackr.feature.bus.resources.bus_city_expand_counties
import com.trackr.feature.bus.resources.bus_city_located
import com.trackr.feature.bus.resources.bus_city_located_name
import com.trackr.feature.bus.resources.bus_city_match_count
import com.trackr.feature.bus.resources.bus_city_province_count
import com.trackr.feature.bus.resources.bus_city_search
import com.trackr.feature.bus.resources.bus_city_search_hint
import com.trackr.feature.bus.resources.bus_city_selected_name
import com.trackr.feature.bus.resources.bus_city_subtitle
import com.trackr.feature.bus.resources.bus_city_title
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * 列表内全部使用 HWUI 硬件圆角快路径（RoundedCornerShape / CircleShape）并提升为静态常量：
 * 面板外框仍保留 COUI 原厂 G2 连续曲率，内部 70+ 小角标与卡片避开 Outline.Generic(Path) 折线裁剪。
 */
private val CityBadgeShape = RoundedCornerShape(8.dp)
private val CityCardShape = RoundedCornerShape(18.dp)
private val ProvinceCardShape = RoundedCornerShape(20.dp)
private val ProvinceItemShape = RoundedCornerShape(16.dp)
private val CitySearchFieldShape = RoundedCornerShape(24.dp)
private val CityCardContentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
private val CityDataSourceBadgePadding = PaddingValues(horizontal = 4.dp, vertical = 1.dp)
private val CityProvinceBadgePadding = PaddingValues(horizontal = 5.dp, vertical = 1.dp)

/** 扁平化纯文本角标：省去 Surface + Box + CompositionLocalProvider 嵌套，像素表现与原角标完全一致。 */
@Composable
private fun CityBadgeText(
    text: String,
    containerColor: Color,
    contentColor: Color,
    fontSize: TextUnit,
    lineHeight: TextUnit = fontSize * 1.2f,
    fontWeight: FontWeight = FontWeight.Medium,
    contentPadding: PaddingValues = CityDataSourceBadgePadding,
) {
    Text(
        text = text,
        fontSize = fontSize,
        lineHeight = lineHeight,
        fontWeight = fontWeight,
        color = contentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .background(containerColor, CityBadgeShape)
            .padding(contentPadding),
    )
}

/**
 * 城市卡片内容（城市名 + 数据源标签两行）：单独成卡（搜索结果）与合并卡（省列表）共用。
 * 县级市与地级市使用完全相同的起始位置，名字前不再缩进。
 */
@Composable
private fun CityPickerItemContent(
    city: TransitCity,
    isCurrent: Boolean,
    isLocated: Boolean,
    showProvinceBadge: Boolean,
    provinceName: String?,
    isUnreachable: Boolean,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val scheme = CouiTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = city.cityName,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (isCurrent) scheme.accentOnSurface else scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (showProvinceBadge) {
                val prov = provinceName ?: city.province.ifBlank {
                    ProvinceCityCatalog.inferProvince(city.cityName)
                }
                val trail = city.prefectureTrail()
                if (prov.isNotBlank() || trail.isNotBlank()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    val badgeText = if (prov.isNotBlank() && trail.isNotBlank()) {
                        "$prov · $trail"
                    } else {
                        prov.ifBlank { trail }
                    }
                    CityBadgeText(
                        text = badgeText,
                        containerColor = scheme.onSurface.copy(alpha = 0.06f),
                        contentColor = scheme.onSurfaceVariant,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.Normal,
                        contentPadding = CityProvinceBadgePadding,
                    )
                }
            }
            if (trailing != null) {
                Spacer(modifier = Modifier.width(6.dp))
                trailing()
            }
        }

        Spacer(modifier = Modifier.height(5.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isCurrent) {
                CityBadgeText(
                    text = stringResource(BusRes.string.bus_city_current),
                    containerColor = scheme.controlAccent,
                    contentColor = scheme.onAccent,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (isLocated) {
                CityBadgeText(
                    text = stringResource(BusRes.string.bus_city_located),
                    containerColor = scheme.accent.copy(alpha = 0.12f),
                    contentColor = scheme.accentOnSurface,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Normal,
                )
            }
            if (city.cityId.isNotBlank()) {
                CityBadgeText(
                    text = DataSourceType.CHELAILE.displayName,
                    containerColor = DataSourceBadgeStyle.CHELAILE.containerColor,
                    contentColor = DataSourceBadgeStyle.CHELAILE.contentColor,
                    fontSize = 9.sp,
                )
            }
            if (!city.mygolbsCityCode.isNullOrBlank()) {
                CityBadgeText(
                    text = DataSourceType.MYGOLBS.displayName,
                    containerColor = DataSourceBadgeStyle.MYGOLBS.containerColor,
                    contentColor = DataSourceBadgeStyle.MYGOLBS.contentColor,
                    fontSize = 9.sp,
                )
            }
            if (!city.lenzServerIp.isNullOrBlank()) {
                if (isUnreachable) {
                    // 离线：底色变灰，文案写清是哪个数据源离线（掌上出行（离线）），不直接只写「离线」
                    CityBadgeText(
                        text = "${DataSourceType.LENZ.displayName}（离线）",
                        containerColor = scheme.onSurface.copy(alpha = 0.06f),
                        contentColor = scheme.onSurfaceVariant,
                        fontSize = 9.sp,
                    )
                } else {
                    CityBadgeText(
                        text = DataSourceType.LENZ.displayName,
                        containerColor = DataSourceBadgeStyle.LENZ.containerColor,
                        contentColor = DataSourceBadgeStyle.LENZ.contentColor,
                        fontSize = 9.sp,
                    )
                }
            }
        }
    }
}

/**
 * 城市项条目卡片（搜索结果用）
 *
 * 配色对齐 COUI-Kit Demo：面板底色为页面底色 `CouiTheme.colorScheme.background`，条目是 `card` 圆角卡片；
 * 当前城市沿用「选中的弹出式菜单项」样式——`accentOnSurface` 12% 透明度的强调色底 + 强调色文字（无描边）。
 */
@Composable
fun CityPickerItemRow(
    city: TransitCity,
    isCurrent: Boolean,
    isLocated: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showProvinceBadge: Boolean = false,
    provinceName: String? = null,
    /** 该城市的数据源当前连不上（掌上出行服务器离线） */
    isUnreachable: Boolean = false,
    shape: Shape = CityCardShape,
    contentPadding: PaddingValues = CityCardContentPadding
) {
    val scheme = CouiTheme.colorScheme
    val selectedBg = scheme.accentOnSurface.copy(alpha = 0.12f)
    // 所有城市卡片统一占满整行、统一固定高度、统一两行结构（城市名 / 数据源标签），列表看起来整齐不割裂
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(CityCardHeight),
        color = if (isCurrent) selectedBg else scheme.card,
        shape = shape,
    ) {
        CityPickerItemContent(
            city = city,
            isCurrent = isCurrent,
            isLocated = isLocated,
            showProvinceBadge = showProvinceBadge,
            provinceName = provinceName,
            isUnreachable = isUnreachable,
            contentPadding = contentPadding,
        )
    }
}

/** 城市卡片统一高度：列表里每张卡一样长，不会因为标签多少忽高忽低 */
private val CityCardHeight = 62.dp

/**
 * 带县级市的卡片右侧的展开 / 收起按钮（COUI 胶囊样式：强调色 12% 底 + 强调色数字与箭头）。
 * 点它才展开县级市；点城市名本身仍是直接选城。
 */
@Composable
private fun CountyCountToggle(
    countyCount: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = CouiTheme.colorScheme
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) -90f else 90f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "countyArrowRotation",
    )
    val label = stringResource(
        if (expanded) BusRes.string.bus_city_collapse_counties else BusRes.string.bus_city_expand_counties
    )
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(scheme.accent.copy(alpha = 0.12f))
            .clickable(role = Role.Button, onClick = onToggle)
            .tapThroughWhileScrolling(onClick = onToggle)
            .padding(start = 8.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = countyCount.toString(),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = scheme.accentOnSurface,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.width(2.dp))
        Icon(
            imageVector = CouiIcons.Outlined.Next,
            contentDescription = label,
            tint = scheme.accentOnSurface,
            modifier = Modifier
                .size(14.dp)
                .graphicsLayer { rotationZ = arrowRotation },
        )
    }
}

@Composable
private fun CityPickerSectionCard(
    section: ProvinceCitySection,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    currentCity: TransitCity,
    locatedCity: TransitCity?,
    unreachableCityNames: Set<String>,
    onSelectCity: (TransitCity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = CouiTheme.colorScheme
    val selectedBg = scheme.accentOnSurface.copy(alpha = 0.12f)
    val contentPadding = CityCardContentPadding
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(CityCardShape)
            .background(scheme.card)
    ) {
        val city = section.city
        if (city != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CityCardHeight)
                    .background(if (city.matchesCity(currentCity)) selectedBg else Color.Transparent)
                    .clickable(role = Role.Button) { onSelectCity(city) }
                    .tapThroughWhileScrolling { onSelectCity(city) },
                contentAlignment = Alignment.CenterStart,
            ) {
                CityPickerItemContent(
                    city = city,
                    isCurrent = city.matchesCity(currentCity),
                    isLocated = city.matchesCity(locatedCity),
                    showProvinceBadge = false,
                    provinceName = null,
                    isUnreachable = city.cityName in unreachableCityNames,
                    contentPadding = contentPadding,
                    trailing = if (section.counties.isNotEmpty()) {
                        {
                            CountyCountToggle(
                                countyCount = section.counties.size,
                                expanded = expanded,
                                onToggle = onToggleExpand,
                                modifier = Modifier.testTag("btn_city_counties_${city.uniqueKey}"),
                            )
                        }
                    } else {
                        null
                    },
                )
            }
        } else {
            // 上级地级市本身不在城市列表里：只作分组标题，用右侧按钮展开其下县级市
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CityCardHeight)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = section.headerName.orEmpty(),
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (section.headerProvince.isNotBlank()) {
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = section.headerProvince,
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (section.counties.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    CountyCountToggle(
                        countyCount = section.counties.size,
                        expanded = expanded,
                        onToggle = onToggleExpand,
                        modifier = Modifier.testTag("btn_header_counties_${section.headerName}"),
                    )
                }
            }
        }

        // 仅含县级市的卡片才挂载 AnimatedVisibility，避免无县地级市创建冗余过渡状态机
        if (section.counties.isNotEmpty()) {
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    )
                ) + fadeIn(animationSpec = tween(durationMillis = 180)),
                exit = shrinkVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium,
                    )
                ) + fadeOut(animationSpec = tween(durationMillis = 140)),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    section.counties.forEach { county ->
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            color = scheme.outlineVariant,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(CityCardHeight)
                                .background(if (county.matchesCity(currentCity)) selectedBg else Color.Transparent)
                                .clickable(role = Role.Button) { onSelectCity(county) }
                                .tapThroughWhileScrolling { onSelectCity(county) },
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            CityPickerItemContent(
                                city = county,
                                isCurrent = county.matchesCity(currentCity),
                                isLocated = county.matchesCity(locatedCity),
                                showProvinceBadge = false,
                                provinceName = null,
                                isUnreachable = county.cityName in unreachableCityNames,
                                contentPadding = contentPadding,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 轻量级热门城市横向胶囊行：零 AGSL / 零离屏 GraphicsLayer / 零 saveLayer，保持 COUI 胶囊视觉与弹性按压反馈。 */
@Composable
private fun HotCitiesCapsuleRow(
    cities: List<TransitCity>,
    currentCity: TransitCity,
    onSelect: (TransitCity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = CouiTheme.colorScheme
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(
            items = cities,
            key = { it.uniqueKey },
            contentType = { "hot_city_pill" },
        ) { city ->
            val selected = city.matchesCity(currentCity)
            val interactionSource = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .height(32.dp)
                    .couiPressScale(interactionSource, pressedScale = 0.94f)
                    .clip(CircleShape)
                    .background(if (selected) scheme.accent.copy(alpha = 0.14f) else scheme.card)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = { onSelect(city) },
                    )
                    .tapThroughWhileScrolling { onSelect(city) }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = city.cityName,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = if (selected) scheme.accentOnSurface else scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * 全国 480+ 城市三级（省份 → 地级市 → 县级市）选择器 BottomSheet
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CityPickerBottomSheet(
    currentCity: TransitCity,
    locatedCity: TransitCity?,
    selectedProvince: String,
    cities: List<TransitCity>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSelectProvince: (String) -> Unit,
    onSelectCity: (TransitCity) -> Unit,
    onRelocate: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    hotCities: List<TransitCity>? = null,
    allCities: List<TransitCity> = cities,
    /** 当前连不上数据源的城市名（掌上出行服务器离线） */
    unreachableCityNames: Set<String> = emptySet()
) {
    val scheme = CouiTheme.colorScheme
    // 命中进程级预热索引缓存（ViewModel 已在后台线程预构建），开窗首帧 O(1) 返回、零遍历。
    val sourceCities = if (allCities.isNotEmpty()) allCities else cities
    val cityIndex = remember(sourceCities) { CityPickerIndexCache.getOrBuild(sourceCities) }
    val effectiveCities = cityIndex.effectiveCities

    TrackrBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(BusRes.string.bus_city_title),
        modifier = modifier,
        // 与 COUI-Kit Demo 的面板样例一致：面板底为页面底色，白色圆角卡片浮在上面
        containerColor = scheme.background,
    ) {
        // 必须在面板内容里取：LocalSheetDismissAction 由 TrackrBottomSheet 在内容外层提供，
        // 写在 TrackrBottomSheet 之前会拿到 null 回退成直接回调，导致没有面板退场动画。
        val dismissThen = rememberSheetDismissThen()
        val haptic = rememberToggleHaptic()
        val currentOnSelectCity by rememberUpdatedState(onSelectCity)
        // 选了城市：轻触感确认 + 播完面板退场动画，再把选择结果交给宿主触发顶栏城市翻牌
        val pickCity: (TransitCity) -> Unit = remember(dismissThen, haptic) {
            { city ->
                haptic(true)
                dismissThen { currentOnSelectCity(city) }
            }
        }
        // 直接按屏幕高度与 IME / 导航栏 inset 推导列表高度，省去 BoxWithConstraints 首帧二次子组合；
        // 弹出键盘或小屏时照常收缩到 160dp~420dp，不会挤出屏幕。
        val density = LocalDensity.current
        val screenHeight = LocalConfiguration.current.screenHeightDp.dp
        val bottomInsetDp = with(density) {
            WindowInsets.ime.union(WindowInsets.navigationBars).getBottom(density).toDp()
        }
        val listHeight = (screenHeight - bottomInsetDp - 356.dp).coerceIn(160.dp, 420.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = stringResource(BusRes.string.bus_city_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 搜索过滤框
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(BusRes.string.bus_city_search_hint)) },
                singleLine = true,
                shape = CitySearchFieldShape,
                leadingIcon = {
                    Icon(imageVector = vectorResource(Res.drawable.ic_search), contentDescription = stringResource(BusRes.string.bus_city_search))
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(imageVector = vectorResource(Res.drawable.ic_close), contentDescription = stringResource(BusRes.string.bus_city_clear))
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (searchQuery.isNotBlank()) {
                // 搜索结果直接命中预计算的小写索引，避免每次打字重复 inferProvince / lowercase
                val matchingEntries = remember(cityIndex, searchQuery) {
                    val q = searchQuery.trim().lowercase()
                    cityIndex.searchEntries.filter { entry ->
                        entry.nameLower.contains(q) ||
                            entry.pinyinLower.contains(q) ||
                            // 搜地级市也能带出它下辖的县（覆盖掌上公交 / 掌上出行等所有数据源）
                            entry.prefectureLower.contains(q) ||
                            entry.provinceLower.contains(q)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(BusRes.string.bus_city_match_count, matchingEntries.size),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onSurfaceVariant
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(listHeight),
                    contentPadding = PaddingValues(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(
                        items = matchingEntries,
                        key = { index, entry -> "${index}_${entry.city.uniqueKey}" },
                        contentType = { _, _ -> "matching_city" }
                    ) { _, entry ->
                        val city = entry.city
                        CityPickerItemRow(
                            city = city,
                            isCurrent = city.matchesCity(currentCity),
                            isLocated = city.matchesCity(locatedCity),
                            onClick = { pickCity(city) },
                            showProvinceBadge = true,
                            provinceName = entry.province,
                            isUnreachable = city.cityName in unreachableCityNames,
                            contentPadding = CityCardContentPadding
                        )
                    }
                }
            } else {
                // 非搜索状态：顶部定位与热门城市
                // 快捷选城：厦门固定排在深圳后面（按 uniqueKey 去重）；当前城市不在热门里时补到最前面
                val effectiveHotCities = remember(cityIndex, hotCities, currentCity) {
                    val quick = if (hotCities != null) {
                        buildQuickCities(effectiveCities, hotCities)
                    } else {
                        cityIndex.defaultQuickCities
                    }
                    if (quick.any { it.matchesCity(currentCity) }) {
                        quick
                    } else {
                        listOf(currentCity) + quick.filterNot { it.uniqueKey == currentCity.uniqueKey }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(scheme.accent.copy(alpha = 0.12f))
                            .then(
                                if (locatedCity != null) {
                                    Modifier
                                        .clickable { pickCity(locatedCity) }
                                        .tapThroughWhileScrolling { pickCity(locatedCity) }
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.ic_my_location),
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = scheme.accentOnSurface
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        val locatedLabel = locatedCity?.let { loc ->
                            val trail = loc.prefectureTrail()
                            if (trail.isNotBlank()) "${loc.cityName} · $trail" else loc.cityName
                        }
                        Text(
                            text = if (locatedLabel != null) {
                                stringResource(BusRes.string.bus_city_located_name, locatedLabel)
                            } else {
                                stringResource(BusRes.string.bus_city_selected_name, currentCity.cityName)
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = scheme.accentOnSurface
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(scheme.card)
                            .clickable { onRelocate() }
                            .tapThroughWhileScrolling { onRelocate() }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.ic_my_location),
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = scheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(Res.string.action_relocate),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = scheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 热门城市：轻量级 COUI 胶囊行，彻底移除 9 颗重型 AGSL ChipTab 与 200dp saveLayer
                if (effectiveHotCities.isNotEmpty()) {
                    HotCitiesCapsuleRow(
                        cities = effectiveHotCities,
                        currentCity = currentCity,
                        onSelect = pickCity,
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 省份-城市双列联动选择器（直接复用预计算的 provinceMap / availableProvinces）
                val provinceMap = cityIndex.provinceMap
                val availableProvinces = cityIndex.availableProvinces
                val activeProvince = if (selectedProvince in provinceMap.keys) {
                    selectedProvince
                } else {
                    availableProvinces.firstOrNull() ?: "直辖市"
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(listHeight)
                ) {
                    // 左侧省份列表：白色硬件圆角卡片，去掉每行 3 路 animate*AsState 避免首帧一次性创建 36 个动画对象
                    Box(
                        modifier = Modifier
                            .width(100.dp)
                            .fillMaxHeight()
                            .clip(ProvinceCardShape)
                            .background(scheme.card)
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            itemsIndexed(
                                items = availableProvinces,
                                key = { index, prov -> "${index}_$prov" },
                                contentType = { _, _ -> "available_province" }
                            ) { _, prov ->
                                val isSelected = prov == activeProvince
                                val count = provinceMap[prov]?.size ?: 0
                                val bgColor = if (isSelected) scheme.accent.copy(alpha = 0.12f) else Color.Transparent
                                val textColor = if (isSelected) scheme.accentOnSurface else scheme.onSurfaceVariant
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(ProvinceItemShape)
                                        .background(bgColor)
                                        .clickable { onSelectProvince(prov) }
                                        .tapThroughWhileScrolling { onSelectProvince(prov) }
                                        .padding(vertical = 10.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height(18.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .width(4.dp)
                                                    .height(18.dp)
                                                    .background(
                                                        scheme.accentOnSurface,
                                                        CircleShape
                                                    )
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))

                                    Text(
                                        text = prov,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        color = textColor,
                                        modifier = Modifier.weight(1f)
                                    )

                                    Text(
                                        text = "$count",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = textColor.copy(alpha = if (isSelected) 0.7f else 0.6f)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                            }
                        }
                    }

                    // 右侧城市列表：切换省份时按列表上下顺序定向淡入淡出推入，避免内容硬切跳闪
                    AnimatedContent(
                        targetState = activeProvince,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(start = 8.dp),
                        transitionSpec = {
                            val fromIdx = availableProvinces.indexOf(initialState)
                            val toIdx = availableProvinces.indexOf(targetState)
                            val forward = toIdx >= fromIdx
                            val slideSpec = tween<IntOffset>(durationMillis = 200)
                            (slideInVertically(animationSpec = slideSpec) { if (forward) it / 16 else -it / 16 } +
                                fadeIn(animationSpec = tween(durationMillis = 200)))
                                .togetherWith(
                                    slideOutVertically(animationSpec = tween(durationMillis = 150)) {
                                        if (forward) -it / 20 else it / 20
                                    } + fadeOut(animationSpec = tween(durationMillis = 140))
                                )
                        },
                        label = "provinceCitiesContent",
                    ) { targetProvince ->
                        val targetCities = provinceMap[targetProvince].orEmpty()
                        Column(modifier = Modifier.fillMaxSize()) {
                            Text(
                                text = stringResource(BusRes.string.bus_city_province_count, targetProvince, targetCities.size),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp)
                            )

                            val provinceSections = remember(cityIndex, targetProvince) {
                                cityIndex.sectionsFor(targetProvince)
                            }
                            // 默认全部收起，点卡片右侧按钮才展开该地级市下的县级市
                            var expandedKeys by remember(targetProvince) { mutableStateOf(emptySet<String>()) }

                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentPadding = PaddingValues(bottom = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                itemsIndexed(
                                    items = provinceSections,
                                    key = { index, section -> "${index}_${section.key}" },
                                    contentType = { _, section ->
                                        if (section.city != null) "province_city_card" else "prefecture_card"
                                    }
                                ) { _, section ->
                                    CityPickerSectionCard(
                                        section = section,
                                        expanded = section.key in expandedKeys,
                                        onToggleExpand = {
                                            expandedKeys = if (section.key in expandedKeys) {
                                                expandedKeys - section.key
                                            } else {
                                                expandedKeys + section.key
                                            }
                                        },
                                        currentCity = currentCity,
                                        locatedCity = locatedCity,
                                        unreachableCityNames = unreachableCityNames,
                                        onSelectCity = pickCity,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
