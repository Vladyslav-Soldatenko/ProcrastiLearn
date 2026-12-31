package com.procrastilearn.app.domain.model

enum class MixMode { MIX, REVIEWS_FIRST, NEW_FIRST }

enum class NewCardOrder { RANDOM, SEQUENTIAL }

enum class StudyDirectionMode { FORWARD, BACKWARD, BIDIRECTIONAL }

val StudyDirectionMode.includesForward: Boolean get() = this != StudyDirectionMode.BACKWARD
val StudyDirectionMode.includesBackward: Boolean get() = this != StudyDirectionMode.FORWARD
val StudyDirectionMode.isBackwardOnly: Boolean get() = this == StudyDirectionMode.BACKWARD

const val DEFAULT_MAXIMUM_INTERVAL_DAYS = 365
const val MIN_MAXIMUM_INTERVAL_DAYS = 1
const val MAX_MAXIMUM_INTERVAL_DAYS = 36_500

data class LearningPreferencesConfig(
    val newPerDay: Int = 20,
    val reviewPerDay: Int = 200,
    val maximumIntervalDays: Int = DEFAULT_MAXIMUM_INTERVAL_DAYS,
    val mixMode: MixMode = MixMode.MIX, // MIX | REVIEWS_FIRST | NEW_FIRST
    val overlayInterval: Int = 0,
    val gateCooldownMinutes: Int = 0,
    val studyDirectionMode: StudyDirectionMode = StudyDirectionMode.FORWARD,
    val ratingDelaySeconds: Int = 0,
    val newCardOrder: NewCardOrder = NewCardOrder.SEQUENTIAL,
    val cardsPerGate: Int = 1,
    val ratingDelayTargets: RatingDelayTargets = RatingDelayTargets(),
)

val LearningPreferencesConfig.overlayRatingDelaySeconds: Int
    get() = if (ratingDelayTargets.overlay) ratingDelaySeconds else 0

val LearningPreferencesConfig.widgetRatingDelaySeconds: Int
    get() = if (ratingDelayTargets.widget) ratingDelaySeconds else 0

data class StudySelectionPolicy(
    val newPerDay: Int,
    val reviewPerDay: Int,
    val maximumIntervalDays: Int,
    val mixMode: MixMode,
    val studyDirectionMode: StudyDirectionMode,
    val newCardOrder: NewCardOrder,
)

fun LearningPreferencesConfig.toStudySelectionPolicy(): StudySelectionPolicy =
    StudySelectionPolicy(
        newPerDay = newPerDay,
        reviewPerDay = reviewPerDay,
        maximumIntervalDays = maximumIntervalDays,
        mixMode = mixMode,
        studyDirectionMode = studyDirectionMode,
        newCardOrder = newCardOrder,
    )

fun LearningPreferencesConfig.toGateTimingSettings(): GateTimingSettings =
    GateTimingSettings(
        cooldownMinutes = gateCooldownMinutes,
        repeatIntervalMinutes = overlayInterval,
    )
