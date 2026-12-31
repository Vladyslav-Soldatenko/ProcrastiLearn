package com.procrastilearn.app.e2e

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.procrastilearn.app.MainActivity
import com.procrastilearn.app.R
import com.procrastilearn.app.domain.model.LearningPreferencesConfig
import com.procrastilearn.app.domain.model.RatingDelayTargets
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsRatingDelayTargetsE2eTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun setUp() {
        resetRatingDelay()
        composeTestRule.dismissOnboardingIfPresent(context)
        composeTestRule.navigateTo(context, R.string.nav_settings)
    }

    @After
    fun tearDown() {
        resetRatingDelay()
    }

    @Test
    fun theTargetItemIsShownOnlyWhileADelayIsSet() {
        assertTargetItemAbsent()

        setDelayInSettings(DELAY_SECONDS)

        awaitText(R.string.settings_rating_delay_targets_both)
        composeTestRule
            .onNodeWithText(context.string(R.string.settings_rating_delay_targets_headline))
            .performScrollTo()
            .assertIsDisplayed()

        setDelayInSettings(0)

        composeTestRule.waitUntilNodeGone(targetHeadline(), E2E_TIMEOUT_MS)
    }

    @Test
    fun theSelectionSurvivesLeavingSettingsAndTurningTheDelayOffAndOn() {
        setDelayInSettings(DELAY_SECONDS)
        openTargetsDialog()
        targetRow(R.string.settings_rating_delay_targets_overlay).performClick()
        clickOk()
        awaitText(R.string.settings_rating_delay_targets_widget_only)

        setDelayInSettings(0)
        composeTestRule.navigateTo(context, R.string.nav_dojo)
        composeTestRule.navigateTo(context, R.string.nav_settings)
        setDelayInSettings(DELAY_SECONDS)

        awaitText(R.string.settings_rating_delay_targets_widget_only)
        openTargetsDialog()
        targetRow(R.string.settings_rating_delay_targets_overlay).assertIsOff()
        targetRow(R.string.settings_rating_delay_targets_widget).assertIsOn()
        assertEquals(RatingDelayTargets(overlay = false, widget = true), storedPolicy().ratingDelayTargets)
    }

    @Test
    fun uncheckingEverythingCannotBeSaved() {
        setDelayInSettings(DELAY_SECONDS)
        openTargetsDialog()

        targetRow(R.string.settings_rating_delay_targets_overlay).performClick()
        targetRow(R.string.settings_rating_delay_targets_widget).performClick()

        composeTestRule
            .onNodeWithText(context.string(R.string.settings_rating_delay_targets_none_hint))
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(context.string(R.string.action_ok)).assertIsNotEnabled()
        composeTestRule.onNodeWithText(context.string(R.string.action_cancel)).performClick()
        awaitText(R.string.settings_rating_delay_targets_both)
        assertEquals(RatingDelayTargets(), storedPolicy().ratingDelayTargets)
    }

    private fun setDelayInSettings(seconds: Int) {
        composeTestRule
            .onNodeWithText(context.string(R.string.settings_rating_delay_headline))
            .performScrollTo()
            .performClick()
        composeTestRule.onNode(hasSetTextAction()).performTextReplacement(seconds.toString())
        clickOk()
        composeTestRule.waitUntil(E2E_TIMEOUT_MS) { storedPolicy().ratingDelaySeconds == seconds }
    }

    private fun openTargetsDialog() {
        composeTestRule.waitUntilNodeExists(targetHeadline(), E2E_TIMEOUT_MS)
        composeTestRule.onNode(targetHeadline()).performScrollTo().performClick()
    }

    private fun clickOk() {
        composeTestRule.onNodeWithText(context.string(R.string.action_ok)).performClick()
        composeTestRule.waitForIdle()
    }

    private fun assertTargetItemAbsent() {
        composeTestRule.onNode(targetHeadline()).assertDoesNotExist()
    }

    private fun targetHeadline() = hasText(context.string(R.string.settings_rating_delay_targets_headline))

    private fun targetRow(labelResId: Int) =
        composeTestRule.onNode(isToggleable() and hasText(context.string(labelResId)))

    private fun awaitText(resId: Int) {
        composeTestRule.waitUntilNodeExists(hasText(context.string(resId)), E2E_TIMEOUT_MS)
    }

    private fun storedPolicy(): LearningPreferencesConfig =
        runBlocking {
            context
                .preferencesEntryPoint()
                .dayCountersStore()
                .readPolicy()
                .first()
        }

    private fun resetRatingDelay() {
        runBlocking {
            context.preferencesEntryPoint().dayCountersStore().run {
                setRatingDelaySeconds(0)
                setRatingDelayTargets(RatingDelayTargets())
            }
        }
    }

    private companion object {
        const val DELAY_SECONDS = 5
    }
}
