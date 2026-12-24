package com.procrastilearn.app.domain.usecase

import com.procrastilearn.app.data.local.prefs.WidgetStateStore
import com.procrastilearn.app.data.time.TimeTicker
import com.procrastilearn.app.domain.model.CardSnapshot
import javax.inject.Inject

class RevealWidgetCardUseCase
    @Inject
    constructor(
        private val widgetStateStore: WidgetStateStore,
        private val timeTicker: TimeTicker,
    ) {
        suspend operator fun invoke(snapshot: CardSnapshot) {
            widgetStateStore.reveal(snapshot, timeTicker.now())
        }

        suspend fun hideAll() {
            widgetStateStore.hide()
        }
    }
