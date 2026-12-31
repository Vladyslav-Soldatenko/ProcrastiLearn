package com.procrastilearn.app.overlay

import com.google.common.truth.Truth.assertThat
import com.procrastilearn.app.data.local.prefs.DayCountersStore
import com.procrastilearn.app.domain.model.LearningPreferencesConfig
import com.procrastilearn.app.domain.model.RatingDelayTargets
import com.procrastilearn.app.domain.model.VocabularyItem
import com.procrastilearn.app.domain.usecase.GetNextVocabularyItemUseCase
import com.procrastilearn.app.domain.usecase.SaveDifficultyRatingUseCase
import com.procrastilearn.app.utils.MainDispatcherRule
import io.github.openspacedrepetition.Rating
import io.mockk.clearAllMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OverlayViewModelRatingDelayTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var getNextVocabularyItem: GetNextVocabularyItemUseCase
    private lateinit var saveDifficultyRating: SaveDifficultyRatingUseCase
    private lateinit var dayCountersStore: DayCountersStore
    private lateinit var policyFlow: MutableStateFlow<LearningPreferencesConfig>

    @Before
    fun setUp() {
        getNextVocabularyItem = mockk()
        saveDifficultyRating = mockk()
        dayCountersStore = mockk()
        policyFlow = MutableStateFlow(LearningPreferencesConfig(ratingDelaySeconds = 0))
        every { dayCountersStore.readPolicy() } returns policyFlow
    }

    @After
    fun tearDown() {
        clearAllMocks()
    }

    private fun buildViewModel(): OverlayViewModel =
        OverlayViewModel(getNextVocabularyItem, saveDifficultyRating, dayCountersStore)

    @Test
    fun `onOverlayOpened loads the configured rating delay even when the word was already seeded`() =
        runTest(mainDispatcherRule.testDispatcher) {
            policyFlow.value = LearningPreferencesConfig(ratingDelaySeconds = 7)
            val item = VocabularyItem(id = 9, word = "Buch", translation = "book", isNew = false)

            val viewModel = buildViewModel()
            viewModel.seedInitialWord(item)

            viewModel.onOverlayOpened()
            advanceUntilIdle()

            assertThat(viewModel.uiState.value.ratingDelaySeconds).isEqualTo(7)
            coVerify(exactly = 0) { getNextVocabularyItem.invoke() }
        }

    @Test
    fun `zero rating delay leaves rating unlocked immediately on reveal`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val item = VocabularyItem(id = 1, word = "eins", translation = "one", isNew = false)
            coEvery { getNextVocabularyItem.invoke() } returns Result.success(item)
            coEvery { saveDifficultyRating.invoke(any(), any(), any()) } returns Result.success(Unit)

            val viewModel = buildViewModel()
            viewModel.onOverlayOpened()
            advanceUntilIdle()

            viewModel.onToggleShowAnswer()

            assertThat(viewModel.uiState.value.ratingLockSecondsRemaining).isEqualTo(0)

            viewModel.onDifficultySelected(Rating.GOOD)
            advanceUntilIdle()

            assertThat(viewModel.uiState.value.unlocked).isTrue()
            coVerify(exactly = 1) { saveDifficultyRating.invoke(item.id, Rating.GOOD, item.direction) }
        }

    @Test
    fun `revealing with a configured delay locks rating synchronously before any time passes`() =
        runTest(mainDispatcherRule.testDispatcher) {
            policyFlow.value = LearningPreferencesConfig(ratingDelaySeconds = 5)
            val item = VocabularyItem(id = 2, word = "zwei", translation = "two", isNew = false)
            coEvery { getNextVocabularyItem.invoke() } returns Result.success(item)

            val viewModel = buildViewModel()
            viewModel.onOverlayOpened()
            advanceUntilIdle()

            viewModel.onToggleShowAnswer()

            assertThat(viewModel.uiState.value.ratingLockSecondsRemaining).isEqualTo(5)
        }

    @Test
    fun `countdown ticks down to zero one second at a time`() =
        runTest(mainDispatcherRule.testDispatcher) {
            policyFlow.value = LearningPreferencesConfig(ratingDelaySeconds = 3)
            val item = VocabularyItem(id = 3, word = "drei", translation = "three", isNew = false)
            coEvery { getNextVocabularyItem.invoke() } returns Result.success(item)

            val viewModel = buildViewModel()
            viewModel.onOverlayOpened()
            advanceUntilIdle()
            viewModel.onToggleShowAnswer()

            assertThat(viewModel.uiState.value.ratingLockSecondsRemaining).isEqualTo(3)

            advanceTimeBy(1_000)
            runCurrent()
            assertThat(viewModel.uiState.value.ratingLockSecondsRemaining).isEqualTo(2)

            advanceTimeBy(1_000)
            runCurrent()
            assertThat(viewModel.uiState.value.ratingLockSecondsRemaining).isEqualTo(1)

            advanceTimeBy(1_000)
            runCurrent()
            assertThat(viewModel.uiState.value.ratingLockSecondsRemaining).isEqualTo(0)
        }

    @Test
    fun `countdown never goes negative once it reaches zero`() =
        runTest(mainDispatcherRule.testDispatcher) {
            policyFlow.value = LearningPreferencesConfig(ratingDelaySeconds = 1)
            val item = VocabularyItem(id = 4, word = "vier", translation = "four", isNew = false)
            coEvery { getNextVocabularyItem.invoke() } returns Result.success(item)

            val viewModel = buildViewModel()
            viewModel.onOverlayOpened()
            advanceUntilIdle()
            viewModel.onToggleShowAnswer()

            advanceTimeBy(10_000)
            advanceUntilIdle()

            assertThat(viewModel.uiState.value.ratingLockSecondsRemaining).isEqualTo(0)
        }

    @Test
    fun `rating while locked does not save or unlock`() =
        runTest(mainDispatcherRule.testDispatcher) {
            policyFlow.value = LearningPreferencesConfig(ratingDelaySeconds = 5)
            val item = VocabularyItem(id = 5, word = "fünf", translation = "five", isNew = false)
            coEvery { getNextVocabularyItem.invoke() } returns Result.success(item)

            val viewModel = buildViewModel()
            viewModel.onOverlayOpened()
            advanceUntilIdle()
            viewModel.onToggleShowAnswer()

            viewModel.onDifficultySelected(Rating.EASY)

            val state = viewModel.uiState.value
            assertThat(state.unlocked).isFalse()
            assertThat(state.ratingLockSecondsRemaining).isEqualTo(5)
            coVerify(exactly = 0) { saveDifficultyRating.invoke(any(), any(), any()) }
        }

    @Test
    fun `rating after the countdown expires saves and unlocks normally`() =
        runTest(mainDispatcherRule.testDispatcher) {
            policyFlow.value = LearningPreferencesConfig(ratingDelaySeconds = 2)
            val item = VocabularyItem(id = 6, word = "sechs", translation = "six", isNew = false)
            coEvery { getNextVocabularyItem.invoke() } returns Result.success(item)
            coEvery { saveDifficultyRating.invoke(any(), any(), any()) } returns Result.success(Unit)

            val viewModel = buildViewModel()
            viewModel.onOverlayOpened()
            advanceUntilIdle()
            viewModel.onToggleShowAnswer()

            advanceTimeBy(2_000)
            advanceUntilIdle()
            assertThat(viewModel.uiState.value.ratingLockSecondsRemaining).isEqualTo(0)

            viewModel.onDifficultySelected(Rating.GOOD)
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertThat(state.unlocked).isTrue()
            coVerify(exactly = 1) { saveDifficultyRating.invoke(item.id, Rating.GOOD, item.direction) }
        }

    @Test
    fun `un-revealing cancels the countdown and resets remaining to zero`() =
        runTest(mainDispatcherRule.testDispatcher) {
            policyFlow.value = LearningPreferencesConfig(ratingDelaySeconds = 10)
            val item = VocabularyItem(id = 7, word = "sieben", translation = "seven", isNew = false)
            coEvery { getNextVocabularyItem.invoke() } returns Result.success(item)

            val viewModel = buildViewModel()
            viewModel.onOverlayOpened()
            advanceUntilIdle()
            viewModel.onToggleShowAnswer()
            advanceTimeBy(3_000)
            runCurrent()
            assertThat(viewModel.uiState.value.ratingLockSecondsRemaining).isEqualTo(7)

            viewModel.onToggleShowAnswer()

            assertThat(viewModel.uiState.value.showAnswer).isFalse()
            assertThat(viewModel.uiState.value.ratingLockSecondsRemaining).isEqualTo(0)

            advanceTimeBy(5_000)
            advanceUntilIdle()
            assertThat(viewModel.uiState.value.ratingLockSecondsRemaining).isEqualTo(0)
        }

    @Test
    fun `re-revealing restarts the full countdown from the configured value`() =
        runTest(mainDispatcherRule.testDispatcher) {
            policyFlow.value = LearningPreferencesConfig(ratingDelaySeconds = 4)
            val item = VocabularyItem(id = 8, word = "acht", translation = "eight", isNew = false)
            coEvery { getNextVocabularyItem.invoke() } returns Result.success(item)

            val viewModel = buildViewModel()
            viewModel.onOverlayOpened()
            advanceUntilIdle()

            viewModel.onToggleShowAnswer()
            advanceTimeBy(3_000)
            runCurrent()
            assertThat(viewModel.uiState.value.ratingLockSecondsRemaining).isEqualTo(1)

            viewModel.onToggleShowAnswer()
            viewModel.onToggleShowAnswer()

            assertThat(viewModel.uiState.value.ratingLockSecondsRemaining).isEqualTo(4)
        }

    @Test
    fun `a failing policy read fails open with no delay`() =
        runTest(mainDispatcherRule.testDispatcher) {
            every { dayCountersStore.readPolicy() } returns flow { throw IllegalStateException("boom") }
            val item = VocabularyItem(id = 10, word = "neun", translation = "nine", isNew = false)
            coEvery { getNextVocabularyItem.invoke() } returns Result.success(item)

            val viewModel = buildViewModel()
            viewModel.onOverlayOpened()
            advanceUntilIdle()

            assertThat(viewModel.uiState.value.ratingDelaySeconds).isEqualTo(0)

            viewModel.onToggleShowAnswer()
            assertThat(viewModel.uiState.value.ratingLockSecondsRemaining).isEqualTo(0)
        }

    @Test
    fun `the delay is skipped when it does not apply to the overlay`() =
        runTest(mainDispatcherRule.testDispatcher) {
            policyFlow.value =
                LearningPreferencesConfig(
                    ratingDelaySeconds = 5,
                    ratingDelayTargets = RatingDelayTargets(overlay = false, widget = true),
                )
            val item = VocabularyItem(id = 11, word = "elf", translation = "eleven", isNew = false)
            coEvery { getNextVocabularyItem.invoke() } returns Result.success(item)
            coEvery { saveDifficultyRating.invoke(any(), any(), any()) } returns Result.success(Unit)

            val viewModel = buildViewModel()
            viewModel.onOverlayOpened()
            advanceUntilIdle()
            viewModel.onToggleShowAnswer()

            assertThat(viewModel.uiState.value.ratingLockSecondsRemaining).isEqualTo(0)

            viewModel.onDifficultySelected(Rating.GOOD)
            advanceUntilIdle()

            coVerify(exactly = 1) { saveDifficultyRating.invoke(item.id, Rating.GOOD, item.direction) }
        }

    @Test
    fun `an overlay only delay still locks the overlay`() =
        runTest(mainDispatcherRule.testDispatcher) {
            policyFlow.value =
                LearningPreferencesConfig(
                    ratingDelaySeconds = 5,
                    ratingDelayTargets = RatingDelayTargets(overlay = true, widget = false),
                )
            val item = VocabularyItem(id = 12, word = "zwölf", translation = "twelve", isNew = false)
            coEvery { getNextVocabularyItem.invoke() } returns Result.success(item)

            val viewModel = buildViewModel()
            viewModel.onOverlayOpened()
            advanceUntilIdle()
            viewModel.onToggleShowAnswer()

            assertThat(viewModel.uiState.value.ratingLockSecondsRemaining).isEqualTo(5)
        }

    @Test
    fun `a target change takes effect the next time the overlay opens`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val delayed = LearningPreferencesConfig(ratingDelaySeconds = 5)
            policyFlow.value = delayed
            val item = VocabularyItem(id = 13, word = "dreizehn", translation = "thirteen", isNew = false)
            coEvery { getNextVocabularyItem.invoke() } returns Result.success(item)

            val viewModel = buildViewModel()
            viewModel.onOverlayOpened()
            advanceUntilIdle()

            policyFlow.value = delayed.copy(ratingDelayTargets = RatingDelayTargets(overlay = false))
            viewModel.resetForNextSession()
            viewModel.onOverlayOpened()
            advanceUntilIdle()
            viewModel.onToggleShowAnswer()

            assertThat(viewModel.uiState.value.ratingLockSecondsRemaining).isEqualTo(0)
        }
}
