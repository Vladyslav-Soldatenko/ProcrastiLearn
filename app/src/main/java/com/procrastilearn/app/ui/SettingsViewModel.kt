package com.procrastilearn.app.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.procrastilearn.app.data.export.VocabularyImportResult
import com.procrastilearn.app.data.export.VocabularyTransferManager
import com.procrastilearn.app.data.local.dao.VocabularyStatsDao
import com.procrastilearn.app.data.local.prefs.DayCountersStore
import com.procrastilearn.app.data.local.prefs.OpenAiModelDefaults
import com.procrastilearn.app.data.local.prefs.OpenAiPromptDefaults
import com.procrastilearn.app.data.local.prefs.TranslationPreferences
import com.procrastilearn.app.domain.model.AiReasoningEffort
import com.procrastilearn.app.domain.model.GateTimingChangeResult
import com.procrastilearn.app.domain.model.GateTimingField
import com.procrastilearn.app.domain.model.GateTimingValidationError
import com.procrastilearn.app.domain.model.Language
import com.procrastilearn.app.domain.model.MixMode
import com.procrastilearn.app.domain.model.NewCardOrder
import com.procrastilearn.app.domain.model.RatingDelayTargets
import com.procrastilearn.app.domain.model.StudyDirectionMode
import com.procrastilearn.app.domain.parser.VocabularyImportOption
import com.procrastilearn.app.domain.repository.AppPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class SettingsUiState(
    val mixMode: MixMode = MixMode.MIX,
    val studyDirectionMode: StudyDirectionMode = StudyDirectionMode.FORWARD,
    val newPerDay: Int = 10,
    val reviewPerDay: Int = 100,
    val maximumIntervalDays: Int = 365,
    val overlayInterval: Int = 0,
    val gateCooldownMinutes: Int = 0,
    val ratingDelaySeconds: Int = 0,
    val ratingDelayTargets: RatingDelayTargets = RatingDelayTargets(),
    val cardsPerGate: Int = 1,
    val pauseBackgroundAudio: Boolean = true,
    val newCardOrder: NewCardOrder = NewCardOrder.SEQUENTIAL,
    val openAiApiKey: String? = null,
    val openAiModel: String = OpenAiModelDefaults.MODEL_ID,
    val openAiReasoningEffort: AiReasoningEffort = AiReasoningEffort.DEFAULT,
    val openAiPrompt: String = OpenAiPromptDefaults.translationPrompt,
    val openAiReversePrompt: String = OpenAiPromptDefaults.reverseTranslationPrompt,
    val nativeLanguage: Language = Language.ENGLISH,
    val targetLanguage: Language = Language.RUSSIAN,
)

sealed interface GateTimingSaveState {
    data object Idle : GateTimingSaveState

    data class Saving(
        val field: GateTimingField,
    ) : GateTimingSaveState

    data class Saved(
        val field: GateTimingField,
    ) : GateTimingSaveState

    data class Rejected(
        val field: GateTimingField,
        val error: GateTimingValidationError,
    ) : GateTimingSaveState

    data class Failed(
        val field: GateTimingField,
    ) : GateTimingSaveState
}

sealed interface GateTimingSaveResult {
    data object Saved : GateTimingSaveResult

    data class Rejected(
        val error: GateTimingValidationError,
    ) : GateTimingSaveResult

    data object Failed : GateTimingSaveResult
}

