package com.procrastilearn.app.ui.screens.settings.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.procrastilearn.app.R
import com.procrastilearn.app.domain.model.RatingDelayTargets
import com.procrastilearn.app.ui.theme.MyApplicationTheme

@Composable
fun RatingDelayTargetsDialog(
    currentTargets: RatingDelayTargets,
    onConfirm: (RatingDelayTargets) -> Unit,
    onDismiss: () -> Unit,
) {
    var targets by remember { mutableStateOf(currentTargets) }
    val hasSelection = targets.overlay || targets.widget

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_rating_delay_targets_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                TargetRow(
                    label = stringResource(R.string.settings_rating_delay_targets_overlay),
                    description = stringResource(R.string.settings_rating_delay_targets_overlay_desc),
                    checked = targets.overlay,
                    onCheckedChange = { targets = targets.copy(overlay = it) },
                )
                TargetRow(
                    label = stringResource(R.string.settings_rating_delay_targets_widget),
                    description = stringResource(R.string.settings_rating_delay_targets_widget_desc),
                    checked = targets.widget,
                    onCheckedChange = { targets = targets.copy(widget = it) },
                )
                if (!hasSelection) {
                    Text(
                        text = stringResource(R.string.settings_rating_delay_targets_none_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(targets) },
                enabled = hasSelection,
            ) {
                Text(stringResource(R.string.action_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun TargetRow(
    label: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
                .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Spacer(Modifier.width(16.dp))
        Column {
            Text(text = label, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RatingDelayTargetsDialogPreview() {
    MyApplicationTheme {
        RatingDelayTargetsDialog(
            currentTargets = RatingDelayTargets(),
            onConfirm = {},
            onDismiss = {},
        )
    }
}
