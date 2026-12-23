package com.procrastilearn.app.data.counter

import com.procrastilearn.app.domain.model.LearningPreferencesConfig

data class DayCounters(
    val yyyymmdd: Int, // e.g., 20250824
    val newShown: Int,
    val reviewShown: Int,
    val reviewsSinceLastNew: Int,
    val extraNewToday: Int = 0,
)

fun DayCounters.newRemaining(policy: LearningPreferencesConfig): Int =
    (policy.newPerDay + extraNewToday - newShown).coerceAtLeast(0)

fun DayCounters.reviewRemaining(policy: LearningPreferencesConfig): Int =
    (policy.reviewPerDay - reviewShown).coerceAtLeast(0)
