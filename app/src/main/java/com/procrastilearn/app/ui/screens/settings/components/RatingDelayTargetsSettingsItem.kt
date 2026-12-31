package com.procrastilearn.app.ui.screens.settings.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Layers
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.procrastilearn.app.R
import com.procrastilearn.app.domain.model.RatingDelayTargets
import com.procrastilearn.app.ui.theme.MyApplicationTheme

@Composable
fun RatingDelayTargetsSettingsItem(
    targets: RatingDelayTargets,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EditableSettingsItem(
        title = stringResource(R.string.settings_rating_delay_targets_headline),
        supportingText = stringResource(targets.summaryResId()),
        icon = Icons.Default.Layers,
        onClick = onClick,
        modifier = modifier,
    )
}

private fun RatingDelayTargets.summaryResId(): Int =
    when {
        overlay && widget -> R.string.settings_rating_delay_targets_both
        overlay -> R.string.settings_rating_delay_targets_overlay_only
        else -> R.string.settings_rating_delay_targets_widget_only
    }

@Preview(showBackground = true)
@Composable
private fun RatingDelayTargetsSettingsItemPreview() {
    MyApplicationTheme {
        RatingDelayTargetsSettingsItem(
            targets = RatingDelayTargets(),
            onClick = {},
        )
    }
}
