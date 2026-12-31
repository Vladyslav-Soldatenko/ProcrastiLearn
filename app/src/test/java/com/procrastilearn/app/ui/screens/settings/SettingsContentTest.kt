package com.procrastilearn.app.ui.screens.settings

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.procrastilearn.app.R
import com.procrastilearn.app.domain.model.AiReasoningEffort
import com.procrastilearn.app.domain.model.GateTimingField
import com.procrastilearn.app.domain.model.GateTimingValidationError
import com.procrastilearn.app.domain.model.Language
import com.procrastilearn.app.domain.model.MixMode
import com.procrastilearn.app.domain.model.NewCardOrder
import com.procrastilearn.app.domain.model.RatingDelayTargets
import com.procrastilearn.app.domain.model.StudyDirectionMode
import com.procrastilearn.app.domain.parser.VocabularyImportOption
import com.procrastilearn.app.testing.ComponentActivityRegistrationRule
import com.procrastilearn.app.ui.GateTimingSaveState
import com.procrastilearn.app.ui.theme.MyApplicationTheme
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
@Suppress("LargeClass")
class SettingsContentTest {
    private val composeTestRule = createComposeRule()

    @get:Rule
    val rules: TestRule =
        RuleChain
            .outerRule(ComponentActivityRegistrationRule())
            .around(composeTestRule)

