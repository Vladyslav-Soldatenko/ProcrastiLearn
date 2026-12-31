package com.procrastilearn.app.e2e.widget

import android.content.Context
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.procrastilearn.app.MainActivity
import com.procrastilearn.app.R
import com.procrastilearn.app.data.local.entity.VocabularyEntity
import com.procrastilearn.app.domain.model.MixMode
import com.procrastilearn.app.domain.model.NewCardOrder
import com.procrastilearn.app.domain.model.RatingDelayTargets
import com.procrastilearn.app.domain.model.StudyDirectionMode
import com.procrastilearn.app.e2e.E2E_DEFAULT_NEW_CARDS_PER_DAY
import com.procrastilearn.app.e2e.E2E_TIMEOUT_MS
import com.procrastilearn.app.e2e.dismissOnboardingIfPresent
import com.procrastilearn.app.e2e.navigateTo
import com.procrastilearn.app.e2e.preferencesEntryPoint
import com.procrastilearn.app.e2e.resetE2eDatabase
import com.procrastilearn.app.e2e.seedWord
import com.procrastilearn.app.e2e.setNewCardsPerDay
import com.procrastilearn.app.e2e.setStudyDirectionMode
import com.procrastilearn.app.e2e.string
import com.procrastilearn.app.e2e.vocabularyById
import com.procrastilearn.app.e2e.vocabularyByWord
import com.procrastilearn.app.e2e.waitUntilNodeExists
import com.procrastilearn.app.service.ServiceEntryPoint
import dagger.hilt.android.EntryPointAccessors
import io.github.openspacedrepetition.Rating
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StudyWidgetE2eTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun setUp() {
        resetState()
    }

    @After
    fun tearDown() {
        resetState()
    }

    @Test
    fun aWordAddedInTheAppCanBeRevealedAndRatedOnTheWidget() {
        addWordInApp("Haus", "house")
        context.seedWord("Baum", "tree")

        HostedStudyWidget(context).use { widget ->
            widget.awaitText("Haus")
            widget.awaitNoText("house")

            widget.click(context.string(R.string.learning_show_translation))
            widget.awaitText("house")

            widget.click(context.string(R.string.rating_good))
            widget.awaitText("Baum")
            widget.awaitNoText("tree")
        }

        val rated = checkNotNull(context.vocabularyByWord("Haus"))
        assertEquals(1, rated.correctCount)
        assertTrue(rated.fsrsDueAt > System.currentTimeMillis())
    }

    @Test
    fun aCardReviewedElsewhereIsReplaced() {
        val first = context.seedWord("Haus", "house")
        context.seedWord("Baum", "tree")

        HostedStudyWidget(context).use { widget ->
            widget.awaitText("Haus")

            runBlocking {
                EntryPointAccessors
                    .fromApplication(context, ServiceEntryPoint::class.java)
                    .vocabularyRepository()
                    .reviewVocabularyItem(first, Rating.GOOD)
            }

            widget.awaitText("Baum")
        }

        assertEquals(1, context.vocabularyById(first)?.correctCount)
    }

    @Test
    fun anEmptyWidgetPicksUpANewWord() {
        HostedStudyWidget(context).use { widget ->
            widget.awaitText(context.string(R.string.widget_nothing_to_review))

            context.seedWord("Haus", "house")

            widget.awaitText("Haus")
        }
    }

    @Test
    fun theDailyNewCardLimitAppliesToTheWidget() {
        context.setNewCardsPerDay(1)
        context.seedWord("Haus", "house")
        val second: Long = context.seedWord("Baum", "tree")

        HostedStudyWidget(context).use { widget ->
            widget.click(context.string(R.string.learning_show_translation))
            widget.click(context.string(R.string.rating_easy))

            widget.awaitText(context.string(R.string.widget_nothing_to_review))
        }

        val untouched: VocabularyEntity? = context.vocabularyById(second)
        assertEquals(0L, untouched?.fsrsDueAt)
    }

    @Test
    fun aRevealedTranslationStaysAndCanBeRatedAfterTheRenderingSessionHasEnded() {
        val id = context.seedWord("Haus", "house")

        HostedStudyWidget(context).use { widget ->
            widget.click(context.string(R.string.learning_show_translation))
            widget.awaitText("house")

            Thread.sleep(LONGER_THAN_A_GLANCE_SESSION_MS)

            widget.awaitText("house")
            widget.click(context.string(R.string.rating_good))
            widget.awaitText(context.string(R.string.widget_nothing_to_review))
        }

        assertEquals(1, context.vocabularyById(id)?.correctCount)
    }

    @Test
    fun theRatingDelayAppliesToTheWidgetUntilTheWidgetIsRemovedFromIt() {
        setRatingDelay(LONG_RATING_DELAY_SECONDS)
        val id = context.seedWord("Haus", "house")
        context.seedWord("Baum", "tree")

        HostedStudyWidget(context).use { widget ->
            widget.click(context.string(R.string.learning_show_translation))
            widget.awaitText("house")
            widget.click(context.string(R.string.rating_good))
            Thread.sleep(IGNORED_TAP_SETTLE_MS)

            widget.awaitText("house")
            assertEquals(0, context.vocabularyById(id)?.correctCount)

            setRatingDelayTargets(RatingDelayTargets(widget = false))
            widget.click(context.string(R.string.rating_good))
            widget.awaitText("Baum")
        }

        assertEquals(1, context.vocabularyById(id)?.correctCount)
    }

    @Test
    fun aWidgetRemovedFromTheDelayInSettingsIsRatedImmediately() {
        composeTestRule.dismissOnboardingIfPresent(context)
        composeTestRule.navigateTo(context, R.string.nav_settings)
        composeTestRule
            .onNodeWithText(context.string(R.string.settings_rating_delay_headline))
            .performScrollTo()
            .performClick()
        composeTestRule.onNode(hasSetTextAction()).performTextReplacement(LONG_RATING_DELAY_SECONDS.toString())
        composeTestRule.onNodeWithText(context.string(R.string.action_ok)).performClick()
        val targetsHeadline = hasText(context.string(R.string.settings_rating_delay_targets_headline))
        composeTestRule.waitUntilNodeExists(targetsHeadline, E2E_TIMEOUT_MS)
        composeTestRule.onNode(targetsHeadline).performScrollTo().performClick()
        composeTestRule
            .onNode(isToggleable() and hasText(context.string(R.string.settings_rating_delay_targets_widget)))
            .performClick()
        composeTestRule.onNodeWithText(context.string(R.string.action_ok)).performClick()
        composeTestRule.waitUntilNodeExists(
            hasText(context.string(R.string.settings_rating_delay_targets_overlay_only)),
            E2E_TIMEOUT_MS,
        )
        val id = context.seedWord("Haus", "house")
        context.seedWord("Baum", "tree")

        HostedStudyWidget(context).use { widget ->
            widget.click(context.string(R.string.learning_show_translation))
            widget.awaitText("house")
            widget.click(context.string(R.string.rating_good))
            widget.awaitText("Baum")
        }

        assertEquals(1, context.vocabularyById(id)?.correctCount)
    }

    private fun setRatingDelay(seconds: Int) {
        runBlocking { context.preferencesEntryPoint().dayCountersStore().setRatingDelaySeconds(seconds) }
    }

    private fun setRatingDelayTargets(targets: RatingDelayTargets) {
        runBlocking { context.preferencesEntryPoint().dayCountersStore().setRatingDelayTargets(targets) }
    }

    private fun addWordInApp(
        word: String,
        translation: String,
    ) {
        composeTestRule.dismissOnboardingIfPresent(context)
        composeTestRule.navigateTo(context, R.string.nav_add_word)
        composeTestRule
            .onNode(hasSetTextAction() and hasText(context.string(R.string.add_word_label_word)))
            .performTextInput(word)
        composeTestRule
            .onNode(hasSetTextAction() and hasText(context.string(R.string.add_word_label_translation)))
            .performTextInput(translation)
        composeTestRule
            .onNodeWithText(context.string(R.string.action_add))
            .performScrollTo()
            .performClick()
        composeTestRule.waitUntilNodeExists(
            hasText(context.string(R.string.add_word_success_added)),
            E2E_TIMEOUT_MS,
        )
    }

    private fun resetState() {
        context.resetE2eDatabase()
        context.setNewCardsPerDay(E2E_DEFAULT_NEW_CARDS_PER_DAY)
        context.setStudyDirectionMode(StudyDirectionMode.BIDIRECTIONAL)
        runBlocking {
            context.preferencesEntryPoint().dayCountersStore().run {
                setRatingDelaySeconds(0)
                setRatingDelayTargets(RatingDelayTargets())
                setReviewPerDay(DEFAULT_REVIEWS_PER_DAY)
                setMixMode(MixMode.MIX)
                setNewCardOrder(NewCardOrder.SEQUENTIAL)
            }
        }
    }

    private companion object {
        const val LONGER_THAN_A_GLANCE_SESSION_MS = 70_000L
        const val DEFAULT_REVIEWS_PER_DAY = 99
        const val LONG_RATING_DELAY_SECONDS = 60
        const val IGNORED_TAP_SETTLE_MS = 3_000L
    }
}
