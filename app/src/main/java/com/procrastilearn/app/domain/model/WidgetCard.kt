package com.procrastilearn.app.domain.model

data class WidgetCard(
    val item: VocabularyItem,
    val snapshot: CardSnapshot,
    val revealedAt: Long?,
    val ratingLockMillis: Long = 0L,
)
