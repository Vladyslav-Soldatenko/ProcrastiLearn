package com.procrastilearn.app.ui.dojo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.procrastilearn.app.data.counter.DayCounters
import com.procrastilearn.app.data.local.prefs.DayCountersStore
import com.procrastilearn.app.data.repository.NoAvailableItemsException
import com.procrastilearn.app.domain.model.CardSnapshot
import com.procrastilearn.app.domain.model.StudySelectionPolicy
import com.procrastilearn.app.domain.model.VocabularyItem
import com.procrastilearn.app.domain.repository.VocabularyStudyRepository
import com.procrastilearn.app.domain.usecase.GetNextVocabularyItemUseCase
import com.procrastilearn.app.domain.usecase.SaveDifficultyRatingUseCase
import com.procrastilearn.app.domain.usecase.UndoLastRatingUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.openspacedrepetition.Rating
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DojoViewModel
    @Inject
    constructor(
        private val getNextVocabularyItem: GetNextVocabularyItemUseCase,
        private val saveDifficultyRating: SaveDifficultyRatingUseCase,
        private val dayCountersStore: DayCountersStore,
        private val undoLastRating: UndoLastRatingUseCase,
        private val dojoCounters: DojoCountersSource,
        private val studyRepository: VocabularyStudyRepository,
    ) : ViewModel() {
        private val flashcardState = MutableStateFlow(FlashcardState())
        private val undoEvent = MutableStateFlow<UndoEvent?>(null)

        // Item just restored by undo, pinned on screen until the user re-rates it.
        // Guards against the reactive re-fetch below (undo writes to both the vocabulary
        // table and the day counters, either of which can otherwise trigger a fetch that
        // would steal the restored card off the screen).
        private var pendingRestoredItem: VocabularyItem? = null

        private val undoCount = undoLastRating.observeUndoCount()
        private val counters = dayCountersStore.read().distinctUntilChanged()
        private val studyPolicy = dayCountersStore.readStudySelectionPolicy()

        private val baseState =
            combine(
                flashcardState,
                counters,
                studyPolicy,
                dojoCounters.reviewsDueAndSkippedCount,
                dojoCounters.newTotalCount,
            ) { flashcard, counters, policy, dueAndSkipped, newTotal ->
                val (pendingReviews, skippedCount) = dueAndSkipped
                // Capped at newTotal: the quota can never claim more new cards exist
                // than are actually left unseen in the deck.
                val newQuotaRemaining =
                    (policy.newPerDay + counters.extraNewToday - counters.newShown)
                        .coerceIn(0, newTotal)

                // Only show pending reviews if review quota available
                val reviewQuotaRemaining = (policy.reviewPerDay - counters.reviewShown).coerceAtLeast(0)
                val pendingReviewCount = if (reviewQuotaRemaining > 0) pendingReviews else 0

                BaseDojoState(flashcard, newQuotaRemaining, pendingReviewCount, skippedCount)
            }

        val uiState: StateFlow<DojoUiState> =
            combine(baseState, undoCount, undoEvent) { base, undoCountValue, event ->
                DojoUiState(
                    vocabularyItem = base.flashcard.vocabularyItem,
                    showAnswer = base.flashcard.showAnswer,
                    isLoading = base.flashcard.isLoading,
                    newQuotaRemaining = base.newQuotaRemaining,
                    pendingReviewCount = base.pendingReviewCount,
                    canUndo = undoCountValue > 0,
                    undoEvent = event,
                    skippedCardCount = base.skippedCardCount,
                )
            }.stateIn(viewModelScope, SharingStarted.Eagerly, DojoUiState(isLoading = true))

        init {
            loadNextWord()
            viewModelScope.launch {
                combine(
                    dojoCounters.reviewsDueAndSkippedCount,
                    counters,
                    studyPolicy,
                    dojoCounters.newTotalCount.distinctUntilChanged(),
                ) { due, counters, policy, newTotal -> DueCountersSnapshot(due, counters, policy, newTotal) }
                    .drop(1)
                    .collect { refreshCurrentWord() }
            }
        }

        fun onToggleShowAnswer() {
            flashcardState.value = flashcardState.value.copy(showAnswer = !flashcardState.value.showAnswer)
        }

        fun onDifficultySelected(rating: Rating) {
            val current = flashcardState.value.vocabularyItem
            if (current == null) {
                throw NoSuchElementException("current word is null")
            }

            viewModelScope.launch {
                saveDifficultyRating(current.id, rating, current.direction)
                dojoCounters.refresh()
                pendingRestoredItem = null
                flashcardState.value = flashcardState.value.copy(showAnswer = false)
                loadNextWord()
            }
        }

        fun onUndo() {
            viewModelScope.launch {
                val result = undoLastRating().getOrNull() ?: return@launch
                pendingRestoredItem = result.item
                flashcardState.value =
                    FlashcardState(
                        vocabularyItem = result.item,
                        isLoading = false,
                        showAnswer = true,
                    )
                undoEvent.value =
                    UndoEvent(
                        id = System.nanoTime(),
                        word = result.item.word,
                        revertedRating = result.revertedRating,
                    )
            }
        }

        fun onUndoEventShown() {
            undoEvent.value = null
        }

        // Reviews elsewhere, quota changes and added words land here. A card that can still be
        // rated is kept, so its revealed answer and scroll position survive.
        private suspend fun refreshCurrentWord() {
            val snapshot = flashcardState.value.snapshot
            if (snapshot == null) {
                loadNextWord()
                return
            }
            val item = studyRepository.findIfStillReviewable(snapshot)
            // A rating or an undo may have replaced the card while the lookup was running.
            if (flashcardState.value.snapshot != snapshot) return
            if (item == null) {
                loadNextWord()
            } else {
                flashcardState.update { it.copy(vocabularyItem = item) }
            }
        }

        private fun loadNextWord() {
            viewModelScope.launch {
                pendingRestoredItem?.let { restored ->
                    flashcardState.value =
                        FlashcardState(
                            vocabularyItem = restored,
                            isLoading = false,
                            showAnswer = true,
                        )
                    return@launch
                }

                flashcardState.value = flashcardState.value.copy(isLoading = true)
                getNextVocabularyItem()
                    .onSuccess { item ->
                        val snapshot = studyRepository.snapshotCard(item.id, item.direction)
                        // A pin may have been set by onUndo() while this fetch was in
                        // flight; don't let a stale fetch clobber the restored card.
                        if (pendingRestoredItem != null) return@onSuccess
                        flashcardState.value =
                            FlashcardState(
                                vocabularyItem = item,
                                isLoading = false,
                                showAnswer = false,
                                snapshot = snapshot,
                            )
                    }.onFailure { exception ->
                        if (pendingRestoredItem != null) return@onFailure
                        if (exception is NoAvailableItemsException) {
                            // No words available - empty state
                            flashcardState.value =
                                FlashcardState(
                                    vocabularyItem = null,
                                    isLoading = false,
                                    showAnswer = false,
                                )
                        } else {
                            flashcardState.value = flashcardState.value.copy(isLoading = false)
                        }
                    }
            }
        }

        private data class FlashcardState(
            val vocabularyItem: VocabularyItem? = null,
            val showAnswer: Boolean = false,
            val isLoading: Boolean = false,
            val snapshot: CardSnapshot? = null,
        )

        private data class BaseDojoState(
            val flashcard: FlashcardState,
            val newQuotaRemaining: Int,
            val pendingReviewCount: Int,
            val skippedCardCount: Int,
        )

        private data class DueCountersSnapshot(
            val dueAndSkipped: Pair<Int, Int>,
            val counters: DayCounters,
            val policy: StudySelectionPolicy,
            val newTotal: Int,
        )
    }
