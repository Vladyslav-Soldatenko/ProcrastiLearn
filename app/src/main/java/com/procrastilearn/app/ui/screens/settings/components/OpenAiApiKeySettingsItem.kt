package com.procrastilearn.app.ui.screens.settings.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.procrastilearn.app.R

@Composable
fun OpenAiApiKeySettingsItem(
    apiKey: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val supporting =
        if (apiKey.isNullOrBlank()) {
            stringResource(R.string.settings_openai_api_key_not_set)
        } else {
            stringResource(R.string.settings_openai_api_key_set)
        }

    EditableSettingsItem(
        title = stringResource(R.string.settings_openai_api_key_title),
        supportingText = supporting,
        icon = Icons.Default.VpnKey,
        onClick = onClick,
        modifier = modifier,
    )
}
