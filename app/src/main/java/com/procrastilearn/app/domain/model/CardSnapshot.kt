package com.procrastilearn.app.domain.model

data class CardSnapshot(
    val vocabularyId: Long,
    val direction: StudyDirection,
    val fsrsCardJson: String,
    val dueAt: Long,
)
