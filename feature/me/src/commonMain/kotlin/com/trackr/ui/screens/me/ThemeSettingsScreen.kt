package com.trackr.ui.screens.me

import com.trackr.core.designsystem.coui.tapThroughWhileScrolling
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.segmentbutton.SegmentedControl
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.trackr.core.designsystem.component.ColorPickerDialog
import com.trackr.core.designsystem.component.CouiPill
import com.trackr.core.designsystem.component.TrackrBackButton
import com.trackr.core.designsystem.component.CouiSelectPreference
import com.trackr.core.designsystem.component.CouiSwitchPreference
import com.trackr.core.designsystem.component.TopBarIconButton
import com.trackr.core.designsystem.component.parseRgbHex
import com.trackr.core.designsystem.component.rgbHex
import com.trackr.core.designsystem.coui.TopAppBar
import com.trackr.core.designsystem.coui.OutlinedTextField
import com.trackr.core.designsystem.coui.Scaffold
import com.trackr.core.designsystem.coui.Surface
import com.trackr.core.designsystem.coui.TopAppBarDefaults
import com.trackr.core.designsystem.resources.Res as DsRes
import com.trackr.core.designsystem.resources.action_back
import com.trackr.core.designsystem.resources.color_picker_pick_color
import com.trackr.core.designsystem.resources.ic_back
import com.trackr.core.designsystem.resources.ic_check
import com.trackr.core.designsystem.resources.ic_qr_code
import com.trackr.core.designsystem.resources.transit_code
import com.trackr.core.designsystem.theme.*
import com.trackr.core.domain.arrival.ArrivalTone
import com.trackr.core.model.*
import com.trackr.feature.me.resources.*
import com.trackr.ui.components.arrival.ArrivalTrailing
import com.trackr.ui.components.arrival.ArrivalUi
import com.trackr.ui.components.arrival.LineBadge
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * 「主题与颜色」：COUI-Kit Demo 设置页风格——大标题折叠顶栏、COUI `Group` 分组卡片、
 * 单选 / 开关行、组内细分隔线。默认使用 COUI 原生配色；开启「使用 Material 主题配色」后才展开取色界面。
 */
