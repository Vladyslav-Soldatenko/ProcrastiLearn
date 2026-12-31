package com.procrastilearn.app.domain.usecase

import com.procrastilearn.app.data.local.prefs.DayCountersStore
import com.procrastilearn.app.data.local.prefs.WidgetStateStore
import com.procrastilearn.app.data.repository.NoAvailableItemsException
import com.procrastilearn.app.data.time.TimeTicker
import com.procrastilearn.app.domain.model.WidgetCard
import com.procrastilearn.app.domain.model.ratingLockRemainingMillis
import com.procrastilearn.app.domain.model.widgetRatingDelaySeconds
import com.procrastilearn.app.domain.repository.VocabularyStudyRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class ResolveWidgetCardUseCase
    @Inject
    constructor(
        private val repository: VocabularyStudyRepository,
        private val getNextVocabularyItem: GetNextVocabularyItemUseCase,
        private val widgetStateStore: WidgetStateStore,
        private val dayCountersStore: DayCountersStore,
        private val timeTicker: TimeTicker,
    ) {
        suspend operator fun invoke(): WidgetCard? = pinnedCard() ?: nextCard()

        private suspend fun pinnedCard(): WidgetCard? {
            val state = widgetStateStore.read()
            val pinned = state.pinned ?: return null
            val item = repository.findIfStillReviewable(pinned) ?: return null
            return WidgetCard(item, pinned, state.revealedAt, ratingLockMillis(state.revealedAt))
        }

        private suspend fun nextCard(): WidgetCard? {
            val item =
                getNextVocabularyItem().getOrElse { error ->
                    if (error !is NoAvailableItemsException) throw error
                    widgetStateStore.clear()
                    return null
                }
            val snapshot = repository.snapshotCard(item.id, item.direction) ?: return null
            widgetStateStore.pin(snapshot)
            return WidgetCard(item, snapshot, revealedAt = null)
        }

        private suspend fun ratingLockMillis(revealedAt: Long?): Long {
            if (revealedAt == null) return 0L
            val delaySeconds = dayCountersStore.readPolicy().first().widgetRatingDelaySeconds
            return ratingLockRemainingMillis(revealedAt, delaySeconds, timeTicker.now())
        }
    }
