package com.procrastilearn.app.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.lazy.itemsIndexed
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.procrastilearn.app.overlay.theme.NEW_BADGE_TEXT

@Composable
internal fun StudyWidgetText(
    state: StudyWidgetUiState.Card,
    modifier: GlanceModifier = GlanceModifier,
) {
    val itemModifier = GlanceModifier.fillMaxWidth().padding(horizontal = 6.dp)
    LazyColumn(modifier = modifier.fillMaxWidth()) {
        if (state.isNew) {
            item {
                Text(
                    text = NEW_BADGE_TEXT,
                    modifier = itemModifier,
                    style =
                        TextStyle(
                            color = overlayColor { it.newBadgeColor },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.End,
                        ),
                )
            }
        }
        items(state.promptLines) { line ->
            Text(
                text = line,
                modifier = itemModifier,
                style =
                    TextStyle(
                        color = overlayColor { it.titleColor },
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    ),
            )
        }
        if (state.revealed) {
            itemsIndexed(state.answerLines) { index, line ->
                Text(
                    text = line,
                    modifier = itemModifier.padding(top = if (index == 0) 6.dp else 0.dp),
                    style =
                        TextStyle(
                            color = overlayColor { it.translationText },
                            fontSize = 16.sp,
                        ),
                )
            }
        }
    }
}
