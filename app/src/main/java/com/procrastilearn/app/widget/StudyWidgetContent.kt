package com.procrastilearn.app.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.procrastilearn.app.MainActivity
import com.procrastilearn.app.R

@Composable
internal fun StudyWidgetContent(
    state: StudyWidgetUiState,
    modifier: GlanceModifier = GlanceModifier,
) {
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(overlayColor { it.cardContainer })
                .cornerRadius(16.dp)
                .padding(8.dp),
    ) {
        when (state) {
            StudyWidgetUiState.Loading -> Unit
            StudyWidgetUiState.Empty -> StudyWidgetEmpty()
            is StudyWidgetUiState.Card ->
                Column(modifier = GlanceModifier.fillMaxSize()) {
                    StudyWidgetText(state, GlanceModifier.defaultWeight())
                    StudyWidgetButtons(state)
                }
        }
    }
}

@Composable
private fun StudyWidgetEmpty(modifier: GlanceModifier = GlanceModifier) {
    Box(
        modifier = modifier.fillMaxSize().clickable(actionStartActivity<MainActivity>()),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = LocalContext.current.getString(R.string.widget_nothing_to_review),
            style =
                TextStyle(
                    color = overlayColor { it.helpText },
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                ),
        )
    }
}
