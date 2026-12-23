package com.procrastilearn.app.data.local.prefs

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.procrastilearn.app.domain.model.AiReasoningEffort
import com.procrastilearn.app.domain.model.AiTranslationDirection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OpenAiPreferencesStore
    @Inject
    constructor(
        studyPreferences: StudyPreferencesDataStore,
    ) {
        private val ds = studyPreferences.ds

        private object K {
            val OPENAI_API_KEY = stringPreferencesKey("openai_api_key")
            val USE_AI_TRANSLATION = booleanPreferencesKey("use_ai_translation")
            val OPENAI_PROMPT = stringPreferencesKey("openai_prompt")
            val OPENAI_REVERSE_PROMPT = stringPreferencesKey("openai_reverse_prompt")
            val AI_TRANSLATION_DIRECTION = stringPreferencesKey("ai_translation_direction")
            val OPENAI_MODEL = stringPreferencesKey("openai_model")
            val OPENAI_REASONING_EFFORT = stringPreferencesKey("openai_reasoning_effort")
        }

        fun readOpenAiApiKey(): Flow<String?> = ds.data.map { p -> p[K.OPENAI_API_KEY] }

        suspend fun setOpenAiApiKey(value: String) {
            ds.edit { it[K.OPENAI_API_KEY] = value }
        }

        fun readOpenAiModel(): Flow<String> = ds.data.map { p -> p[K.OPENAI_MODEL] ?: OpenAiModelDefaults.MODEL_ID }

        suspend fun setOpenAiModel(value: String) {
            setOverride(K.OPENAI_MODEL, value, default = OpenAiModelDefaults.MODEL_ID)
        }

        fun readOpenAiReasoningEffort(): Flow<AiReasoningEffort> =
            ds.data.map { p ->
                AiReasoningEffort.entries.firstOrNull { it.name == p[K.OPENAI_REASONING_EFFORT] }
                    ?: AiReasoningEffort.DEFAULT
            }

        suspend fun setOpenAiReasoningEffort(value: AiReasoningEffort) {
            ds.edit { prefs ->
                if (value == AiReasoningEffort.DEFAULT) {
                    prefs.remove(K.OPENAI_REASONING_EFFORT)
                } else {
                    prefs[K.OPENAI_REASONING_EFFORT] = value.name
                }
            }
        }

        fun readOpenAiPrompt(): Flow<String> =
            ds.data.map { p ->
                p[K.OPENAI_PROMPT]
                    ?: OpenAiPromptDefaults.translationPrompt
            }

        suspend fun setOpenAiPrompt(value: String) {
            setOverride(K.OPENAI_PROMPT, value, default = OpenAiPromptDefaults.translationPrompt)
        }

        fun readOpenAiReversePrompt(): Flow<String> =
            ds.data.map { p ->
                p[K.OPENAI_REVERSE_PROMPT]
                    ?: OpenAiPromptDefaults.reverseTranslationPrompt
            }

        suspend fun setOpenAiReversePrompt(value: String) {
            setOverride(K.OPENAI_REVERSE_PROMPT, value, default = OpenAiPromptDefaults.reverseTranslationPrompt)
        }

        fun readAiTranslationDirection(): Flow<AiTranslationDirection> =
            ds.data.map { p ->
                val stored = p[K.AI_TRANSLATION_DIRECTION] ?: AiTranslationDirection.TARGET_TO_NATIVE.name
                runCatching {
                    AiTranslationDirection.valueOf(
                        stored,
                    )
                }.getOrDefault(AiTranslationDirection.TARGET_TO_NATIVE)
            }

        suspend fun setAiTranslationDirection(value: AiTranslationDirection) {
            ds.edit { it[K.AI_TRANSLATION_DIRECTION] = value.name }
        }

        fun readUseAiForTranslation(): Flow<Boolean> = ds.data.map { p -> p[K.USE_AI_TRANSLATION] ?: false }

        suspend fun setUseAiForTranslation(value: Boolean) {
            ds.edit { it[K.USE_AI_TRANSLATION] = value }
        }

        private suspend fun setOverride(
            key: Preferences.Key<String>,
            value: String,
            default: String,
        ) {
            ds.edit { prefs ->
                val trimmed = value.trim()
                if (trimmed.isEmpty() || trimmed == default) {
                    prefs.remove(key)
                } else {
                    prefs[key] = trimmed
                }
            }
        }
    }
