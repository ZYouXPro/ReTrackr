package com.trackr.ui.screens.me

import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.trackr.core.designsystem.theme.*
import com.trackr.core.model.*
import com.trackr.core.testing.FakeSettingsRepository
import com.trackr.feature.me.resources.Res
import com.trackr.feature.me.resources.me_theme_system
import com.trackr.feature.me.resources.theme_mode
import org.jetbrains.compose.resources.stringResource
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ThemeSettingsScreenTest {
    @get:Rule val rule = createComposeRule()
    private val settings = FakeSettingsRepository()

    private fun show(system: SystemThemeColors? = null) {
        val vm = ThemeSettingsViewModel(settings)
        rule.setContent {
            val state by vm.uiState.collectAsStateWithLifecycle()
            TrackrTheme(themeMode = state.mode, themeColors = state.colors) {
                ThemeSettingsScreen(state, vm::onEvent, systemColors = system)
            }
        }
    }
    private fun scrollTo(matcher: SemanticsMatcher) = rule.onNodeWithTag("theme_settings").performScrollToNode(matcher)

    /** 默认关闭 Material 配色，取色界面隐藏；测试里先打开开关再操作下方选色控件 */
    private fun enableMaterialColors() {
        scrollTo(hasTestTag("theme_use_material"))
        rule.onNodeWithTag("theme_use_material").performClick()
        rule.waitForIdle()
    }

    @Test
    fun materialColorPickerHiddenByDefault_andRevealedByToggle() {
        val vm = ThemeSettingsViewModel(settings)
        var themeModeTitle = ""
        var systemModeLabel = ""
        rule.setContent {
            val state by vm.uiState.collectAsStateWithLifecycle()
            themeModeTitle = stringResource(Res.string.theme_mode)
            systemModeLabel = stringResource(Res.string.me_theme_system)
            TrackrTheme(themeMode = state.mode, themeColors = state.colors) {
                ThemeSettingsScreen(state, vm::onEvent, systemColors = null)
            }
        }
        assertFalse(settings.themeColors.value.useMaterialColors)
        rule.onNodeWithTag("theme_use_material").assertExists()
        rule.onNodeWithTag("theme_source_Preset").assertDoesNotExist()
        rule.onNodeWithTag("theme_mode_segmented").assertExists()
        rule.onNodeWithText(themeModeTitle).assertExists()
        rule.onNodeWithText("主题颜色").assertDoesNotExist()
        rule.onNodeWithText("Theme color").assertDoesNotExist()
        rule.onNode(hasText(systemModeLabel) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected))
            .assertIsSelected()
        rule.onNodeWithText("即时生效 · 自动保存").assertDoesNotExist()
        rule.onNodeWithText("Applied instantly · Saved automatically").assertDoesNotExist()
        enableMaterialColors()
        assertTrue(settings.themeColors.value.useMaterialColors)
        scrollTo(hasTestTag("theme_source_Preset"))
        rule.onNodeWithTag("theme_source_Preset").assertIsDisplayed()
    }

    @Test
    fun allNineStylesAreAvailableWithoutExpanding() {
        show()
        enableMaterialColors()
        scrollTo(hasTestTag("theme_seed_Teal"))
        rule.onNodeWithTag("theme_seed_Teal").performClick()
        assertEquals(ThemeSeed.Teal, settings.themeColors.value.preset)
        scrollTo(hasTestTag("theme_style_Expressive"))
        rule.onNodeWithTag("theme_style_Expressive").performClick()
        scrollTo(hasTestTag("theme_style_Monochrome"))
        rule.onNodeWithTag("theme_style_Monochrome").performClick()
        assertEquals(ThemeColorStyle.Monochrome, settings.themeColors.value.style)
        rule.onNodeWithTag("theme_more").assertDoesNotExist()
        ThemeColorStyle.entries.forEach { rule.onNodeWithTag("theme_style_${it.name}").assertExists() }
    }

    @Test
    fun systemFollowingHidesStylePickerAndSystemSeedReenablesIt() {
        val system = SystemThemeColors(generatedThemeColorScheme(Color.Green, ThemeColorStyle.Neutral, false), generatedThemeColorScheme(Color.Green, ThemeColorStyle.Neutral, true), Color.Red, Color.Green, Color.Blue)
        show(system)
        enableMaterialColors()
        scrollTo(hasTestTag("theme_source_System"))
        rule.onNodeWithTag("theme_source_System").performClick()
        scrollTo(hasTestTag("theme_system_managed"))
        rule.onNodeWithTag("theme_style_TonalSpot").assertDoesNotExist()
        scrollTo(hasTestTag("theme_seed_Tertiary"))
        rule.onNodeWithTag("theme_seed_Tertiary").performClick()
        assertFalse(settings.themeColors.value.followSystem)
        assertEquals(SystemThemeSeed.Tertiary, settings.themeColors.value.systemSeed)
        scrollTo(hasTestTag("theme_style_TonalSpot"))
        rule.onNodeWithTag("theme_style_TonalSpot").assertIsDisplayed()
    }

    @Test
    fun systemFollowingSwitchTurnsOffDirectly() {
        val system = SystemThemeColors(generatedThemeColorScheme(Color.Green, ThemeColorStyle.Neutral, false), generatedThemeColorScheme(Color.Green, ThemeColorStyle.Neutral, true), Color.Red, Color.Green, Color.Blue)
        show(system)
        // COUI-Kit 版本默认关闭「使用 Material 主题配色」，取色界面先打开开关才显示
        enableMaterialColors()
        scrollTo(hasTestTag("theme_source_System"))
        rule.onNodeWithTag("theme_source_System").performClick()
        assertTrue(settings.themeColors.value.followSystem)
        scrollTo(hasTestTag("theme_follow_system"))
        rule.onNodeWithTag("theme_follow_system").performClick()
        assertFalse(settings.themeColors.value.followSystem)
        rule.onNodeWithTag("theme_follow_system").performClick()
        assertTrue(settings.themeColors.value.followSystem)
    }

    @Test
    fun invalidHexKeepsLastValidColorAndDisplaysError() {
        show()
        enableMaterialColors()
        scrollTo(hasTestTag("theme_source_Custom"))
        rule.onNodeWithTag("theme_source_Custom").performClick()
        scrollTo(hasTestTag("theme_hex"))
        rule.onNodeWithTag("theme_hex").performTextReplacement("#CF304A")
        assertEquals(0xCF304A, settings.themeColors.value.customRgb)
        rule.onNodeWithTag("theme_hex").performTextReplacement("#XYZ")
        assertEquals(0xCF304A, settings.themeColors.value.customRgb)
        scrollTo(hasTestTag("theme_hex_error"))
        rule.onNodeWithTag("theme_hex_error").assertIsDisplayed()
    }
}
