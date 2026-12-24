package com.procrastilearn.app.data.local.prefs

import android.content.Context
import androidx.datastore.dataStoreFile
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.procrastilearn.app.domain.model.CardSnapshot
import com.procrastilearn.app.domain.model.StudyDirection
import com.procrastilearn.app.domain.model.WidgetState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WidgetStateStore internal constructor(
    context: Context,
    scope: CoroutineScope,
) {
    private val dataStore =
        PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { context.dataStoreFile("widget_state.preferences_pb") },
        )

    @Inject
    constructor(
        @ApplicationContext context: Context,
    ) : this(context, CoroutineScope(SupervisorJob() + Dispatchers.IO))

    private object K {
        val VOCABULARY_ID = longPreferencesKey("vocabulary_id")
        val DIRECTION = stringPreferencesKey("direction")
        val FSRS_CARD_JSON = stringPreferencesKey("fsrs_card_json")
        val DUE_AT = longPreferencesKey("due_at")
        val REVEALED_AT = longPreferencesKey("revealed_at")
    }

    suspend fun read(): WidgetState = dataStore.data.first().toWidgetState()

    suspend fun pin(snapshot: CardSnapshot) {
        dataStore.edit { preferences ->
            preferences[K.VOCABULARY_ID] = snapshot.vocabularyId
            preferences[K.DIRECTION] = snapshot.direction.name
            preferences[K.FSRS_CARD_JSON] = snapshot.fsrsCardJson
            preferences[K.DUE_AT] = snapshot.dueAt
            preferences.remove(K.REVEALED_AT)
        }
    }

    suspend fun reveal(
        snapshot: CardSnapshot,
        revealedAt: Long,
    ) {
        dataStore.edit { preferences ->
            val state = preferences.toWidgetState()
            if (state.pinned == snapshot && state.revealedAt == null) {
                preferences[K.REVEALED_AT] = revealedAt
            }
        }
    }

    suspend fun hide() {
        dataStore.edit { it.remove(K.REVEALED_AT) }
    }

    suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    private fun Preferences.toWidgetState(): WidgetState {
        val vocabularyId = this[K.VOCABULARY_ID] ?: return WidgetState()
        val direction =
            StudyDirection.entries.firstOrNull { it.name == this[K.DIRECTION] } ?: return WidgetState()
        return WidgetState(
            pinned =
                CardSnapshot(
                    vocabularyId = vocabularyId,
                    direction = direction,
                    fsrsCardJson = this[K.FSRS_CARD_JSON].orEmpty(),
                    dueAt = this[K.DUE_AT] ?: 0L,
                ),
            revealedAt = this[K.REVEALED_AT],
        )
    }
}
