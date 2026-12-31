package com.procrastilearn.app.data.local.prefs

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.procrastilearn.app.data.counter.DayCounters
import com.procrastilearn.app.domain.model.DEFAULT_MAXIMUM_INTERVAL_DAYS
import com.procrastilearn.app.domain.model.GateTimingChangeResult
import com.procrastilearn.app.domain.model.GateTimingSettings
import com.procrastilearn.app.domain.model.LearningPreferencesConfig
import com.procrastilearn.app.domain.model.MAX_GATE_TIMING_MINUTES
import com.procrastilearn.app.domain.model.MAX_MAXIMUM_INTERVAL_DAYS
import com.procrastilearn.app.domain.model.MIN_MAXIMUM_INTERVAL_DAYS
import com.procrastilearn.app.domain.model.MixMode
import com.procrastilearn.app.domain.model.NewCardOrder
import com.procrastilearn.app.domain.model.RatingDelayTargets
import com.procrastilearn.app.domain.model.StudyDirectionMode
import com.procrastilearn.app.domain.model.StudySelectionPolicy
import com.procrastilearn.app.domain.model.toStudySelectionPolicy
import com.procrastilearn.app.domain.model.validateGateTiming
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
@Suppress("TooManyFunctions")
class DayCountersStore
    @Inject
    constructor(
        studyPreferences: StudyPreferencesDataStore,
    ) {
        private val ds = studyPreferences.ds

        private object K {
            val DAY = intPreferencesKey("day")
            val NEW_SHOWN = intPreferencesKey("new_shown")
            val REVIEW_SHOWN = intPreferencesKey("review_shown")
            val REVIEWS_SINCE_NEW = intPreferencesKey("reviews_since_new")
            val EXTRA_NEW_TODAY = intPreferencesKey("extra_new_today")

            val MIX_MODE = stringPreferencesKey("mix_mode")
            val NEW_PER_DAY_LIMIT = intPreferencesKey("new_per_day_limit")
            val REVIEW_PER_DAY_LIMIT = intPreferencesKey("review_per_day_limit")
            val MAXIMUM_INTERVAL_DAYS = intPreferencesKey("maximum_interval_days")
            val OVERLAY_INTERVAL_TIME = intPreferencesKey("overlay_interval_time")
            val STUDY_DIRECTION_MODE = stringPreferencesKey("study_direction_mode")
            val RATING_DELAY_SECONDS = intPreferencesKey("rating_delay_seconds")
            val RATING_DELAY_ON_OVERLAY = booleanPreferencesKey("rating_delay_on_overlay")
            val RATING_DELAY_ON_WIDGET = booleanPreferencesKey("rating_delay_on_widget")
            val NEW_CARD_ORDER = stringPreferencesKey("new_card_order")
            val CARDS_PER_GATE = intPreferencesKey("cards_per_gate")
            val GATE_COOLDOWN_MINUTES = intPreferencesKey("gate_cooldown_minutes")
        }

        fun read(): Flow<DayCounters> =
            ds.data.map { p ->
                DayCounters(
                    yyyymmdd = p[K.DAY] ?: 0,
                    newShown = p[K.NEW_SHOWN] ?: 0,
                    reviewShown = p[K.REVIEW_SHOWN] ?: 0,
                    reviewsSinceLastNew = p[K.REVIEWS_SINCE_NEW] ?: 0,
                    extraNewToday = p[K.EXTRA_NEW_TODAY] ?: 0,
                )
            }

        suspend fun resetFor(day: Int) {
            ds.edit { p ->
                p[K.DAY] = day
                p[K.NEW_SHOWN] = 0
                p[K.REVIEW_SHOWN] = 0
                p[K.REVIEWS_SINCE_NEW] = 0
                p[K.EXTRA_NEW_TODAY] = 0
            }
        }

        suspend fun markNewShown() {
            ds.edit { p ->
                p[K.NEW_SHOWN] = (p[K.NEW_SHOWN] ?: 0) + 1
                p[K.REVIEWS_SINCE_NEW] = 0
            }
        }

        // Restore the three rating-derived counters to an absolute prior value (undo).
        // Deliberately leaves EXTRA_NEW_TODAY and DAY untouched: a rating never changes them.
        suspend fun restoreCounters(
            newShown: Int,
            reviewShown: Int,
            reviewsSinceLastNew: Int,
        ) {
            ds.edit { p ->
                p[K.NEW_SHOWN] = newShown
                p[K.REVIEW_SHOWN] = reviewShown
                p[K.REVIEWS_SINCE_NEW] = reviewsSinceLastNew
            }
        }

        suspend fun addExtraNewToday(
            amount: Int,
            availableNew: Int,
        ) {
            if (amount <= 0) return
            ds.edit { p ->
                val newPerDay = p[K.NEW_PER_DAY_LIMIT] ?: DEFAULT_NEW_PER_DAY
                val newShown = p[K.NEW_SHOWN] ?: 0
                val extra = p[K.EXTRA_NEW_TODAY] ?: 0
                val remaining = (newPerDay + extra - newShown).coerceAtLeast(0)
                val capacity = (availableNew - remaining).coerceAtLeast(0)
                p[K.EXTRA_NEW_TODAY] = extra + amount.coerceAtMost(capacity)
            }
        }

        suspend fun markReviewShown() {
            ds.edit { p ->
                p[K.REVIEW_SHOWN] = (p[K.REVIEW_SHOWN] ?: 0) + 1
                p[K.REVIEWS_SINCE_NEW] = (p[K.REVIEWS_SINCE_NEW] ?: 0) + 1
            }
        }

        fun readPolicy(): Flow<LearningPreferencesConfig> =
            ds.data.map { p ->
                val gateTiming = decodeGateTiming(p)
                val mixName = p[K.MIX_MODE] ?: MixMode.MIX.name
                val directionName = p[K.STUDY_DIRECTION_MODE] ?: StudyDirectionMode.BIDIRECTIONAL.name
                LearningPreferencesConfig(
                    newPerDay = p[K.NEW_PER_DAY_LIMIT] ?: DEFAULT_NEW_PER_DAY,
                    reviewPerDay = p[K.REVIEW_PER_DAY_LIMIT] ?: DEFAULT_REVIEW_PER_DAY,
                    maximumIntervalDays =
                        (p[K.MAXIMUM_INTERVAL_DAYS] ?: DEFAULT_MAXIMUM_INTERVAL_DAYS)
                            .coerceIn(MIN_MAXIMUM_INTERVAL_DAYS, MAX_MAXIMUM_INTERVAL_DAYS),
                    overlayInterval = gateTiming.repeatIntervalMinutes,
                    gateCooldownMinutes = gateTiming.cooldownMinutes,
                    mixMode = runCatching { MixMode.valueOf(mixName) }.getOrDefault(MixMode.MIX),
                    studyDirectionMode =
                        runCatching { StudyDirectionMode.valueOf(directionName) }
                            .getOrDefault(StudyDirectionMode.BIDIRECTIONAL),
                    ratingDelaySeconds = p[K.RATING_DELAY_SECONDS] ?: DEFAULT_RATING_DELAY_SECONDS,
                    ratingDelayTargets =
                        RatingDelayTargets(
                            overlay = p[K.RATING_DELAY_ON_OVERLAY] ?: true,
                            widget = p[K.RATING_DELAY_ON_WIDGET] ?: true,
                        ),
                    newCardOrder =
                        runCatching { NewCardOrder.valueOf(p[K.NEW_CARD_ORDER] ?: NewCardOrder.SEQUENTIAL.name) }
                            .getOrDefault(NewCardOrder.SEQUENTIAL),
                    cardsPerGate =
                        (p[K.CARDS_PER_GATE] ?: DEFAULT_CARDS_PER_GATE)
                            .coerceIn(MIN_CARDS_PER_GATE, MAX_CARDS_PER_GATE),
                )
            }

        fun readGateTiming(): Flow<GateTimingSettings> = ds.data.map(::decodeGateTiming).distinctUntilChanged()

        fun readStudySelectionPolicy(): Flow<StudySelectionPolicy> =
            readPolicy().map(LearningPreferencesConfig::toStudySelectionPolicy).distinctUntilChanged()

        suspend fun setMixMode(mode: MixMode) {
            ds.edit { it[K.MIX_MODE] = mode.name }
        }

        suspend fun setNewCardOrder(order: NewCardOrder) {
            ds.edit { it[K.NEW_CARD_ORDER] = order.name }
        }

        suspend fun setStudyDirectionMode(mode: StudyDirectionMode) {
            ds.edit { it[K.STUDY_DIRECTION_MODE] = mode.name }
        }

        suspend fun setNewPerDay(value: Int) {
            ds.edit { it[K.NEW_PER_DAY_LIMIT] = value.coerceIn(MIN_LIMIT, MAX_NEW_PER_DAY) }
        }

        suspend fun setReviewPerDay(value: Int) {
            ds.edit { it[K.REVIEW_PER_DAY_LIMIT] = value.coerceIn(MIN_LIMIT, MAX_REVIEW_PER_DAY) }
        }

        suspend fun setMaximumIntervalDays(value: Int) {
            ds.edit { preferences ->
                preferences[K.MAXIMUM_INTERVAL_DAYS] =
                    value.coerceIn(
                        MIN_MAXIMUM_INTERVAL_DAYS,
                        MAX_MAXIMUM_INTERVAL_DAYS,
                    )
            }
        }

        suspend fun setOverlayInterval(value: Int): GateTimingChangeResult =
            setGateTiming { it.copy(repeatIntervalMinutes = value) }

        suspend fun setGateCooldownMinutes(value: Int): GateTimingChangeResult =
            setGateTiming { it.copy(cooldownMinutes = value) }

        suspend fun setRatingDelaySeconds(value: Int) {
            // Range validation happens in the settings dialog (NumberInputDialog min/maxValue);
            // this setter trusts its caller instead of duplicating the bound here.
            ds.edit { it[K.RATING_DELAY_SECONDS] = value }
        }

        suspend fun setRatingDelayTargets(targets: RatingDelayTargets) {
            ds.edit {
                it[K.RATING_DELAY_ON_OVERLAY] = targets.overlay
                it[K.RATING_DELAY_ON_WIDGET] = targets.widget
            }
        }

        suspend fun setCardsPerGate(value: Int) {
            ds.edit { it[K.CARDS_PER_GATE] = value.coerceIn(MIN_CARDS_PER_GATE, MAX_CARDS_PER_GATE) }
        }

        private fun decodeGateTiming(preferences: androidx.datastore.preferences.core.Preferences): GateTimingSettings {
            val repeat =
                (preferences[K.OVERLAY_INTERVAL_TIME] ?: DEFAULT_OVERLAY_INTERVAL_TIME)
                    .coerceIn(MIN_LIMIT, MAX_OVERLAY_INTERVAL_MINUTES)
            val cooldown =
                (preferences[K.GATE_COOLDOWN_MINUTES] ?: DEFAULT_GATE_COOLDOWN_MINUTES)
                    .coerceIn(MIN_LIMIT, MAX_OVERLAY_INTERVAL_MINUTES)
            return GateTimingSettings(
                cooldownMinutes = if (repeat > 0) cooldown.coerceAtMost(repeat) else cooldown,
                repeatIntervalMinutes = repeat,
            )
        }

        private suspend fun setGateTiming(update: (GateTimingSettings) -> GateTimingSettings): GateTimingChangeResult {
            var result: GateTimingChangeResult = GateTimingChangeResult.Applied
            ds.edit { preferences ->
                val candidate = update(decodeGateTiming(preferences))
                val error = validateGateTiming(candidate)
                if (error != null) {
                    result = GateTimingChangeResult.Rejected(error)
                } else {
                    preferences[K.GATE_COOLDOWN_MINUTES] = candidate.cooldownMinutes
                    preferences[K.OVERLAY_INTERVAL_TIME] = candidate.repeatIntervalMinutes
                }
            }
            return result
        }

        private companion object {
            const val DEFAULT_NEW_PER_DAY = 15
            const val DEFAULT_REVIEW_PER_DAY = 99
            const val DEFAULT_OVERLAY_INTERVAL_TIME = 0
            const val DEFAULT_GATE_COOLDOWN_MINUTES = 0
            const val DEFAULT_RATING_DELAY_SECONDS = 0
            const val DEFAULT_CARDS_PER_GATE = 1
            const val MIN_LIMIT = 0
            const val MIN_CARDS_PER_GATE = 1
            const val MAX_CARDS_PER_GATE = 100
            const val MAX_NEW_PER_DAY = 200
            const val MAX_REVIEW_PER_DAY = 2000
            const val MAX_OVERLAY_INTERVAL_MINUTES = MAX_GATE_TIMING_MINUTES
        }
    }
