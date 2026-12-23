package com.procrastilearn.app.ui.screens.settings.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Memory
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.procrastilearn.app.R
import com.procrastilearn.app.data.local.prefs.OpenAiModelDefaults
import com.procrastilearn.app.ui.theme.MyApplicationTheme

@Composable
fun OpenAiModelSettingsItem(
    model: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EditableSettingsItem(
        title = stringResource(R.string.settings_openai_model_title),
        supportingText = model,
        icon = Icons.Default.Memory,
        onClick = onClick,
        modifier = modifier,
    )
}

@Preview(showBackground = true)
@Composable
private fun OpenAiModelSettingsItemPreview() {
    MyApplicationTheme {
        OpenAiModelSettingsItem(model = OpenAiModelDefaults.MODEL_ID, onClick = {})
    }
}
