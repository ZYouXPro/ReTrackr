package com.trackr.ui.screens.me

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.trackr.core.designsystem.theme.TrackrTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AboutScreenTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun aboutInfo_showsCouiKitLinkAndOpensGitHubUrls() {
        val openedUris = mutableListOf<String>()
        val fakeUriHandler = object : UriHandler {
            override fun openUri(uri: String) {
                openedUris += uri
            }
        }

        rule.setContent {
            TrackrTheme {
                CompositionLocalProvider(LocalUriHandler provides fakeUriHandler) {
                    AboutScreen(
                        state = AboutUiState(versionName = "0.9.9-zyoux"),
                        onEvent = {},
                    )
                }
            }
        }

        rule.onNodeWithText("zyoux").assertIsDisplayed()
        rule.onNodeWithText("为我发电").assertIsDisplayed()
        rule.onNodeWithText("UI").assertIsDisplayed()
        rule.onNodeWithText("ItosEO/COUI-Kit").assertIsDisplayed()
        rule.onNodeWithText("5151561/Trackr").assertIsDisplayed()
        rule.onNodeWithText("原作者").assertIsDisplayed()

        rule.onNodeWithText("为我发电").performClick()
        rule.onNodeWithText("ItosEO/COUI-Kit").performClick()
        rule.onNodeWithText("5151561/Trackr").performClick()

        assertEquals(listOf(AFDIAN_URL, COUI_KIT_URL, PROJECT_URL), openedUris)
    }
}
