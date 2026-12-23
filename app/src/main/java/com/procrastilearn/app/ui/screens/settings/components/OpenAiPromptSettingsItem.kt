package com.procrastilearn.app.ui.screens.settings.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.procrastilearn.app.R
import com.procrastilearn.app.data.local.prefs.OpenAiPromptDefaults

@Composable
fun OpenAiPromptSettingsItem(
    prompt: String,
    nativeLanguageCode: String,
    targetLanguageCode: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val supporting =
        if (prompt == OpenAiPromptDefaults.translationPrompt) {
            stringResource(R.string.settings_openai_prompt_default, targetLanguageCode, nativeLanguageCode)
        } else {
            stringResource(R.string.settings_openai_prompt_custom, targetLanguageCode, nativeLanguageCode)
        }

    EditableSettingsItem(
        title = stringResource(R.string.settings_openai_prompt_title, targetLanguageCode, nativeLanguageCode),
        supportingText = supporting,
        icon = Icons.Default.SmartToy,
        onClick = onClick,
        modifier = modifier,
    )
}