@HiltViewModel
@Suppress("TooManyFunctions")
class SettingsViewModel
    @Inject
    constructor(
        private val dayCountersStore: DayCountersStore,
        private val translationPreferences: TranslationPreferences,
        private val vocabularyStatsDao: VocabularyStatsDao,
        private val transferManager: VocabularyTransferManager,
        private val appPreferencesRepository: AppPreferencesRepository,
    ) : ViewModel() {
        private val legacyGateTimingSaves = GateTimingSaves(viewModelScope)
        val gateTimingSaveState: StateFlow<GateTimingSaveState> = legacyGateTimingSaves.state
        val uiState: StateFlow<SettingsUiState> =
            kotlinx.coroutines.flow
                .combine(
                    dayCountersStore.readPolicy(),
                    translationPreferences.openAiStore.readOpenAiApiKey(),
                    translationPreferences.openAiStore.readOpenAiPrompt(),
                    translationPreferences.openAiStore.readOpenAiReversePrompt(),
                    translationPreferences.languagePreferencesStore.readLanguagePair(),
                ) { policy, apiKey, prompt, reversePrompt, languagePair ->
                    SettingsUiState(
                        mixMode = policy.mixMode,
                        studyDirectionMode = policy.studyDirectionMode,
                        newPerDay = policy.newPerDay,
                        reviewPerDay = policy.reviewPerDay,
                        maximumIntervalDays = policy.maximumIntervalDays,
                        overlayInterval = policy.overlayInterval,
                        gateCooldownMinutes = policy.gateCooldownMinutes,
                        ratingDelaySeconds = policy.ratingDelaySeconds,
                        ratingDelayTargets = policy.ratingDelayTargets,
                        cardsPerGate = policy.cardsPerGate,
                        newCardOrder = policy.newCardOrder,
                        openAiApiKey = apiKey,
                        openAiPrompt = prompt,
                        openAiReversePrompt = reversePrompt,
                        nativeLanguage = languagePair?.native ?: Language.ENGLISH,
                        targetLanguage = languagePair?.target ?: Language.RUSSIAN,
                    )
                }.combine(appPreferencesRepository.pauseBackgroundAudio()) { state, pauseBackgroundAudio ->
                    state.copy(pauseBackgroundAudio = pauseBackgroundAudio)
                }.combine(translationPreferences.openAiStore.readOpenAiModel()) { state, model ->
                    state.copy(openAiModel = model)
                }.combine(translationPreferences.openAiStore.readOpenAiReasoningEffort()) { state, effort ->
                    state.copy(openAiReasoningEffort = effort)
                }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

        private val _availableNewCount = MutableStateFlow(0)
        val availableNewCount: StateFlow<Int> = _availableNewCount

        // How many more new cards can still be added to today's quota before the
        // total new-card quota would exceed the actual number of unseen cards.
        private val _availableToAddToday = MutableStateFlow(0)
        val availableToAddToday: StateFlow<Int> = _availableToAddToday

        val importOptions: List<VocabularyImportOption> = transferManager.importOptions

        fun loadAvailableNewCount() {
            viewModelScope.launch {
                val totalNew = vocabularyStatsDao.countNewTotal()
                _availableNewCount.value = totalNew

                val policy = dayCountersStore.readPolicy().first()
                val counters = dayCountersStore.read().first()
                val remaining =
                    (policy.newPerDay + counters.extraNewToday - counters.newShown).coerceAtLeast(0)
                _availableToAddToday.value = (totalNew - remaining).coerceAtLeast(0)
            }
        }

        fun onMixModeChange(mode: MixMode) {
            viewModelScope.launch { dayCountersStore.setMixMode(mode) }
        }

        fun onStudyDirectionModeChange(mode: StudyDirectionMode) {
            viewModelScope.launch { dayCountersStore.setStudyDirectionMode(mode) }
        }

        fun onPauseBackgroundAudioChange(enabled: Boolean) {
            viewModelScope.launch { appPreferencesRepository.setPauseBackgroundAudio(enabled) }
        }

        fun onNewPerDayChange(value: Int) {
            viewModelScope.launch { dayCountersStore.setNewPerDay(value) }
        }

        fun onAddCardsForToday(amount: Int) {
            viewModelScope.launch {
                dayCountersStore.addExtraNewToday(amount, vocabularyStatsDao.countNewTotal())
            }
        }

        fun onReviewPerDayChange(value: Int) {
            viewModelScope.launch { dayCountersStore.setReviewPerDay(value) }
        }

        fun onMaximumIntervalDaysChange(value: Int) {
            viewModelScope.launch { dayCountersStore.setMaximumIntervalDays(value) }
        }

        fun saveGateTiming(
            field: GateTimingField,
            value: Int,
            onResult: (GateTimingSaveResult) -> Unit,
        ) {
            viewModelScope.launch {
                val result =
                    try {
                        val persisted =
                            if (field == GateTimingField.COOLDOWN) {
                                dayCountersStore.setGateCooldownMinutes(value)
                            } else {
                                dayCountersStore.setOverlayInterval(value)
                            }
                        when (persisted) {
                            GateTimingChangeResult.Applied -> GateTimingSaveResult.Saved
                            is GateTimingChangeResult.Rejected ->
                                GateTimingSaveResult.Rejected(persisted.error)
                        }
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        GateTimingSaveResult.Failed
                    }
                onResult(result)
            }
        }

        fun onOverlayIntervalChange(value: Int) {
            legacyGateTimingSaves.save(GateTimingField.REPEAT_INTERVAL) { dayCountersStore.setOverlayInterval(value) }
        }

        fun onGateCooldownChange(value: Int) {
            legacyGateTimingSaves.save(GateTimingField.COOLDOWN) { dayCountersStore.setGateCooldownMinutes(value) }
        }

        fun clearGateTimingSaveState() = legacyGateTimingSaves.clear()

        fun onRatingDelayChange(value: Int) {
            viewModelScope.launch { dayCountersStore.setRatingDelaySeconds(value) }
        }

        fun onRatingDelayTargetsChange(targets: RatingDelayTargets) {
            viewModelScope.launch { dayCountersStore.setRatingDelayTargets(targets) }
        }

        fun onCardsPerGateChange(value: Int) {
            viewModelScope.launch { dayCountersStore.setCardsPerGate(value) }
        }

        fun onNewCardOrderChange(order: NewCardOrder) {
            viewModelScope.launch { dayCountersStore.setNewCardOrder(order) }
        }

        fun onOpenAiApiKeyChange(value: String) {
            viewModelScope.launch { translationPreferences.openAiStore.setOpenAiApiKey(value) }
        }

        fun onOpenAiModelChange(value: String) {
            viewModelScope.launch { translationPreferences.openAiStore.setOpenAiModel(value) }
        }

        fun onOpenAiReasoningEffortChange(value: AiReasoningEffort) {
            viewModelScope.launch { translationPreferences.openAiStore.setOpenAiReasoningEffort(value) }
        }

        fun onOpenAiPromptChange(value: String) {
            viewModelScope.launch { translationPreferences.openAiStore.setOpenAiPrompt(value) }
        }

        fun onOpenAiReversePromptChange(value: String) {
            viewModelScope.launch { translationPreferences.openAiStore.setOpenAiReversePrompt(value) }
        }

        fun onLanguagePairChange(
            native: Language,
            target: Language,
        ) {
            viewModelScope.launch {
                translationPreferences.languagePreferencesStore.setLanguagePair(native, target)
            }
        }

        /**
         * Export all vocabulary rows (full DB fields) as a JSON array to the given [uri].
         * Calls [onComplete] on the main thread with success/failure.
         */
        fun exportVocabularyToUri(
            context: Context,
            uri: Uri,
            onComplete: (Result<Unit>) -> Unit,
        ) {
            viewModelScope.launch {
                val result = transferManager.exportToUri(context, uri)
                withContext(Dispatchers.Main) { onComplete(result) }
            }
        }

        fun importVocabularyFromUri(
            context: Context,
            optionId: String,
            uri: Uri,
            onComplete: (VocabularyImportResult) -> Unit,
        ) {
            viewModelScope.launch {
                val result = transferManager.importFromUri(context, optionId, uri)
                withContext(Dispatchers.Main) { onComplete(result) }
            }
        }
    }

private class GateTimingSaves(
    private val scope: CoroutineScope,
) {
    private val mutableState = MutableStateFlow<GateTimingSaveState>(GateTimingSaveState.Idle)
    val state: StateFlow<GateTimingSaveState> = mutableState
    private var inFlight = false
    private var generation = 0L

    fun clear() {
        generation++
        if (!inFlight) mutableState.value = GateTimingSaveState.Idle
    }

    fun save(
        field: GateTimingField,
        persist: suspend () -> GateTimingChangeResult,
    ) {
        if (inFlight) return
        inFlight = true
        val saveGeneration = generation
        mutableState.value = GateTimingSaveState.Saving(field)
        scope.launch {
            try {
                mutableState.value =
                    when (val result = persist()) {
                        GateTimingChangeResult.Applied -> GateTimingSaveState.Saved(field)
                        is GateTimingChangeResult.Rejected -> GateTimingSaveState.Rejected(field, result.error)
                    }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                mutableState.value = GateTimingSaveState.Failed(field)
            } finally {
                inFlight = false
                if (saveGeneration != generation) mutableState.value = GateTimingSaveState.Idle
            }
        }
    }
}
