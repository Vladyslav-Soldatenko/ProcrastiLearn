package com.procrastilearn.app.ui.screens.settings.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.procrastilearn.app.R
import com.procrastilearn.app.data.local.prefs.OpenAiPromptDefaults
import com.procrastilearn.app.ui.theme.MyApplicationTheme

@Composable
fun OpenAiReversePromptSettingsItem(
    prompt: String,
    nativeLanguageCode: String,
    targetLanguageCode: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val supporting =
        if (prompt == OpenAiPromptDefaults.reverseTranslationPrompt) {
            stringResource(R.string.settings_openai_reverse_prompt_default, nativeLanguageCode, targetLanguageCode)
        } else {
            stringResource(R.string.settings_openai_reverse_prompt_custom, nativeLanguageCode, targetLanguageCode)
        }

    EditableSettingsItem(
        title =
            stringResource(
                R.string.settings_openai_reverse_prompt_title,
                nativeLanguageCode,
                targetLanguageCode,
            ),
        supportingText = supporting,
        icon = Icons.Default.SmartToy,
        onClick = onClick,
        modifier = modifier,
    )
}

@Preview(showBackground = true)
@Composable
private fun OpenAiReversePromptSettingsItemPreview() {
    MyApplicationTheme {
        OpenAiReversePromptSettingsItem(
            prompt = OpenAiPromptDefaults.reverseTranslationPrompt,
            nativeLanguageCode = "EN",
            targetLanguageCode = "RU",
            onClick = {},
        )
    }
}
