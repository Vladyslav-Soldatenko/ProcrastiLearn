package com.procrastilearn.app.domain.model

data class WidgetState(
    val pinned: CardSnapshot? = null,
    val revealedAt: Long? = null,
)
