package com.procrastilearn.app.ui.screens.settings.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.procrastilearn.app.R
import com.procrastilearn.app.domain.model.AiReasoningEffort
import com.procrastilearn.app.ui.theme.MyApplicationTheme

@Composable
fun OpenAiReasoningEffortSettingsItem(
    effort: AiReasoningEffort,
    onEffortSelect: (AiReasoningEffort) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        ListItem(
            headlineContent = { Text(stringResource(R.string.settings_openai_reasoning_effort_title)) },
            supportingContent = {
                Text(
                    effortLabel(effort),
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            leadingContent = {
                Icon(
                    imageVector = Icons.Default.Psychology,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            trailingContent = {
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            modifier =
                Modifier
                    .clickable { expanded = true }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .fillMaxWidth(),
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            AiReasoningEffort.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(effortLabel(option)) },
                    trailingIcon =
                        if (option == effort) {
                            { Icon(imageVector = Icons.Default.Check, contentDescription = null) }
                        } else {
                            null
                        },
                    onClick = {
                        expanded = false
                        onEffortSelect(option)
                    },
                )
            }
        }
    }
}

@Composable
private fun effortLabel(effort: AiReasoningEffort): String =
    effort.apiValue ?: stringResource(R.string.settings_openai_reasoning_effort_not_sent)

@Preview(showBackground = true)
@Composable
private fun OpenAiReasoningEffortSettingsItemPreview() {
    MyApplicationTheme {
        OpenAiReasoningEffortSettingsItem(effort = AiReasoningEffort.DEFAULT, onEffortSelect = {})
    }
}
