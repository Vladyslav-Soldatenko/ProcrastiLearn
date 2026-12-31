package com.procrastilearn.app.ui.screens.settings.components

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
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
class RatingDelayTargetsDialogTest {
    private val composeTestRule = createComposeRule()

    @get:Rule
    val rules: TestRule =
        RuleChain
            .outerRule(ComponentActivityRegistrationRule())
            .around(composeTestRule)

    private val context: Context = ApplicationProvider.getApplicationContext()

    private val confirmed = mutableListOf<RatingDelayTargets>()
    private var dismissals = 0

    @Test
    fun `shows the title and both options with their descriptions`() {
        setContent(RatingDelayTargets())

        listOf(
            R.string.settings_rating_delay_targets_title,
            R.string.settings_rating_delay_targets_overlay,
            R.string.settings_rating_delay_targets_overlay_desc,
            R.string.settings_rating_delay_targets_widget,
            R.string.settings_rating_delay_targets_widget_desc,
        ).forEach { composeTestRule.onNodeWithText(string(it), useUnmergedTree = true).assertIsDisplayed() }
    }

    @Test
    fun `checkboxes reflect the current selection`() {
        setContent(RatingDelayTargets(overlay = true, widget = false))

        overlayRow().assertIsOn()
        widgetRow().assertIsOff()
    }

    @Test
    fun `OK returns the unchanged selection`() {
        val widgetOnly = RatingDelayTargets(overlay = false, widget = true)
        setContent(widgetOnly)

        okButton().performClick()

        assertThat(confirmed).containsExactly(widgetOnly)
    }

    @Test
    fun `unchecking the overlay keeps only the widget`() {
        setContent(RatingDelayTargets())

        overlayRow().performClick()
        okButton().performClick()

        assertThat(confirmed).containsExactly(RatingDelayTargets(overlay = false, widget = true))
    }

    @Test
    fun `unchecking the widget keeps only the overlay`() {
        setContent(RatingDelayTargets())

        widgetRow().performClick()
        okButton().performClick()

        assertThat(confirmed).containsExactly(RatingDelayTargets(overlay = true, widget = false))
    }

    @Test
    fun `unchecking both disables OK and explains how to turn the delay off`() {
        setContent(RatingDelayTargets())

        overlayRow().performClick()
        widgetRow().performClick()

        noneHint().assertIsDisplayed()
        okButton().assertIsNotEnabled().performClick()
        assertThat(confirmed).isEmpty()
    }

    @Test
    fun `checking one again hides the hint and enables OK`() {
        setContent(RatingDelayTargets())
        overlayRow().performClick()
        widgetRow().performClick()

        widgetRow().performClick()

        noneHint().assertDoesNotExist()
        okButton().assertIsEnabled().performClick()
        assertThat(confirmed).containsExactly(RatingDelayTargets(overlay = false, widget = true))
    }

    @Test
    fun `no hint is shown while something is selected`() {
        setContent(RatingDelayTargets(overlay = true, widget = false))

        noneHint().assertDoesNotExist()
        okButton().assertIsEnabled()
    }

    @Test
    fun `cancel dismisses without confirming`() {
        setContent(RatingDelayTargets())
        overlayRow().performClick()

        composeTestRule.onNodeWithText(string(R.string.action_cancel)).performClick()

        assertThat(dismissals).isEqualTo(1)
        assertThat(confirmed).isEmpty()
    }

    private fun overlayRow() = row(R.string.settings_rating_delay_targets_overlay)

    private fun widgetRow() = row(R.string.settings_rating_delay_targets_widget)

    private fun row(resId: Int) = composeTestRule.onNode(isToggleable() and hasText(string(resId)))

    private fun okButton() = composeTestRule.onNodeWithText(string(R.string.action_ok))

    private fun noneHint() = composeTestRule.onNodeWithText(string(R.string.settings_rating_delay_targets_none_hint))

    private fun setContent(targets: RatingDelayTargets) {
        composeTestRule.setContent {
            MyApplicationTheme {
                RatingDelayTargetsDialog(
                    currentTargets = targets,
                    onConfirm = { confirmed += it },
                    onDismiss = { dismissals++ },
                )
            }
        }
    }

    private fun string(resId: Int): String = context.getString(resId)
}
