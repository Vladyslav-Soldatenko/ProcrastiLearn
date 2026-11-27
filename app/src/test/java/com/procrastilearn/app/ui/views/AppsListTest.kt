package com.procrastilearn.app.ui.views

import android.content.res.Resources
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import com.google.common.truth.Truth.assertThat
import com.procrastilearn.app.domain.model.AppInfo
import com.procrastilearn.app.testing.ComponentActivityRegistrationRule
import io.mockk.called
import io.mockk.mockk
import io.mockk.verify
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [33],
    manifest = Config.NONE,
    qualifiers = "xlarge",
)
class AppsListTest {
    private val composeTestRule = createComposeRule()

    @get:Rule
    val rules: TestRule =
        RuleChain
            .outerRule(ComponentActivityRegistrationRule())
            .around(composeTestRule)

    private lateinit var mockOnToggleEnabled: (Boolean) -> Unit
    private lateinit var mockOnToggle: (AppInfo) -> Unit

    private val testApps =
        persistentListOf(
            AppInfo(
                packageName = "com.app1",
                label = "App 1",
                icon =
                    android.graphics.Color.RED
                        .toDrawable(),
            ),
            AppInfo(
                packageName = "com.app2",
                label = "App 2",
                icon =
                    android.graphics.Color.BLUE
                        .toDrawable(),
            ),
            AppInfo(
                packageName = "com.app3",
                label = "App 3 with very long name that should be truncated",
                icon = null,
            ),
        )

    @Before
    fun setup() {
        mockOnToggleEnabled = mockk(relaxed = true)
        mockOnToggle = mockk(relaxed = true)
    }

    @Test
    fun `displays loading indicator when isLoading is true`() {
        composeTestRule.setContent {
            AppsList(
                apps = persistentListOf(),
                selectedKeys = persistentSetOf(),
                isEnabled = true,
                isLoading = true,
                errorMessage = null,
                onEnabledChange = mockOnToggleEnabled,
                onToggle = mockOnToggle,
            )
        }

        composeTestRule
            .onNodeWithTag("apps_list_loading_indicator")
            .assertIsDisplayed()
    }

    @Test
    fun `displays error message when errorMessage is not null`() {
        val errorMessage = "Network error occurred"

        composeTestRule.setContent {
            AppsList(
                apps = persistentListOf(),
                selectedKeys = persistentSetOf(),
                isEnabled = true,
                isLoading = false,
                errorMessage = errorMessage,
                onEnabledChange = mockOnToggleEnabled,
                onToggle = mockOnToggle,
            )
        }

        composeTestRule
            .onNodeWithTag("apps_list_error_text")
            .assertIsDisplayed()
            .assertTextContains(errorMessage, substring = true)
    }

    @Test
    fun `displays list of apps when not loading and no error`() {
        composeTestRule.setContent {
            AppsList(
                apps = testApps,
                selectedKeys = persistentSetOf(),
                isEnabled = true,
                isLoading = false,
                errorMessage = null,
                onEnabledChange = mockOnToggleEnabled,
                onToggle = mockOnToggle,
            )
        }

        testApps.forEach { app ->
            composeTestRule
                .onNodeWithTag("app_row_${app.packageName}")
                .assertIsDisplayed()

            composeTestRule
                .onNodeWithText(app.label)
                .assertIsDisplayed()
        }
    }

    @Test
    fun `enable toggle is displayed and clickable`() {
        composeTestRule.setContent {
            AppsList(
                apps = testApps,
                selectedKeys = persistentSetOf(),
                isEnabled = false,
                isLoading = false,
                errorMessage = null,
                onEnabledChange = mockOnToggleEnabled,
                onToggle = mockOnToggle,
            )
        }

        composeTestRule
            .onNodeWithTag("apps_list_enable_toggle")
            .assertIsDisplayed()
            .performClick()

        verify { mockOnToggleEnabled.invoke(true) }
    }

