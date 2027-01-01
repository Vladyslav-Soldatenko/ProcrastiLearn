package com.procrastilearn.app.e2e

import android.content.Context
import android.view.WindowManager
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.procrastilearn.app.MainActivity
import com.procrastilearn.app.R
import com.procrastilearn.app.domain.model.StudyDirectionMode
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DojoDueCardE2eTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private lateinit var targetContext: Context

    private val answerScrollArea = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)

    @Before
    fun beforeEach() {
        targetContext = InstrumentationRegistry.getInstrumentation().targetContext
        targetContext.resetE2eDatabase()
        targetContext.setNewCardsPerDay(E2E_DEFAULT_NEW_CARDS_PER_DAY)
        targetContext.setStudyDirectionMode(StudyDirectionMode.BIDIRECTIONAL)
        composeTestRule.activityRule.scenario.onActivity { activity ->
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        composeTestRule.dismissOnboardingIfPresent(targetContext)
    }

    @After
    fun afterEach() {
        targetContext.resetE2eDatabase()
        targetContext.resetDailyCounters()
    }

    @Test
    fun revealedAnswerAndScrollPositionSurviveAnotherCardBecomingDue() {
        openDojoAndFailFirstCard()
        tap(R.string.learning_show_translation)
        composeTestRule.onNode(answerScrollArea).performTouchInput { swipeUp() }
        composeTestRule.waitForIdle()
        val scrollOffset = answerScrollOffset()
        assertTrue("The answer did not scroll", scrollOffset > 0f)

        waitUntilFailedCardIsDue()

        composeTestRule.onNodeWithText(SECOND_WORD).assertIsDisplayed()
        composeTestRule.onNodeWithText(targetContext.string(R.string.rating_good)).assertIsDisplayed()
        assertEquals(scrollOffset, answerScrollOffset(), 0f)
    }

    @Test
    fun unrevealedCardIsNotSwappedWhenAnotherCardBecomesDue() {
        openDojoAndFailFirstCard()

        waitUntilFailedCardIsDue()

        composeTestRule.onNodeWithText(SECOND_WORD).assertIsDisplayed()
        composeTestRule.onNodeWithText(targetContext.string(R.string.learning_show_translation)).assertIsDisplayed()
    }

    private fun openDojoAndFailFirstCard() {
        listOf(FIRST_WORD, SECOND_WORD, THIRD_WORD).forEach { word ->
            targetContext.seedWord(word, longTranslationOf(word))
        }
        composeTestRule.navigateTo(targetContext, R.string.nav_dojo)
        composeTestRule.waitUntilNodeExists(hasText(FIRST_WORD), E2E_TIMEOUT_MS)
        tap(R.string.learning_show_translation)
        tap(R.string.rating_again)
        composeTestRule.waitUntilNodeExists(hasText(SECOND_WORD), E2E_TIMEOUT_MS)
        letCardSettle()
    }

    private fun waitUntilFailedCardIsDue() {
        composeTestRule.onNode(hasText(ONE_REVIEW_DUE), useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.waitUntilNodeExists(hasText(ONE_REVIEW_DUE), DUE_TIMEOUT_MS)
        letCardSettle()
    }

    // The card may still change after a new word or count first shows: a rating loads the next card more than
    // once, and the header and the card watch the clock separately.
    private fun letCardSettle() {
        Thread.sleep(CARD_SETTLE_MS)
        composeTestRule.waitForIdle()
    }

    private fun tap(resId: Int) {
        composeTestRule.onNodeWithText(targetContext.string(resId)).performClick()
        composeTestRule.waitForIdle()
    }

    private fun answerScrollOffset(): Float =
        composeTestRule
            .onNode(answerScrollArea)
            .fetchSemanticsNode()
            .config[SemanticsProperties.VerticalScrollAxisRange]
            .value()

    private fun longTranslationOf(word: String): String =
        (1..ANSWER_LINES).joinToString("\n") { line -> "$word meaning $line" }

    private companion object {
        const val FIRST_WORD = "flumoxint"
        const val SECOND_WORD = "vintlorae"
        const val THIRD_WORD = "quorvanel"
        const val ONE_REVIEW_DUE = "1"
        const val ANSWER_LINES = 60
        const val CARD_SETTLE_MS = 3_000L

        // A card failed with "Again" is due after 1 minute, and Dojo re-checks the clock every 30 seconds.
        const val DUE_TIMEOUT_MS = 150_000L
    }
}
