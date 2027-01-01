package com.procrastilearn.app.ui.dojo

import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.procrastilearn.app.R
import com.procrastilearn.app.data.time.TimeTicker
import com.procrastilearn.app.domain.model.MixMode
import com.procrastilearn.app.domain.model.NewCardOrder
import com.procrastilearn.app.domain.model.StudyDirection
import com.procrastilearn.app.domain.model.StudyDirectionMode
import com.procrastilearn.app.domain.usecase.GetNextVocabularyItemUseCase
import com.procrastilearn.app.domain.usecase.SaveDifficultyRatingUseCase
import com.procrastilearn.app.domain.usecase.UndoLastRatingUseCase
import com.procrastilearn.app.testing.ComponentActivityRegistrationRule
import com.procrastilearn.app.testing.WidgetTestEnvironment
import io.github.openspacedrepetition.Rating
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TemporaryFolder
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
@OptIn(ExperimentalTestApi::class)
class DojoCardRetentionTest {
    private val composeTestRule = createComposeRule()
    private val temporaryFolder = TemporaryFolder()

    @get:Rule
    val rules: TestRule =
        RuleChain
            .outerRule(temporaryFolder)
            .around(ComponentActivityRegistrationRule())
            .around(composeTestRule)

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val ticks = MutableStateFlow(System.currentTimeMillis())
    private val ticker =
        object : TimeTicker {
            override fun nowTicks() = ticks

            override fun now() = System.currentTimeMillis()
        }
    private val viewModelStore = ViewModelStore()
    private val answerScrollArea = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)

    private lateinit var env: WidgetTestEnvironment

    @Before
    fun setUp() {
        env = WidgetTestEnvironment(temporaryFolder.root)
        runBlocking {
            env.startToday()
            env.counters.setNewPerDay(15)
            env.counters.setReviewPerDay(99)
            env.counters.setMixMode(MixMode.MIX)
            env.counters.setNewCardOrder(NewCardOrder.SEQUENTIAL)
            env.counters.setStudyDirectionMode(StudyDirectionMode.BIDIRECTIONAL)
            listOf(FIRST_WORD, SECOND_WORD, THIRD_WORD).forEach { word ->
                env.addNewCard(word, longTranslationOf(word))
            }
        }
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        env.close()
    }

    @Test
    fun `revealed answer and scroll position survive another card becoming due`() {
        openDojoAndFailFirstCard()
        tap(R.string.learning_show_translation)
        composeTestRule.onNode(answerScrollArea).performTouchInput { swipeUp() }
        composeTestRule.waitForIdle()
        val scrollOffset = answerScrollOffset()
        assertThat(scrollOffset).isGreaterThan(0f)

        makeFailedCardDue()

        composeTestRule.onNodeWithText(SECOND_WORD).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.rating_good)).assertIsDisplayed()
        assertThat(answerScrollOffset()).isEqualTo(scrollOffset)
    }

    @Test
    fun `unrevealed card is not swapped when another card becomes due`() {
        openDojoAndFailFirstCard()

        makeFailedCardDue()

        composeTestRule.onNodeWithText(SECOND_WORD).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.learning_show_translation)).assertIsDisplayed()
    }

    @Test
    fun `a card rated elsewhere is replaced`() {
        openDojoAndFailFirstCard()
        tap(R.string.learning_show_translation)

        runBlocking {
            val shown = checkNotNull(env.database.vocabularyDao().getVocabularyByWord(SECOND_WORD))
            env.repository.reviewVocabularyItem(shown.id, Rating.GOOD, StudyDirection.FORWARD)
        }

        composeTestRule.waitUntilAtLeastOneExists(hasText(THIRD_WORD), TIMEOUT_MS)
        composeTestRule.onNodeWithText(context.getString(R.string.learning_show_translation)).assertIsDisplayed()
    }

    private fun openDojoAndFailFirstCard() {
        val factory =
            viewModelFactory {
                initializer {
                    DojoViewModel(
                        GetNextVocabularyItemUseCase(env.repository),
                        SaveDifficultyRatingUseCase(env.repository),
                        env.counters,
                        UndoLastRatingUseCase(env.repository),
                        DojoCountersSource(env.database.vocabularyStatsDao(), env.counters, ticker),
                        env.repository,
                    )
                }
            }
        val viewModel = ViewModelProvider.create(viewModelStore, factory)[DojoViewModel::class]
        composeTestRule.setContent { DojoScreen(viewModel) }

        composeTestRule.waitUntilAtLeastOneExists(hasText(FIRST_WORD), TIMEOUT_MS)
        tap(R.string.learning_show_translation)
        tap(R.string.rating_again)
        composeTestRule.waitUntilAtLeastOneExists(hasText(SECOND_WORD), TIMEOUT_MS)
        letCardSettle()
    }

    private fun makeFailedCardDue() {
        runBlocking {
            val dao = env.database.vocabularyDao()
            val failed = checkNotNull(dao.getVocabularyByWord(FIRST_WORD))
            dao.updateVocabulary(failed.copy(fsrsDueAt = System.currentTimeMillis()))
        }
        ticks.value = System.currentTimeMillis()
        composeTestRule.waitUntilAtLeastOneExists(hasText(ONE_REVIEW_DUE), TIMEOUT_MS)
        letCardSettle()
    }

    private fun letCardSettle() {
        repeat(SETTLE_ROUNDS) {
            composeTestRule.waitForIdle()
            Thread.sleep(SETTLE_STEP_MS)
        }
    }

    private fun tap(resId: Int) {
        composeTestRule.onNodeWithText(context.getString(resId)).performClick()
        composeTestRule.waitForIdle()
    }

    private fun answerScrollOffset(): Float =
        composeTestRule
            .onNode(answerScrollArea)
            .fetchSemanticsNode()
            .config[SemanticsProperties.VerticalScrollAxisRange]
            .value()

    private fun longTranslationOf(word: String): String = (1..60).joinToString("\n") { "$word meaning $it" }

    private companion object {
        const val FIRST_WORD = "flumoxint"
        const val SECOND_WORD = "vintlorae"
        const val THIRD_WORD = "quorvanel"
        const val ONE_REVIEW_DUE = "1"
        const val TIMEOUT_MS = 10_000L
        const val SETTLE_ROUNDS = 20
        const val SETTLE_STEP_MS = 50L
    }
}