    @Test
    fun `enable checkbox reflects enabled state`() {
        composeTestRule.setContent {
            AppsList(
                apps = testApps,
                selectedKeys = persistentSetOf(),
                isEnabled = true,
                isLoading = false,
                errorMessage = null,
                onEnabledChange = mockOnToggleEnabled,
                onToggle = mockOnToggle,
            )
        }

        composeTestRule
            .onNodeWithTag("apps_list_enable_checkbox")
            .assertIsOn()
    }

    @Test
    fun `enable checkbox reflects disabled state`() {
        composeTestRule.setContent {
            AppsList(
                apps = testApps,
                selectedKeys = persistentSetOf(),
                isEnabled = false,
                isLoading = false,
                errorMessage = null,
                onEnabledChange = mockOnToggleEnabled,
                onToggle = mockOnToggle,
            )
        }

        composeTestRule
            .onNodeWithTag("apps_list_enable_checkbox")
            .assertIsOff()
    }

    @Test
    fun `clicking enable checkbox toggles state`() {
        composeTestRule.setContent {
            AppsList(
                apps = testApps,
                selectedKeys = persistentSetOf(),
                isEnabled = false,
                isLoading = false,
                errorMessage = null,
                onEnabledChange = mockOnToggleEnabled,
                onToggle = mockOnToggle,
            )
        }

        composeTestRule
            .onNodeWithTag("apps_list_enable_checkbox")
            .performClick()

        verify { mockOnToggleEnabled.invoke(true) }
    }

    @Test
    fun `app checkboxes reflect selected state`() {
        val selectedKeys = persistentSetOf("com.app1", "com.app3")

        composeTestRule.setContent {
            AppsList(
                apps = testApps,
                selectedKeys = selectedKeys,
                isEnabled = true,
                isLoading = false,
                errorMessage = null,
                onEnabledChange = mockOnToggleEnabled,
                onToggle = mockOnToggle,
            )
        }

        composeTestRule
            .onNodeWithTag("app_checkbox_com.app1")
            .assertIsOn()

        composeTestRule
            .onNodeWithTag("app_checkbox_com.app2")
            .assertIsOff()

        composeTestRule
            .onNodeWithTag("app_checkbox_com.app3")
            .assertIsOn()
    }

    @Test
    fun `clicking app row toggles selection when enabled`() {
        composeTestRule.setContent {
            AppsList(
                apps = testApps,
                selectedKeys = persistentSetOf(),
                isEnabled = true,
                isLoading = false,
                errorMessage = null,
                onEnabledChange = mockOnToggleEnabled,
                onToggle = mockOnToggle,
            )
        }

        composeTestRule
            .onNodeWithTag("app_row_com.app1")
            .performClick()

        verify { mockOnToggle.invoke(testApps[0]) }
    }

    @Test
    fun `clicking app checkbox toggles selection when enabled`() {
        composeTestRule.setContent {
            AppsList(
                apps = testApps,
                selectedKeys = persistentSetOf("com.app1"),
                isEnabled = true,
                isLoading = false,
                errorMessage = null,
                onEnabledChange = mockOnToggleEnabled,
                onToggle = mockOnToggle,
            )
        }

        composeTestRule
            .onNodeWithTag("app_checkbox_com.app1")
            .performClick()

        verify { mockOnToggle.invoke(testApps[0]) }
    }

    @Test
    fun `app rows are not clickable when disabled`() {
        composeTestRule.setContent {
            AppsList(
                apps = testApps,
                selectedKeys = persistentSetOf(),
                isEnabled = false,
                isLoading = false,
                errorMessage = null,
                onEnabledChange = mockOnToggleEnabled,
                onToggle = mockOnToggle,
            )
        }

        composeTestRule
            .onNodeWithTag("app_row_com.app1")
            .performClick()

        verify { mockOnToggle wasNot called }
    }

