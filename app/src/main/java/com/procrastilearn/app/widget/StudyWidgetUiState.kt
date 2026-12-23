package com.procrastilearn.app.widget

import com.procrastilearn.app.domain.model.CardSnapshot

sealed interface StudyWidgetUiState {
    data object Loading : StudyWidgetUiState

    data object Empty : StudyWidgetUiState

    data class Card(
        val snapshot: CardSnapshot,
        val promptLines: List<String>,
        val answerLines: List<String>,
        val isNew: Boolean,
        val revealed: Boolean,
        val ratingLocked: Boolean,
    ) : StudyWidgetUiState
}
