package com.procrastilearn.app.ui.screens.settings.components

import android.content.Context
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.procrastilearn.app.R
import com.procrastilearn.app.domain.model.RatingDelayTargets
import com.procrastilearn.app.testing.ComponentActivityRegistrationRule
import com.procrastilearn.app.ui.theme.MyApplicationTheme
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
class RatingDelayTargetsSettingsItemTest {
    private val composeTestRule = createComposeRule()

    @get:Rule
    val rules: TestRule =
        RuleChain
            .outerRule(ComponentActivityRegistrationRule())
            .around(composeTestRule)

    private val context: Context = ApplicationProvider.getApplicationContext()

    private var clicks = 0

    @Test
    fun `shows both places when the delay applies to both`() {
        setContent(RatingDelayTargets(overlay = true, widget = true))

        assertSummary(R.string.settings_rating_delay_targets_both)
    }

    @Test
    fun `shows overlay only`() {
        setContent(RatingDelayTargets(overlay = true, widget = false))

        assertSummary(R.string.settings_rating_delay_targets_overlay_only)
    }

    @Test
    fun `shows widget only`() {
        setContent(RatingDelayTargets(overlay = false, widget = true))

        assertSummary(R.string.settings_rating_delay_targets_widget_only)
    }

    @Test
    fun `row click triggers callback`() {
        setContent(RatingDelayTargets())

        composeTestRule
            .onNodeWithText(string(R.string.settings_rating_delay_targets_headline))
            .assertHasClickAction()
            .performClick()

        assertThat(clicks).isEqualTo(1)
    }

    private fun assertSummary(resId: Int) {
        composeTestRule.onNodeWithText(string(R.string.settings_rating_delay_targets_headline)).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(resId)).assertIsDisplayed()
    }

    private fun setContent(targets: RatingDelayTargets) {
        composeTestRule.setContent {
            MyApplicationTheme {
                RatingDelayTargetsSettingsItem(
                    targets = targets,
                    onClick = { clicks++ },
                )
            }
        }
    }

    private fun string(resId: Int): String = context.getString(resId)
}