    @Test
    fun `app checkboxes are disabled when isEnabled is false`() {
        composeTestRule.setContent {
            AppsList(
                apps = testApps,
                selectedKeys = persistentSetOf(),
                isEnabled = false,
                isLoading = false,
                errorMessage = null,
                onEnabledChange = mockOnToggleEnabled,
                onToggle = mockOnToggle,
            )
        }

        testApps.forEach { app ->
            composeTestRule
                .onNodeWithTag("app_checkbox_${app.packageName}")
                .assertIsNotEnabled()
        }
    }

    @Test
    fun `app checkboxes are enabled when isEnabled is true`() {
        composeTestRule.setContent {
            AppsList(
                apps = testApps,
                selectedKeys = persistentSetOf(),
                isEnabled = true,
                isLoading = false,
                errorMessage = null,
                onEnabledChange = mockOnToggleEnabled,
                onToggle = mockOnToggle,
            )
        }

        testApps.forEach { app ->
            composeTestRule
                .onNodeWithTag("app_checkbox_${app.packageName}")
                .assertIsEnabled()
        }
    }

    @Test
    fun `empty apps list displays only enable toggle`() {
        composeTestRule.setContent {
            AppsList(
                apps = persistentListOf(),
                selectedKeys = persistentSetOf(),
                isEnabled = true,
                isLoading = false,
                errorMessage = null,
                onEnabledChange = mockOnToggleEnabled,
                onToggle = mockOnToggle,
            )
        }

        composeTestRule
            .onNodeWithTag("apps_list_enable_toggle")
            .assertIsDisplayed()

        composeTestRule
            .onAllNodesWithTag("app_row_com.app1", useUnmergedTree = true)
            .assertCountEquals(0)
    }

    @Test
    fun `app with no icon still displays correctly`() {
        val appWithoutIcon = testApps[2] // App 3 has null icon

        composeTestRule.setContent {
            AppsList(
                apps = persistentListOf(appWithoutIcon),
                selectedKeys = persistentSetOf(),
                isEnabled = true,
                isLoading = false,
                errorMessage = null,
                onEnabledChange = mockOnToggleEnabled,
                onToggle = mockOnToggle,
            )
        }

        composeTestRule
            .onNodeWithTag("app_row_${appWithoutIcon.packageName}")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText(appWithoutIcon.label)
            .assertIsDisplayed()
    }

    @Test
    fun `scrolling works with many apps`() {
        val manyApps =
            List(50) { index ->
                AppInfo(
                    packageName = "com.app$index",
                    label = "App $index",
                    icon = null,
                )
            }.toImmutableList()

        composeTestRule.setContent {
            AppsList(
                apps = manyApps,
                selectedKeys = persistentSetOf(),
                isEnabled = true,
                isLoading = false,
                errorMessage = null,
                onEnabledChange = mockOnToggleEnabled,
                onToggle = mockOnToggle,
            )
        }

        // Check first app is displayed
        composeTestRule
            .onNodeWithText("App 0")
            .assertIsDisplayed()

        // Scroll to bottom
        composeTestRule
            .onNode(hasScrollAction())
            .performScrollToNode(hasTestTag("app_row_com.app49"))

        // Verify last app is displayed
        composeTestRule
            .onNodeWithText("App 49", useUnmergedTree = true)
            .assertIsDisplayed()
    }

    @Test
    fun `oversized bitmap icon is rasterized at display size`() {
        val icon = createBitmap(2000, 2000).toDrawable(Resources.getSystem())

        assertThat(painterSizeFor(icon)).isEqualTo(Size(90f, 90f))
    }

    @Test
    fun `oversized non-bitmap icon is rasterized at display size`() {
        val icon =
            object : ColorDrawable(android.graphics.Color.RED) {
                override fun getIntrinsicWidth() = 8000

                override fun getIntrinsicHeight() = 8000
            }

        assertThat(painterSizeFor(icon)).isEqualTo(Size(90f, 90f))
    }

    private fun painterSizeFor(icon: Drawable): Size {
        lateinit var painter: Painter
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 3f)) {
                painter = rememberDrawablePainter(icon)
            }
        }
        return composeTestRule.runOnIdle { painter.intrinsicSize }
    }
}
