package com.procrastilearn.app.domain.usecase

import com.procrastilearn.app.data.local.prefs.DayCountersStore
import com.procrastilearn.app.data.local.prefs.WidgetStateStore
import com.procrastilearn.app.data.time.TimeTicker
import com.procrastilearn.app.domain.model.CardSnapshot
import com.procrastilearn.app.domain.model.ratingLockRemainingMillis
import com.procrastilearn.app.domain.model.widgetRatingDelaySeconds
import com.procrastilearn.app.domain.repository.VocabularyStudyRepository
import io.github.openspacedrepetition.Rating
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class RateWidgetCardUseCase
    @Inject
    constructor(
        private val repository: VocabularyStudyRepository,
        private val widgetStateStore: WidgetStateStore,
        private val dayCountersStore: DayCountersStore,
        private val timeTicker: TimeTicker,
    ) {
        suspend operator fun invoke(
            snapshot: CardSnapshot,
            rating: Rating,
        ): Boolean {
            val state = widgetStateStore.read()
            val revealedAt = state.revealedAt
            if (state.pinned != snapshot || revealedAt == null) return false
            val delaySeconds = dayCountersStore.readPolicy().first().widgetRatingDelaySeconds
            if (ratingLockRemainingMillis(revealedAt, delaySeconds, timeTicker.now()) > 0) return false
            return repository.reviewIfUnchanged(snapshot, rating)
        }
    }