@Composable
fun ThemeSettingsScreen(
    state: ThemeSettingsUiState,
    onEvent: (ThemeSettingsEvent) -> Unit,
    modifier: Modifier = Modifier,
    systemColors: SystemThemeColors? = rememberSystemThemeColors(),
) {
    val colors = state.colors
    val nativeSystem = colors.source == ThemeColorSource.System && colors.followSystem && systemColors != null
    val seed = themeSeedColor(colors, systemColors)
    val enabled = !state.elderMode
    val useMaterial = colors.useMaterialColors
    val styleName = stringResource(styleLabel(colors.style))
    val seedName = if (!useMaterial) {
        stringResource(Res.string.theme_coui_default)
    } else when (colors.source) {
        ThemeColorSource.System -> stringResource(if (nativeSystem) Res.string.theme_follow else systemSeedLabel(colors.systemSeed))
        ThemeColorSource.Preset -> stringResource(seedLabel(colors.preset))
        ThemeColorSource.Custom -> stringResource(Res.string.theme_custom)
    }
    val pageColors = CouiPageDefaults.themeColors()

    // 二级页面：标题固定在返回按钮右侧，不随列表滚动折叠
    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = pageColors.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(Res.string.theme_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    TrackrBackButton(
                        onClick = { onEvent(ThemeSettingsEvent.Back) },
                        contentDescription = stringResource(DsRes.string.action_back),
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = pageColors.background,
                    scrolledContainerColor = pageColors.background,
                    titleContentColor = pageColors.title,
                    navigationIconContentColor = pageColors.title,
                    actionIconContentColor = pageColors.title,
                ),
            )
        },
    ) { padding ->
        // 列表铺满整屏、顶部留白放进 contentPadding：滚动时正文才会从顶栏下面穿过，
        // 顶栏的渐进模糊和其它页面（TrackrPage）一致。
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(padding)
                .testTag("theme_settings"),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + 4.dp,
                bottom = padding.calculateBottomPadding() + 32.dp,
            ),
        ) {
            item("preview") {
                ThemePreview(
                    seedName = seedName,
                    styleName = styleName,
                    nativeSystem = nativeSystem,
                    useMaterial = useMaterial,
                )
            }

            item("group_theme_mode") {
                val modes = ThemeMode.entries
                val labels = modes.map { stringResource(modeLabel(it)) }
                val selectedIndex = modes.indexOf(state.mode).coerceAtLeast(0)
                Group(
                    title = stringResource(Res.string.theme_mode),
                    footer = if (state.elderMode) stringResource(Res.string.theme_elder) else null,
                    headerActions = {
                        if (useMaterial && !nativeSystem) {
                            CouiText(
                                text = rgbHex(seed.toArgb() and 0xFFFFFF),
                                kind = CouiTextKind.ItemValue,
                                color = pageColors.summary,
                            )
                        }
                    },
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        SegmentedControl(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("theme_mode_segmented"),
                            labels = labels,
                            selectedIndex = selectedIndex,
                            onSelected = { index ->
                                modes.getOrNull(index)?.let { onEvent(ThemeSettingsEvent.SetMode(it)) }
                            },
                            dark = CouiTheme.isDark,
                        )
                    }
                    Divider()
                    CouiSwitchPreference(
                        title = stringResource(Res.string.theme_use_material),
                        summary = stringResource(Res.string.theme_use_material_desc),
                        checked = useMaterial,
                        enabled = enabled,
                        onCheckedChange = { onEvent(ThemeSettingsEvent.SetUseMaterialColors(it)) },
                        modifier = Modifier.testTag("theme_use_material"),
                    )
                    if (useMaterial) {
                        Divider()
                        ThemeColorSource.entries.forEachIndexed { index, source ->
                            CouiSelectPreference(
                                title = stringResource(sourceLabel(source)),
                                selected = colors.source == source,
                                enabled = enabled,
                                onSelect = { onEvent(ThemeSettingsEvent.SetSource(source)) },
                                modifier = Modifier.testTag("theme_source_${source.name}"),
                            )
                            if (index != ThemeColorSource.entries.lastIndex) Divider()
                        }
                        Divider()
                        when (colors.source) {
                            ThemeColorSource.Preset -> SeedChoices(
                                choices = ThemeSeed.entries.toList(),
                                color = { Color(0xFF000000L or it.rgb.toLong()) },
                                label = { stringResource(seedLabel(it)) },
                                isSelected = { it == colors.preset },
                                enabled = enabled,
                                onSelect = { onEvent(ThemeSettingsEvent.SetPreset(it)) },
                            )

                            ThemeColorSource.System -> if (systemColors == null) {
                                CouiText(
                                    text = stringResource(Res.string.theme_system_unavailable),
                                    kind = CouiTextKind.ItemSummary,
                                    color = pageColors.summary,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    textAlign = TextAlign.Start,
                                )
                            } else {
                                // 整行可点（CouiSwitchPreference 自带 302 触感）；开、关都按新值回报，
                                // 之前事件固定写 followSystem = true，打开后就关不掉了
                                CouiSwitchPreference(
                                    title = stringResource(Res.string.theme_follow),
                                    summary = stringResource(Res.string.theme_follow_desc),
                                    checked = colors.followSystem,
                                    enabled = enabled,
                                    onCheckedChange = { next ->
                                        if (enabled) onEvent(ThemeSettingsEvent.SetFollowSystem(next))
                                    },
                                    modifier = Modifier.testTag("theme_follow_system"),
                                )
                                Divider()
                                Column {
                                    CouiText(
                                        text = stringResource(Res.string.theme_system_pick),
                                        kind = CouiTextKind.GroupTitle,
                                        color = pageColors.summary,
                                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp),
                                        textAlign = TextAlign.Start,
                                    )
                                    SeedChoices(
                                        choices = SystemThemeSeed.entries.toList(),
                                        color = systemColors::seed,
                                        label = { stringResource(systemSeedLabel(it)) },
                                        isSelected = { !colors.followSystem && it == colors.systemSeed },
                                        enabled = enabled,
                                        onSelect = { onEvent(ThemeSettingsEvent.SetSystemSeed(it)) },
                                    )
                                }
                            }

                            ThemeColorSource.Custom -> CustomColorField(colors.customRgb, enabled) {
                                onEvent(ThemeSettingsEvent.SetCustomColor(it))
                            }
                        }
                    }
                }
            }

            if (!useMaterial) {
                // 使用 COUI 默认配色时，Material 取色与风格界面全部隐藏
            } else if (nativeSystem) item("system_style") {
                // 跟随系统时风格由系统决定：给一张说明卡，而不是一组点了没用的选项
                Group(modifier = Modifier.testTag("theme_system_managed")) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CouiText(
                            text = stringResource(Res.string.theme_style_managed),
                            kind = CouiTextKind.ItemTitle,
                            color = pageColors.title,
                            textAlign = TextAlign.Start,
                        )
                        CouiText(
                            text = stringResource(Res.string.theme_style_managed_desc),
                            kind = CouiTextKind.ItemSummary,
                            color = pageColors.summary,
                            textAlign = TextAlign.Start,
                        )
                    }
                }
            } else item("group_style") {
                Group(
                    title = stringResource(Res.string.theme_style),
                    headerActions = {
                        CouiText(
                            text = styleName,
                            kind = CouiTextKind.ItemValue,
                            color = pageColors.summary,
                        )
                    },
                ) {
                    StyleChoices(
                        seed = seed,
                        selected = colors.style,
                        enabled = enabled,
                        compact = state.elderMode,
                        onSelect = { onEvent(ThemeSettingsEvent.SetStyle(it)) },
                    )
                    Divider()
                    CouiText(
                        text = stringResource(styleDescription(colors.style)),
                        kind = CouiTextKind.ItemSummary,
                        color = pageColors.summary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        textAlign = TextAlign.Start,
                    )
                }
            }
        }
    }
}