    private lateinit var context: Context
    private val defaultImportOption =
        VocabularyImportOption(
            id = "apkg",
            titleResId = R.string.settings_import_option_anki_apkg,
            descriptionResId = R.string.settings_import_option_anki_apkg_desc,
            mimeTypes = listOf("application/apkg"),
            extensions = setOf("apkg"),
        )

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `renders key settings rows`() {
        setContent()

        composeTestRule.onNodeWithText(string(R.string.settings_study_mode_title)).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.settings_add_cards_for_today_title)).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.settings_new_cards_per_day_title)).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.settings_new_card_order_title)).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.settings_reviews_per_day_title)).assertIsDisplayed()
        composeTestRule
            .onNodeWithText(
                string(R.string.settings_rating_delay_headline),
            ).performScrollTo()
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithText(string(R.string.settings_language_pair_title))
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithText(string(R.string.settings_overlay_headline))
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.settings_about_us_row)).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.settings_import_row)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `add widget is hidden when the launcher cannot pin widgets`() {
        setContent()

        composeTestRule.onNodeWithText(string(R.string.settings_add_widget_title)).assertDoesNotExist()
    }

    @Test
    fun `add widget asks to pin the widget`() {
        var clicks = 0
        setContent(onAddWidgetClick = { clicks++ })

        composeTestRule.onNodeWithText(string(R.string.settings_add_widget_title)).performScrollTo().performClick()

        assertThat(clicks).isEqualTo(1)
    }

    @Test
    fun `import option selection triggers callback`() {
        var selectedOptionId: String? = null
        setContent(onImportOptionSelect = { selectedOptionId = it.id })

        composeTestRule.onNodeWithText(string(R.string.settings_import_row)).performScrollTo().performClick()
        composeTestRule.onNodeWithText(string(R.string.settings_import_option_anki_apkg)).performClick()

        assertThat(selectedOptionId).isEqualTo("apkg")
    }

    @Test
    fun `selecting mix mode option updates callback and closes dialog`() {
        var selectedMode: MixMode? = null
        setContent(onMixModeChange = { selectedMode = it })

        composeTestRule.onNodeWithText(string(R.string.settings_study_mode_title)).performClick()
        composeTestRule.onNodeWithText(string(R.string.settings_study_mode_reviews_first)).performClick()

        assertThat(selectedMode).isEqualTo(MixMode.REVIEWS_FIRST)
        // dialog dismissed after selection
        composeTestRule.onNodeWithText(string(R.string.settings_new_cards_per_day_title)).assertIsDisplayed()
    }

    @Test
    fun `new card order settings item displays the current order`() {
        setContent(newCardOrder = NewCardOrder.RANDOM)

        composeTestRule.onNodeWithText(string(R.string.settings_new_card_order_title)).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.settings_new_card_order_random)).assertIsDisplayed()
    }

    @Test
    fun `selecting new card order option updates callback and closes dialog`() {
        var selectedOrder: NewCardOrder? = null
        setContent(onNewCardOrderChange = { selectedOrder = it })

        composeTestRule.onNodeWithText(string(R.string.settings_new_card_order_title)).performClick()
        composeTestRule.onNodeWithText(string(R.string.settings_new_card_order_random)).performClick()

        assertThat(selectedOrder).isEqualTo(NewCardOrder.RANDOM)
        composeTestRule.onNodeWithText(string(R.string.settings_reviews_per_day_title)).assertIsDisplayed()
    }

    @Test
    fun `study direction settings item is displayed with the current mode`() {
        setContent(studyDirectionMode = StudyDirectionMode.BACKWARD)

        composeTestRule.onNodeWithText(string(R.string.settings_review_direction_title)).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.settings_review_direction_backward)).assertIsDisplayed()
    }

    @Test
    fun `clicking the study direction item opens the study direction dialog`() {
        setContent()

        composeTestRule.onNodeWithText(string(R.string.settings_review_direction_title)).performClick()

        composeTestRule.onNodeWithText(string(R.string.settings_review_direction_bidirectional)).assertIsDisplayed()
    }

    @Test
    fun `selecting a study direction option updates callback and closes dialog`() {
        var selectedMode: StudyDirectionMode? = null
        setContent(onStudyDirectionModeChange = { selectedMode = it })

        composeTestRule.onNodeWithText(string(R.string.settings_review_direction_title)).performClick()
        composeTestRule.onNodeWithText(string(R.string.settings_review_direction_backward)).performClick()

        assertThat(selectedMode).isEqualTo(StudyDirectionMode.BACKWARD)
        // dialog dismissed after selection
        composeTestRule.onNodeWithText(string(R.string.settings_new_cards_per_day_title)).assertIsDisplayed()
    }

    @Test
    fun `confirming new per day value invokes callback`() {
        var newPerDay: Int? = null
        setContent(onNewPerDayChange = { newPerDay = it })

        composeTestRule.onNodeWithText(string(R.string.settings_new_cards_per_day_title)).performClick()

        val field = composeTestRule.onNode(hasSetTextAction())
        field.performTextClearance()
        field.performTextInput("42")

        composeTestRule.onNodeWithText(string(R.string.action_ok)).performClick()

        assertThat(newPerDay).isEqualTo(42)
        // dialog dismissed after submission; ensure primary row still visible
        composeTestRule.onNodeWithText(string(R.string.settings_new_cards_per_day_title)).assertIsDisplayed()
    }

    @Test
    fun `new per day dialog title shows available new count`() {
        setContent(availableNewCount = 17)

        composeTestRule.onNodeWithText(string(R.string.settings_new_cards_per_day_title)).performClick()

        composeTestRule
            .onNodeWithText(context.getString(R.string.settings_new_cards_per_day_dialog_title, 17))
            .assertIsDisplayed()
    }

    @Test
    fun `opening new per day dialog triggers on-demand count load`() {
        var dialogOpenedCount = 0
        setContent(onNewPerDayDialogOpen = { dialogOpenedCount++ })

        composeTestRule.onNodeWithText(string(R.string.settings_new_cards_per_day_title)).performClick()

        assertThat(dialogOpenedCount).isEqualTo(1)
    }

    @Test
    fun `add cards for today dialog title shows how many more can be added today`() {
        setContent(availableToAddToday = 23)

        composeTestRule.onNodeWithText(string(R.string.settings_add_cards_for_today_title)).performClick()

        composeTestRule
            .onNodeWithText(context.getString(R.string.settings_add_cards_for_today_dialog_title, 23))
            .assertIsDisplayed()
    }

    @Test
    fun `opening add cards for today dialog triggers on-demand count load`() {
        var dialogOpenedCount = 0
        setContent(onNewPerDayDialogOpen = { dialogOpenedCount++ })

        composeTestRule.onNodeWithText(string(R.string.settings_add_cards_for_today_title)).performClick()

        assertThat(dialogOpenedCount).isEqualTo(1)
    }

    @Test
    fun `add cards for today OK is disabled until a value is entered`() {
        setContent()

        composeTestRule.onNodeWithText(string(R.string.settings_add_cards_for_today_title)).performClick()

        // Default/empty input (0) - OK should be disabled
        composeTestRule.onNodeWithText(string(R.string.action_ok)).assertIsNotEnabled()

        val field = composeTestRule.onNode(hasSetTextAction())
        field.performTextClearance()
        field.performTextInput("5")

        composeTestRule.onNodeWithText(string(R.string.action_ok)).assertIsEnabled()
    }

    @Test
    fun `confirming add cards for today value invokes callback and closes dialog`() {
        var addedAmount: Int? = null
        setContent(onAddCardsForToday = { addedAmount = it })

        composeTestRule.onNodeWithText(string(R.string.settings_add_cards_for_today_title)).performClick()

        val field = composeTestRule.onNode(hasSetTextAction())
        field.performTextClearance()
        field.performTextInput("16")

        composeTestRule.onNodeWithText(string(R.string.action_ok)).performClick()

        assertThat(addedAmount).isEqualTo(16)
        // dialog dismissed after submission; ensure primary row still visible
        composeTestRule.onNodeWithText(string(R.string.settings_add_cards_for_today_title)).assertIsDisplayed()
    }

    @Test
    fun `add cards for today OK is disabled once entered value exceeds what can still be added`() {
        var addedAmount: Int? = null
        setContent(availableToAddToday = 5, onAddCardsForToday = { addedAmount = it })

        composeTestRule.onNodeWithText(string(R.string.settings_add_cards_for_today_title)).performClick()

        val field = composeTestRule.onNode(hasSetTextAction())
        field.performTextClearance()
        field.performTextInput("222")

        composeTestRule.onNodeWithText(string(R.string.action_ok)).assertIsNotEnabled()
        composeTestRule.onNodeWithText(string(R.string.action_ok)).performClick()

        assertThat(addedAmount).isNull()
    }

    @Test
    fun `add cards for today OK is enabled at exactly the remaining capacity`() {
        var addedAmount: Int? = null
        setContent(availableToAddToday = 5, onAddCardsForToday = { addedAmount = it })

        composeTestRule.onNodeWithText(string(R.string.settings_add_cards_for_today_title)).performClick()

        val field = composeTestRule.onNode(hasSetTextAction())
        field.performTextClearance()
        field.performTextInput("5")

        composeTestRule.onNodeWithText(string(R.string.action_ok)).assertIsEnabled()
        composeTestRule.onNodeWithText(string(R.string.action_ok)).performClick()

        assertThat(addedAmount).isEqualTo(5)
    }

    @Test
    fun `add cards for today OK stays disabled for any input when nothing can be added`() {
        var addedAmount: Int? = null
        setContent(availableToAddToday = 0, onAddCardsForToday = { addedAmount = it })

        composeTestRule.onNodeWithText(string(R.string.settings_add_cards_for_today_title)).performClick()

        val field = composeTestRule.onNode(hasSetTextAction())
        field.performTextClearance()
        field.performTextInput("222")

        composeTestRule.onNodeWithText(string(R.string.action_ok)).assertIsNotEnabled()
        composeTestRule.onNodeWithText(string(R.string.action_ok)).performClick()

        assertThat(addedAmount).isNull()
    }

    @Test
    fun `confirming rating delay value invokes callback and closes dialog`() {
        var ratingDelay: Int? = null
        setContent(onRatingDelayChange = { ratingDelay = it })

        composeTestRule.onNodeWithText(string(R.string.settings_rating_delay_headline)).performScrollTo().performClick()

        val field = composeTestRule.onNode(hasSetTextAction())
        field.performTextClearance()
        field.performTextInput("8")

        composeTestRule.onNodeWithText(string(R.string.action_ok)).performClick()

        assertThat(ratingDelay).isEqualTo(8)
        // dialog dismissed after submission; ensure primary row still visible
        composeTestRule.onNodeWithText(string(R.string.settings_rating_delay_headline)).assertIsDisplayed()
    }

    @Test
    fun `rating delay OK is disabled once entered value exceeds the sixty second cap`() {
        var ratingDelay: Int? = null
        setContent(onRatingDelayChange = { ratingDelay = it })

        composeTestRule.onNodeWithText(string(R.string.settings_rating_delay_headline)).performScrollTo().performClick()

        val field = composeTestRule.onNode(hasSetTextAction())
        field.performTextClearance()
        field.performTextInput("61")

        composeTestRule.onNodeWithText(string(R.string.action_ok)).assertIsNotEnabled()
        composeTestRule.onNodeWithText(string(R.string.action_ok)).performClick()

        assertThat(ratingDelay).isNull()
    }

    @Test
    fun `rating delay targets item is hidden while the delay is off`() {
        setContent(ratingDelaySeconds = 0)

        composeTestRule
            .onNodeWithText(string(R.string.settings_rating_delay_targets_headline))
            .assertDoesNotExist()
    }

    @Test
    fun `rating delay targets item appears and disappears with the delay`() {
        val delay = mutableIntStateOf(0)
        setContent(ratingDelayValue = { delay.intValue })
        val headline = string(R.string.settings_rating_delay_targets_headline)

        composeTestRule.runOnIdle { delay.intValue = 1 }
        composeTestRule.onNodeWithText(headline).performScrollTo().assertIsDisplayed()

        composeTestRule.runOnIdle { delay.intValue = 0 }
        composeTestRule.onNodeWithText(headline).assertDoesNotExist()
    }

    @Test
    fun `rating delay targets item sits between the rating delay and the language pair`() {
        setContent(ratingDelaySeconds = 5)

        fun top(resId: Int) = composeTestRule.onNodeWithText(string(resId)).getUnclippedBoundsInRoot().top

        val delayTop = top(R.string.settings_rating_delay_headline)
        val targetsTop = top(R.string.settings_rating_delay_targets_headline)
        assertThat(targetsTop.value).isGreaterThan(delayTop.value)
        assertThat(top(R.string.settings_language_pair_title).value).isGreaterThan(targetsTop.value)
    }

    @Test
    fun `rating delay targets dialog opens with the stored selection`() {
        setContent(ratingDelaySeconds = 5, ratingDelayTargets = RatingDelayTargets(overlay = false, widget = true))

        openRatingDelayTargetsDialog()

        composeTestRule.onNode(targetRow(R.string.settings_rating_delay_targets_overlay)).assertIsOff()
        composeTestRule.onNode(targetRow(R.string.settings_rating_delay_targets_widget)).assertIsOn()
    }

    @Test
    fun `confirming rating delay targets invokes callback and closes dialog`() {
        var saved: RatingDelayTargets? = null
        setContent(ratingDelaySeconds = 5, onRatingDelayTargetsChange = { saved = it })

        openRatingDelayTargetsDialog()
        composeTestRule.onNode(targetRow(R.string.settings_rating_delay_targets_widget)).performClick()
        composeTestRule.onNodeWithText(string(R.string.action_ok)).performClick()

        assertThat(saved).isEqualTo(RatingDelayTargets(overlay = true, widget = false))
        composeTestRule
            .onNodeWithText(string(R.string.settings_rating_delay_targets_title))
            .assertDoesNotExist()
    }

    @Test
    fun `cancelling rating delay targets dialog discards the edit`() {
        var saved: RatingDelayTargets? = null
        setContent(ratingDelaySeconds = 5, onRatingDelayTargetsChange = { saved = it })

        openRatingDelayTargetsDialog()
        composeTestRule.onNode(targetRow(R.string.settings_rating_delay_targets_widget)).performClick()
        composeTestRule.onNodeWithText(string(R.string.action_cancel)).performClick()

        assertThat(saved).isNull()
        openRatingDelayTargetsDialog()
        composeTestRule.onNode(targetRow(R.string.settings_rating_delay_targets_widget)).assertIsOn()
    }

    private fun openRatingDelayTargetsDialog() {
        composeTestRule
            .onNodeWithText(string(R.string.settings_rating_delay_targets_headline))
            .performScrollTo()
            .performClick()
    }

    private fun targetRow(resId: Int) = isToggleable() and hasText(string(resId))

    @Test
    fun `overlay permission click delegates to callback`() {
        var overlayClicks = 0
        setContent(onOverlayClick = { overlayClicks++ })

        composeTestRule.onNodeWithText(string(R.string.settings_overlay_headline)).performScrollTo().performClick()

        assertThat(overlayClicks).isEqualTo(1)
    }

    @Test
    fun `language pair settings item shows configured pair`() {
        setContent(nativeLanguage = Language.ENGLISH, targetLanguage = Language.SPANISH)

        composeTestRule
            .onNodeWithText(string(R.string.settings_language_pair_title))
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithText(
                context.getString(
                    R.string.settings_language_pair_desc,
                    context.getString(R.string.language_name_english),
                    context.getString(R.string.language_name_spanish),
                ),
            ).assertIsDisplayed()
    }

    @Test
    fun `language pair item opens language selection dialog`() {
        setContent()

        composeTestRule
            .onNodeWithText(string(R.string.settings_language_pair_title))
            .performScrollTo()
            .performClick()

        composeTestRule.onNodeWithText(string(R.string.language_selection_dialog_title)).assertIsDisplayed()
    }

    @Test
    fun `confirming language selection dialog invokes callback and closes dialog`() {
        var changedNative: Language? = null
        var changedTarget: Language? = null
        setContent(
            nativeLanguage = Language.ENGLISH,
            targetLanguage = Language.SPANISH,
            onLanguagePairChange = { native, target ->
                changedNative = native
                changedTarget = target
            },
        )

        composeTestRule
            .onNodeWithText(string(R.string.settings_language_pair_title))
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithText(string(R.string.action_continue)).performClick()

        assertThat(changedNative).isEqualTo(Language.ENGLISH)
        assertThat(changedTarget).isEqualTo(Language.SPANISH)
        // dialog dismissed after confirm; ensure primary row still visible
        composeTestRule.onNodeWithText(string(R.string.settings_language_pair_title)).assertIsDisplayed()
    }

    @Test
    fun `cancelling language selection dialog does not invoke callback`() {
        var callbackInvoked = false
        setContent(onLanguagePairChange = { _, _ -> callbackInvoked = true })

        composeTestRule
            .onNodeWithText(string(R.string.settings_language_pair_title))
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithText(string(R.string.action_cancel)).performClick()

        assertThat(callbackInvoked).isFalse()
        composeTestRule.onNodeWithText(string(R.string.settings_language_pair_title)).assertIsDisplayed()
    }

    @Test
    fun `AI prompt titles reflect the configured language pair`() {
        setContent(nativeLanguage = Language.GERMAN, targetLanguage = Language.FRENCH)

        composeTestRule
            .onNodeWithText(context.getString(R.string.settings_openai_prompt_title, "DE", "FR"))
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithText(context.getString(R.string.settings_openai_reverse_prompt_title, "FR", "DE"))
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `AI prompt dialog title matches its translation direction`() {
        setContent(nativeLanguage = Language.GERMAN, targetLanguage = Language.FRENCH)

        composeTestRule
            .onNodeWithText(context.getString(R.string.settings_openai_prompt_title, "FR", "DE"))
            .performScrollTo()
            .performClick()
        composeTestRule
            .onNodeWithText(context.getString(R.string.settings_openai_prompt_dialog_title, "FR", "DE"))
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.action_cancel)).performClick()
    }

    @Test
    fun `AI reverse prompt dialog title matches its translation direction`() {
        setContent(nativeLanguage = Language.GERMAN, targetLanguage = Language.FRENCH)

        composeTestRule
            .onNodeWithText(context.getString(R.string.settings_openai_reverse_prompt_title, "DE", "FR"))
            .performScrollTo()
            .performClick()
        composeTestRule
            .onNodeWithText(context.getString(R.string.settings_openai_reverse_prompt_dialog_title, "DE", "FR"))
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.action_cancel)).performClick()
    }

    @Test
    fun `about us item shows dialog`() {
        setContent()

        composeTestRule.onNodeWithText(string(R.string.settings_about_us_row)).performScrollTo().performClick()

        composeTestRule.onNodeWithText(string(R.string.settings_about_us_privacy)).assertIsDisplayed()

        composeTestRule.onNodeWithText(string(R.string.action_ok)).performClick()
        composeTestRule.onNodeWithText(string(R.string.settings_about_us_row)).assertIsDisplayed()
    }

    @Test
    fun `no dialog is shown initially`() {
        setContent()

        composeTestRule.onNodeWithText(string(R.string.action_cancel)).assertDoesNotExist()
    }

    @Test
    fun `import row is hidden when there are no import options`() {
        setContent(importOptions = emptyList())

        composeTestRule.onNodeWithText(string(R.string.settings_import_row)).assertDoesNotExist()
    }

    @Test
    fun `confirming reviews per day value invokes callback`() {
        var reviewPerDay: Int? = null
        setContent(onReviewPerDayChange = { reviewPerDay = it })

        composeTestRule.onNodeWithText(string(R.string.settings_reviews_per_day_title)).performClick()
        composeTestRule.onNodeWithText(string(R.string.action_ok)).performClick()

        assertThat(reviewPerDay).isEqualTo(50)
        composeTestRule.onNodeWithText(string(R.string.settings_reviews_per_day_title)).assertIsDisplayed()
    }

    @Test
    fun `maximum interval row opens dialog and confirms valid value`() {
        var saved: Int? = null
        setContent(maximumIntervalDays = 365, onMaximumIntervalDaysChange = { saved = it })

        composeTestRule
            .onNodeWithText(string(R.string.settings_maximum_interval_title))
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithText("365").assertIsDisplayed()
        composeTestRule.onNode(hasSetTextAction()).performTextClearance()
        composeTestRule.onNode(hasSetTextAction()).performTextInput("730")
        composeTestRule.onNodeWithText(string(R.string.action_ok)).performClick()

        assertThat(saved).isEqualTo(730)
    }

    @Test
    fun `maximum interval dialog rejects zero and numbers beyond limit`() {
        var saved: Int? = null
        setContent(onMaximumIntervalDaysChange = { saved = it })
        composeTestRule
            .onNodeWithText(string(R.string.settings_maximum_interval_title))
            .performScrollTo()
            .performClick()

        composeTestRule.onNode(hasSetTextAction()).performTextClearance()
        composeTestRule.onNode(hasSetTextAction()).performTextInput("0")
        composeTestRule.onNodeWithText(string(R.string.action_ok)).assertIsNotEnabled()
        composeTestRule.onNode(hasSetTextAction()).performTextClearance()
        composeTestRule.onNode(hasSetTextAction()).performTextInput("36501")
        composeTestRule.onNodeWithText(string(R.string.action_ok)).assertIsNotEnabled()
        composeTestRule.onNode(hasSetTextAction()).performTextClearance()
        composeTestRule.onNodeWithText(string(R.string.action_ok)).assertIsNotEnabled()
        assertThat(saved).isNull()
    }

    @Test
    fun `cards per gate row displays its current value`() {
        setContent(cardsPerGate = 7)

        composeTestRule
            .onNodeWithText(string(R.string.settings_cards_per_gate_headline))
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithText(context.getString(R.string.settings_cards_per_gate_summary, 7))
            .assertIsDisplayed()
    }

    @Test
    fun `background audio pause switch displays state and invokes callback`() {
        var enabled: Boolean? = null
        setContent(pauseBackgroundAudio = true, onPauseBackgroundAudioChange = { enabled = it })

        composeTestRule
            .onNodeWithText(string(R.string.settings_pause_background_audio_headline))
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("pause_background_audio").performClick()

        assertThat(enabled).isFalse()
    }

    @Test
    fun `cards per gate dialog confirms a value and rejects values outside one to one hundred`() {
        var saved: Int? = null
        setContent(onCardsPerGateChange = { saved = it })

        composeTestRule
            .onNodeWithText(string(R.string.settings_cards_per_gate_headline))
            .performScrollTo()
            .performClick()

        val field = composeTestRule.onNode(hasSetTextAction())
        field.performTextClearance()
        field.performTextInput("0")
        composeTestRule.onNodeWithText(string(R.string.action_ok)).assertIsNotEnabled()
        field.performTextClearance()
        field.performTextInput("101")
        composeTestRule.onNodeWithText(string(R.string.action_ok)).assertIsNotEnabled()
        field.performTextClearance()
        composeTestRule.onNodeWithText(string(R.string.action_ok)).assertIsNotEnabled()
        field.performTextInput("cards")
        composeTestRule.onNodeWithText(string(R.string.action_ok)).assertIsNotEnabled()
        field.performTextClearance()
        field.performTextInput("100")
        composeTestRule.onNodeWithText(string(R.string.action_ok)).assertIsEnabled().performClick()

        assertThat(saved).isEqualTo(100)
    }

    @Test
    fun `cooldown dialog validates the live repeat interval and permits equality`() {
        val interval = mutableIntStateOf(5)
        setContent(overlayIntervalValue = { interval.intValue }, gateCooldownMinutes = 2)
        composeTestRule
            .onNodeWithText(
                string(R.string.settings_gate_cooldown_headline),
            ).performScrollTo()
            .performClick()
        val field = composeTestRule.onNode(hasSetTextAction())
        field.performTextClearance()
        field.performTextInput("6")
        composeTestRule
            .onNodeWithText(context.getString(R.string.settings_gate_cooldown_exceeds_repeat, 5))
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.action_ok)).assertIsNotEnabled()

        composeTestRule.runOnIdle { interval.intValue = 6 }
        composeTestRule.onNodeWithText(string(R.string.action_ok)).assertIsEnabled()
        field.assertTextEquals("6")
    }

    @Test
    fun `repeat dialog permits off with positive cooldown and validates its lower bound`() {
        val cooldown = mutableIntStateOf(2)
        setContent(gateCooldownValue = { cooldown.intValue })
        composeTestRule
            .onNodeWithText(
                string(R.string.settings_overlay_interval_headline),
            ).performScrollTo()
            .performClick()
        val field = composeTestRule.onNode(hasSetTextAction())
        field.performTextClearance()
        field.performTextInput("1")
        composeTestRule
            .onNodeWithText(
                context.getString(R.string.settings_gate_repeat_below_cooldown, 2),
            ).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.action_ok)).assertIsNotEnabled()
        field.performTextClearance()
        field.performTextInput("0")
        composeTestRule.onNodeWithText(string(R.string.action_ok)).assertIsEnabled()
        field.performTextClearance()
        field.performTextInput("2")
        composeTestRule.onNodeWithText(string(R.string.action_ok)).assertIsEnabled()
        composeTestRule.runOnIdle { cooldown.intValue = 3 }
        composeTestRule
            .onNodeWithText(
                context.getString(R.string.settings_gate_repeat_below_cooldown, 3),
            ).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.action_ok)).assertIsNotEnabled()
        field.performTextClearance()
        field.performTextInput("2001")
        composeTestRule.onNodeWithText(string(R.string.action_ok)).assertIsNotEnabled()
    }

    @Test
    fun `storage rejection keeps the cooldown entry and displays the stored interval error`() {
        val saveState = mutableStateOf<GateTimingSaveState>(GateTimingSaveState.Idle)
        setContent(
            gateCooldownMinutes = 2,
            gateTimingSaveState = { saveState.value },
            onGateCooldownChange = {
                saveState.value =
                    GateTimingSaveState.Rejected(
                        GateTimingField.COOLDOWN,
                        GateTimingValidationError.CooldownExceedsRepeat(it, 3),
                    )
            },
        )
        composeTestRule
            .onNodeWithText(
                string(R.string.settings_gate_cooldown_headline),
            ).performScrollTo()
            .performClick()
        val field = composeTestRule.onNode(hasSetTextAction())
        field.performTextClearance()
        field.performTextInput("4")
        composeTestRule.onNodeWithText(string(R.string.action_ok)).performClick()

        field.assertTextContains("4")
        composeTestRule
            .onNodeWithText(
                context.getString(R.string.settings_gate_cooldown_exceeds_repeat, 3),
            ).assertIsDisplayed()
    }

    @Test
    fun `timing dialog stays open through saving failure and unrelated success until matching success`() {
        val saveState = mutableStateOf<GateTimingSaveState>(GateTimingSaveState.Idle)
        var value: Int? = null
        setContent(
            gateTimingSaveState = { saveState.value },
            onOverlayIntervalChange = {
                value = it
                saveState.value = GateTimingSaveState.Saving(GateTimingField.REPEAT_INTERVAL)
            },
        )
        composeTestRule
            .onNodeWithText(
                string(R.string.settings_overlay_interval_headline),
            ).performScrollTo()
            .performClick()
        val field = composeTestRule.onNode(hasSetTextAction())
        field.performTextClearance()
        field.performTextInput("8")
        composeTestRule.onNodeWithText(string(R.string.action_ok)).performClick()
        assertThat(value).isEqualTo(8)
        composeTestRule.onNodeWithText(string(R.string.action_ok)).assertIsNotEnabled()
        composeTestRule.onNodeWithText("8").assertIsDisplayed()

        composeTestRule.runOnIdle { saveState.value = GateTimingSaveState.Failed(GateTimingField.REPEAT_INTERVAL) }
        field.assertTextContains("8")
        composeTestRule.onNodeWithText(string(R.string.settings_gate_timing_save_failed)).assertIsDisplayed()
        composeTestRule.runOnIdle { saveState.value = GateTimingSaveState.Saved(GateTimingField.COOLDOWN) }
        field.assertTextContains("8")
        composeTestRule.runOnIdle { saveState.value = GateTimingSaveState.Saved(GateTimingField.REPEAT_INTERVAL) }
        composeTestRule.onNode(hasSetTextAction()).assertDoesNotExist()
    }

    @Test
    fun `confirming overlay interval value invokes callback`() {
        var overlayInterval: Int? = null
        setContent(onOverlayIntervalChange = { overlayInterval = it })

        composeTestRule
            .onNodeWithText(string(R.string.settings_overlay_interval_headline))
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithText(string(R.string.action_ok)).performClick()

        assertThat(overlayInterval).isEqualTo(5)
    }

    @Test
    fun `accessibility permission click delegates to callback`() {
        var a11yClicks = 0
        setContent(onA11yClick = { a11yClicks++ })

        composeTestRule.onNodeWithText(string(R.string.settings_a11y_headline)).performScrollTo().performClick()

        assertThat(a11yClicks).isEqualTo(1)
    }

    @Test
    fun `export click delegates to callback`() {
        var exportClicks = 0
        setContent(onExportClick = { exportClicks++ })

        composeTestRule.onNodeWithText(string(R.string.settings_export_row)).performScrollTo().performClick()

        assertThat(exportClicks).isEqualTo(1)
    }

    @Test
    fun `confirming the openai api key invokes callback`() {
        var apiKey: String? = null
        setContent(onOpenAiApiKeyChange = { apiKey = it })

        composeTestRule
            .onNodeWithText(string(R.string.settings_openai_api_key_title))
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithText(string(R.string.action_ok)).performClick()

        assertThat(apiKey).isEqualTo("")
    }

    @Test
    fun `openai model item shows the current model`() {
        setContent(openAiModel = "custom-model")

        composeTestRule.onNodeWithText("custom-model").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `entering an openai model id invokes callback and closes dialog`() {
        var model: String? = null
        setContent(onOpenAiModelChange = { model = it })

        composeTestRule
            .onNodeWithText(string(R.string.settings_openai_model_title))
            .performScrollTo()
            .performClick()
        composeTestRule.onNode(hasSetTextAction()).assertTextContains("gpt-6-luna")
        composeTestRule.onNode(hasSetTextAction()).performTextClearance()
        composeTestRule.onNode(hasSetTextAction()).performTextInput("custom-model")
        composeTestRule.onNodeWithText(string(R.string.action_ok)).performClick()

        assertThat(model).isEqualTo("custom-model")
        composeTestRule
            .onNodeWithText(string(R.string.settings_openai_model_dialog_title))
            .assertDoesNotExist()
    }

    @Test
    fun `selecting a reasoning effort from the dropdown invokes callback`() {
        var effort: AiReasoningEffort? = null
        setContent(onOpenAiReasoningEffortChange = { effort = it })

        composeTestRule
            .onNodeWithText(string(R.string.settings_openai_reasoning_effort_title))
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithText("high").performClick()

        assertThat(effort).isEqualTo(AiReasoningEffort.HIGH)
        composeTestRule.onNodeWithText("high").assertDoesNotExist()
    }

    @Test
    fun `reasoning effort dropdown offers not sending the parameter`() {
        var effort: AiReasoningEffort? = null
        setContent(onOpenAiReasoningEffortChange = { effort = it })

        composeTestRule
            .onNodeWithText(string(R.string.settings_openai_reasoning_effort_title))
            .performScrollTo()
            .performClick()
        composeTestRule
            .onNodeWithText(string(R.string.settings_openai_reasoning_effort_not_sent))
            .performClick()

        assertThat(effort).isEqualTo(AiReasoningEffort.NOT_SENT)
    }

    @Test
    fun `confirming the openai prompt invokes callback`() {
        var prompt: String? = null
        setContent(onOpenAiPromptChange = { prompt = it })

        composeTestRule
            .onNodeWithText(context.getString(R.string.settings_openai_prompt_title, "RU", "EN"))
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithText(string(R.string.action_ok)).performClick()

        assertThat(prompt).isEqualTo("Prompt")
    }

    @Test
    fun `confirming the openai reverse prompt invokes callback`() {
        var reversePrompt: String? = null
        setContent(onOpenAiReversePromptChange = { reversePrompt = it })

        composeTestRule
            .onNodeWithText(context.getString(R.string.settings_openai_reverse_prompt_title, "EN", "RU"))
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithText(string(R.string.action_ok)).performClick()

        assertThat(reversePrompt).isEqualTo("Reverse prompt")
    }

    @Suppress("LongMethod")
    private fun setContent(
        mixMode: MixMode = MixMode.MIX,
        studyDirectionMode: StudyDirectionMode = StudyDirectionMode.FORWARD,
        newPerDay: Int = 10,
        availableNewCount: Int = 0,
        availableToAddToday: Int = 100,
        reviewPerDay: Int = 50,
        maximumIntervalDays: Int = 365,
        overlayInterval: Int = 5,
        overlayIntervalValue: () -> Int = { overlayInterval },
        gateCooldownMinutes: Int = 0,
        gateCooldownValue: () -> Int = { gateCooldownMinutes },
        gateTimingSaveState: () -> GateTimingSaveState = { GateTimingSaveState.Idle },
        ratingDelaySeconds: Int = 0,
        cardsPerGate: Int = 1,
        ratingDelayTargets: RatingDelayTargets = RatingDelayTargets(),
        ratingDelayValue: () -> Int = { ratingDelaySeconds },
        onRatingDelayTargetsChange: (RatingDelayTargets) -> Unit = {},
        pauseBackgroundAudio: Boolean = true,
        newCardOrder: NewCardOrder = NewCardOrder.SEQUENTIAL,
        openAiApiKey: String? = null,
        openAiModel: String = "gpt-6-luna",
        openAiReasoningEffort: AiReasoningEffort = AiReasoningEffort.LOW,
        openAiPrompt: String = "Prompt",
        openAiReversePrompt: String = "Reverse prompt",
        nativeLanguage: Language = Language.ENGLISH,
        targetLanguage: Language = Language.RUSSIAN,
        overlayGranted: Boolean = false,
        a11yEnabled: Boolean = false,
        onOverlayClick: () -> Unit = {},
        onA11yClick: () -> Unit = {},
        onMixModeChange: (MixMode) -> Unit = {},
        onStudyDirectionModeChange: (StudyDirectionMode) -> Unit = {},
        onNewPerDayDialogOpen: () -> Unit = {},
        onNewPerDayChange: (Int) -> Unit = {},
        onAddCardsForToday: (Int) -> Unit = {},
        onReviewPerDayChange: (Int) -> Unit = {},
        onMaximumIntervalDaysChange: (Int) -> Unit = {},
        onOverlayIntervalChange: (Int) -> Unit = {},
        onGateCooldownChange: (Int) -> Unit = {},
        onRatingDelayChange: (Int) -> Unit = {},
        onCardsPerGateChange: (Int) -> Unit = {},
        onPauseBackgroundAudioChange: (Boolean) -> Unit = {},
        onNewCardOrderChange: (NewCardOrder) -> Unit = {},
        onOpenAiApiKeyChange: (String) -> Unit = {},
        onOpenAiModelChange: (String) -> Unit = {},
        onOpenAiReasoningEffortChange: (AiReasoningEffort) -> Unit = {},
        onOpenAiPromptChange: (String) -> Unit = {},
        onOpenAiReversePromptChange: (String) -> Unit = {},
        onLanguagePairChange: (Language, Language) -> Unit = { _, _ -> },
        onExportClick: () -> Unit = {},
        onAddWidgetClick: (() -> Unit)? = null,
        importOptions: List<VocabularyImportOption> = listOf(defaultImportOption),
        onImportOptionSelect: (VocabularyImportOption) -> Unit = {},
    ) {
        composeTestRule.setContent {
            MyApplicationTheme {
                SettingsContent(
                    overlayGranted = overlayGranted,
                    a11yEnabled = a11yEnabled,
                    studySettings =
                        StudySettings(
                            mixMode = mixMode,
                            studyDirectionMode = studyDirectionMode,
                            newPerDay = newPerDay,
                            availableNewCount = availableNewCount,
                            availableToAddToday = availableToAddToday,
                            reviewPerDay = reviewPerDay,
                            maximumIntervalDays = maximumIntervalDays,
                            overlayInterval = overlayIntervalValue(),
                            gateCooldownMinutes = gateCooldownValue(),
                            gateTimingSaveState = gateTimingSaveState(),
                            ratingDelaySeconds = ratingDelayValue(),
                            ratingDelayTargets = ratingDelayTargets,
                            cardsPerGate = cardsPerGate,
                            pauseBackgroundAudio = pauseBackgroundAudio,
                            newCardOrder = newCardOrder,
                        ),
                    studyCallbacks =
                        StudySettingsCallbacks(
                            onMixModeChange = onMixModeChange,
                            onStudyDirectionModeChange = onStudyDirectionModeChange,
                            onNewPerDayDialogOpen = onNewPerDayDialogOpen,
                            onNewPerDayChange = onNewPerDayChange,
                            onAddCardsForToday = onAddCardsForToday,
                            onReviewPerDayChange = onReviewPerDayChange,
                            onMaximumIntervalDaysChange = onMaximumIntervalDaysChange,
                            onOverlayIntervalChange = onOverlayIntervalChange,
                            onGateCooldownChange = onGateCooldownChange,
                            onRatingDelayChange = onRatingDelayChange,
                            onCardsPerGateChange = onCardsPerGateChange,
                            onPauseBackgroundAudioChange = onPauseBackgroundAudioChange,
                            onNewCardOrderChange = onNewCardOrderChange,
                            onRatingDelayTargetsChange = onRatingDelayTargetsChange,
                        ),
                    aiSettings =
                        AiSettings(
                            openAiApiKey = openAiApiKey,
                            openAiModel = openAiModel,
                            openAiReasoningEffort = openAiReasoningEffort,
                            openAiPrompt = openAiPrompt,
                            openAiReversePrompt = openAiReversePrompt,
                            nativeLanguage = nativeLanguage,
                            targetLanguage = targetLanguage,
                        ),
                    aiCallbacks =
                        AiSettingsCallbacks(
                            onOpenAiApiKeyChange = onOpenAiApiKeyChange,
                            onOpenAiModelChange = onOpenAiModelChange,
                            onOpenAiReasoningEffortChange = onOpenAiReasoningEffortChange,
                            onOpenAiPromptChange = onOpenAiPromptChange,
                            onOpenAiReversePromptChange = onOpenAiReversePromptChange,
                            onLanguagePairChange = onLanguagePairChange,
                        ),
                    onOverlayClick = onOverlayClick,
                    onA11yClick = onA11yClick,
                    onExportClick = onExportClick,
                    onAddWidgetClick = onAddWidgetClick,
                    importOptions = importOptions.toImmutableList(),
                    onImportOptionSelect = onImportOptionSelect,
                )
            }
        }
    }

    private fun string(resId: Int): String = context.getString(resId)
}
