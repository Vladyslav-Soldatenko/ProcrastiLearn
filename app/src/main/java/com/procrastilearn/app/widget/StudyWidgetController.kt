package com.procrastilearn.app.widget

import android.util.Log
import com.procrastilearn.app.domain.model.CardSnapshot
import com.procrastilearn.app.domain.model.WidgetCard
import com.procrastilearn.app.domain.usecase.RateWidgetCardUseCase
import com.procrastilearn.app.domain.usecase.ResolveWidgetCardUseCase
import com.procrastilearn.app.domain.usecase.RevealWidgetCardUseCase
import io.github.openspacedrepetition.Rating
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "StudyWidgetController"
private const val MAX_TEXT_CHARS = 8_000
private const val MAX_TEXT_LINES = 100

@Singleton
class StudyWidgetController internal constructor(
    private val resolveWidgetCard: ResolveWidgetCardUseCase,
    private val revealWidgetCard: RevealWidgetCardUseCase,
    private val rateWidgetCard: RateWidgetCardUseCase,
    private val surface: StudyWidgetSurface,
    private val scope: CoroutineScope,
) {
    private val mutex = Mutex()
    private val mutableState = MutableStateFlow<StudyWidgetUiState>(StudyWidgetUiState.Loading)
    private val logFailure = CoroutineExceptionHandler { _, error -> Log.w(TAG, "Widget operation failed", error) }
    private var unlockJob: Job? = null

    val state: StateFlow<StudyWidgetUiState> = mutableState.asStateFlow()

    @Inject
    constructor(
        resolveWidgetCard: ResolveWidgetCardUseCase,
        revealWidgetCard: RevealWidgetCardUseCase,
        rateWidgetCard: RateWidgetCardUseCase,
        surface: StudyWidgetSurface,
    ) : this(
        resolveWidgetCard,
        revealWidgetCard,
        rateWidgetCard,
        surface,
        CoroutineScope(SupervisorJob() + Dispatchers.Default),
    )

    suspend fun load() {
        mutex.withLock {
            isolated { mutableState.value = currentState() }
        }
    }

    suspend fun refresh() {
        val widgetIds = surface.widgetIds()
        if (widgetIds.isEmpty()) return
        load()
        isolated { surface.redraw(widgetIds) }
    }

    suspend fun reveal(snapshot: CardSnapshot) {
        isolated { revealWidgetCard(snapshot) }
        refresh()
    }

    suspend fun rate(
        snapshot: CardSnapshot,
        rating: Rating,
    ) {
        isolated { rateWidgetCard(snapshot, rating) }
        refresh()
    }

    suspend fun hideTranslation() {
        isolated { revealWidgetCard.hideAll() }
        refresh()
    }

    fun requestRefresh() {
        scope.launch { refresh() }
    }

    fun requestHideTranslation() {
        scope.launch { hideTranslation() }
    }

    private suspend fun isolated(block: suspend () -> Unit) {
        scope.launch(logFailure) { block() }.join()
    }

    private suspend fun currentState(): StudyWidgetUiState {
        val card = resolveWidgetCard()
        scheduleUnlock(card?.ratingLockMillis ?: 0L)
        return card?.toUiState() ?: StudyWidgetUiState.Empty
    }

    private fun scheduleUnlock(lockMillis: Long) {
        unlockJob?.cancel()
        unlockJob =
            if (lockMillis > 0) {
                scope.launch {
                    delay(lockMillis)
                    requestRefresh()
                }
            } else {
                null
            }
    }

    private fun WidgetCard.toUiState() =
        StudyWidgetUiState.Card(
            snapshot = snapshot,
            promptLines = item.word.toWidgetLines(),
            answerLines = item.translation.toWidgetLines(),
            isNew = item.isNew,
            revealed = revealedAt != null,
            ratingLocked = ratingLockMillis > 0,
        )

    private fun String.toWidgetLines(): List<String> = take(MAX_TEXT_CHARS).split('\n', limit = MAX_TEXT_LINES)
}