private val ThemeCellShape = RoundedCornerShape(16.dp)
private val ThemeStyleCardShape = RoundedCornerShape(18.dp)
private val ThemeMiniSurfaceShape = RoundedCornerShape(12.dp)
private val ThemeMiniContainerShape = RoundedCornerShape(10.dp)
private val ThemeMiniDotShape = RoundedCornerShape(7.dp)

/** 色板：色块 + 名称，选中的那格套一圈 COUI 强调色圆环 */
@Composable
private fun <T> SeedChoices(
    choices: List<T>,
    color: (T) -> Color,
    label: @Composable (T) -> String,
    isSelected: (T) -> Boolean,
    enabled: Boolean,
    onSelect: (T) -> Unit,
) {
    val dimens = TrackrTheme.dimens
    val availableWidth = (LocalConfiguration.current.screenWidthDp.dp - CouiPageDefaults.horizontalMargin * 2)
        .coerceAtLeast(200.dp)
    val columns = (availableWidth / dimens.minTouchTarget).toInt().coerceIn(1, choices.size)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(dimens.spaceS)
    ) {
        choices.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(dimens.spaceS)) {
                row.forEach { choice ->
                    val selected = isSelected(choice)
                    val swatch = color(choice)
                    val name = label(choice)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(ThemeCellShape)
                            .clickable(enabled = enabled) { onSelect(choice) }
                            .tapThroughWhileScrolling(enabled = enabled, onClick = { onSelect(choice) })
                            .testTag("theme_seed_$choice")
                            .semantics {
                                this.selected = selected
                                role = Role.RadioButton
                                contentDescription = name
                            }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(
                                    color = if (selected) CouiTheme.colorScheme.accent.copy(alpha = 0.18f) else Color.Transparent,
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(swatch, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = vectorResource(DsRes.drawable.ic_check),
                                        contentDescription = null,
                                        tint = if (swatch.luminance() > 0.4f) Color.Black else Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        CouiText(
                            text = name,
                            kind = CouiTextKind.GroupTitle,
                            color = CouiTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 6.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** 风格网格：每格一块迷你配色样张 + 名称，选中态用 COUI 强调色描边 */
@Composable
private fun StyleChoices(
    seed: Color,
    selected: ThemeColorStyle,
    enabled: Boolean,
    compact: Boolean,
    onSelect: (ThemeColorStyle) -> Unit,
) {
    val dimens = TrackrTheme.dimens
    val dark = TrackrTheme.isDark
    val availableWidth = (LocalConfiguration.current.screenWidthDp.dp - CouiPageDefaults.horizontalMargin * 2)
        .coerceAtLeast(200.dp)
    val columns = if (availableWidth >= 300.dp && !compact) 3 else 2
    val styles = ThemeColorStyle.entries
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(dimens.spaceS)
    ) {
        styles.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(dimens.spaceS)) {
                row.forEach { style ->
                    StyleChoice(
                        style = style,
                        seed = seed,
                        selected = style == selected,
                        enabled = enabled,
                        dark = dark,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelect(style) },
                    )
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun StyleChoice(
    style: ThemeColorStyle,
    seed: Color,
    selected: Boolean,
    enabled: Boolean,
    dark: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val scheme = remember(seed, style, dark) { generatedThemeColorScheme(seed, style, dark) }
    val accent = CouiTheme.colorScheme.accent
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = ThemeStyleCardShape,
        color = if (selected) {
            CouiTheme.colorScheme.accent.copy(alpha = 0.12f)
        } else {
            CouiTheme.colorScheme.container
        },
        modifier = modifier
            .testTag("theme_style_${style.name}")
            .semantics {
                this.selected = selected
                role = Role.RadioButton
            },
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(scheme.surface, ThemeMiniSurfaceShape)
                    .padding(6.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(scheme.secondaryContainer, ThemeMiniContainerShape)
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(Modifier.fillMaxWidth(0.5f).height(4.dp).background(scheme.onSecondaryContainer, CircleShape))
                    Box(Modifier.width(24.dp).height(10.dp).background(scheme.primary, CircleShape))
                }
                Box(Modifier.align(Alignment.BottomEnd).padding(4.dp).size(14.dp).background(scheme.tertiary, ThemeMiniDotShape))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CouiText(
                    text = stringResource(styleLabel(style)),
                    kind = CouiTextKind.GroupTitle,
                    color = if (selected) accent else CouiTheme.colorScheme.onSurface,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Start,
                )
                if (selected) {
                    Icon(
                        imageVector = vectorResource(DsRes.drawable.ic_check),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/**
 * 效果预览：一张 COUI 分组卡片，用当前配色画一条线路行 + 两个按钮。
 */
@Composable
private fun ThemePreview(
    seedName: String,
    styleName: String,
    nativeSystem: Boolean,
    useMaterial: Boolean = true,
) {
    val dims = TrackrTheme.dimens
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(dims.spaceS)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 32.dp, end = 32.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CouiText(
                text = stringResource(Res.string.theme_preview),
                kind = CouiTextKind.GroupTitle,
                color = CouiPageDefaults.themeColors().summary,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Start,
            )
            CouiText(
                text = if (nativeSystem || !useMaterial) seedName else "$seedName · $styleName",
                kind = CouiTextKind.ItemSummary,
                color = CouiPageDefaults.themeColors().summary,
                maxLines = 1,
                textAlign = TextAlign.End,
            )
        }
        Group {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(dims.spaceM)
            ) {
                CouiPill(
                    text = stringResource(Res.string.theme_preview_favorites),
                    containerColor = CouiTheme.colorScheme.accent.copy(alpha = 0.14f),
                    contentColor = CouiTheme.colorScheme.accent,
                )
                Surface(
                    shape = ThemeCellShape,
                    color = CouiTheme.colorScheme.container,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(dims.spaceM),
                        verticalArrangement = Arrangement.spacedBy(dims.spaceS)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LineBadge("M204")
                            Spacer(Modifier.width(dims.spaceS))
                            Text(
                                text = stringResource(Res.string.theme_preview_towards),
                                style = MaterialTheme.typography.bodySmall,
                                color = CouiTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            ArrivalTrailing(
                                ArrivalUi(
                                    stringResource(Res.string.theme_preview_arriving),
                                    stringResource(Res.string.theme_preview_distance),
                                    ArrivalTone.Go
                                )
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = stringResource(Res.string.theme_preview_other),
                                style = MaterialTheme.typography.bodySmall,
                                color = CouiTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = stringResource(Res.string.theme_preview_last),
                                style = MaterialTheme.typography.bodySmall,
                                color = TrackrTheme.colors.warn
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(dims.spaceS)) {
                    com.trackr.core.designsystem.coui.Button(
                        onClick = {},
                        enabled = false,
                        shape = TrackrShape.pill,
                        modifier = Modifier.weight(1f),
                        colors = com.trackr.core.designsystem.coui.ButtonDefaults.buttonColors(
                            disabledContainerColor = scheme.primary,
                            disabledContentColor = scheme.onPrimary
                        )
                    ) {
                        Text(stringResource(Res.string.theme_preview_track))
                    }
                    com.trackr.core.designsystem.coui.FilledTonalButton(
                        onClick = {},
                        enabled = false,
                        shape = TrackrShape.pill,
                        colors = com.trackr.core.designsystem.coui.ButtonDefaults.filledTonalButtonColors(
                            disabledContainerColor = scheme.secondaryContainer,
                            disabledContentColor = scheme.onSecondaryContainer
                        )
                    ) {
                        Icon(vectorResource(DsRes.drawable.ic_qr_code), null, Modifier.size(16.dp))
                        Spacer(Modifier.width(dims.spaceXs))
                        Text(stringResource(DsRes.string.transit_code))
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomColorField(rgb: Int, enabled: Boolean, onColor: (Int) -> Unit) {
    var text by rememberSaveable { mutableStateOf(rgbHex(rgb)) }
    var picker by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(rgb) { if (parseRgbHex(text) != rgb) text = rgbHex(rgb) }
    val pickColorLabel = stringResource(DsRes.string.color_picker_pick_color)
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(TrackrTheme.dimens.spaceM)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(TrackrTheme.dimens.spaceM),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = { picker = true },
                enabled = enabled,
                shape = ThemeCellShape,
                color = CouiTheme.colorScheme.container,
                modifier = Modifier
                    .size(56.dp)
                    .testTag("theme_pick_color")
                    .semantics { contentDescription = pickColorLabel },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .size(30.dp)
                            .background(Color(0xFF000000L or rgb.toLong()), CircleShape)
                    )
                }
            }
            OutlinedTextField(
                value = text,
                onValueChange = { value -> text = value; parseRgbHex(value)?.let(onColor) },
                enabled = enabled,
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("theme_hex"),
                label = { Text(stringResource(Res.string.theme_hex)) },
                shape = ThemeCellShape,
                isError = parseRgbHex(text) == null,
            )
        }
        if (parseRgbHex(text) == null) {
            Text(
                text = stringResource(Res.string.theme_hex_error),
                modifier = Modifier.testTag("theme_hex_error"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
    if (picker) {
        ColorPickerDialog(rgb, onDismiss = { picker = false }, onColor = { onColor(it); picker = false })
    }
}

private fun modeLabel(mode: ThemeMode): StringResource = when (mode) {
    ThemeMode.System -> Res.string.me_theme_system
    ThemeMode.Light -> Res.string.me_theme_light
    ThemeMode.Dark -> Res.string.me_theme_dark
}

private fun sourceLabel(source: ThemeColorSource): StringResource = when (source) {
    ThemeColorSource.System -> Res.string.theme_system
    ThemeColorSource.Preset -> Res.string.theme_preset
    ThemeColorSource.Custom -> Res.string.theme_custom
}

private fun seedLabel(seed: ThemeSeed): StringResource = when (seed) {
    ThemeSeed.Blue -> Res.string.theme_blue
    ThemeSeed.Teal -> Res.string.theme_teal
    ThemeSeed.Purple -> Res.string.theme_purple
    ThemeSeed.Rose -> Res.string.theme_rose
    ThemeSeed.Orange -> Res.string.theme_orange
    ThemeSeed.Gray -> Res.string.theme_gray
}

private fun systemSeedLabel(seed: SystemThemeSeed): StringResource = when (seed) {
    SystemThemeSeed.Primary -> Res.string.theme_primary
    SystemThemeSeed.Secondary -> Res.string.theme_secondary
    SystemThemeSeed.Tertiary -> Res.string.theme_tertiary
}

private fun styleLabel(style: ThemeColorStyle): StringResource = when (style) {
    ThemeColorStyle.TonalSpot -> Res.string.theme_tonal
    ThemeColorStyle.Neutral -> Res.string.theme_neutral
    ThemeColorStyle.Vibrant -> Res.string.theme_vibrant
    ThemeColorStyle.Expressive -> Res.string.theme_expressive
    ThemeColorStyle.Fidelity -> Res.string.theme_fidelity
    ThemeColorStyle.Content -> Res.string.theme_content
    ThemeColorStyle.Monochrome -> Res.string.theme_monochrome
    ThemeColorStyle.Rainbow -> Res.string.theme_rainbow
    ThemeColorStyle.FruitSalad -> Res.string.theme_fruit
}

private fun styleDescription(style: ThemeColorStyle): StringResource = when (style) {
    ThemeColorStyle.TonalSpot -> Res.string.theme_tonal_desc
    ThemeColorStyle.Neutral -> Res.string.theme_neutral_desc
    ThemeColorStyle.Vibrant -> Res.string.theme_vibrant_desc
    ThemeColorStyle.Expressive -> Res.string.theme_expressive_desc
    ThemeColorStyle.Fidelity -> Res.string.theme_fidelity_desc
    ThemeColorStyle.Content -> Res.string.theme_content_desc
    ThemeColorStyle.Monochrome -> Res.string.theme_monochrome_desc
    ThemeColorStyle.Rainbow -> Res.string.theme_rainbow_desc
    ThemeColorStyle.FruitSalad -> Res.string.theme_fruit_desc
}
