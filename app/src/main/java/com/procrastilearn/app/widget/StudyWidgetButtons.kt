package com.procrastilearn.app.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.procrastilearn.app.R
import com.procrastilearn.app.domain.model.CardSnapshot
import com.procrastilearn.app.overlay.theme.RatingStyle

@Composable
internal fun StudyWidgetButtons(
    state: StudyWidgetUiState.Card,
    modifier: GlanceModifier = GlanceModifier,
) {
    if (state.revealed) {
        RatingButtons(state, modifier)
    } else {
        RevealButton(state.snapshot, modifier)
    }
}

@Composable
private fun RevealButton(
    snapshot: CardSnapshot,
    modifier: GlanceModifier = GlanceModifier,
) {
    WidgetButton(
        text = LocalContext.current.getString(R.string.learning_show_translation),
        container = overlayColor { it.innerCardContainer },
        content = overlayColor { it.showButtonContent },
        onClick = actionRunCallback<RevealCardAction>(revealParameters(snapshot)),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun RatingButtons(
    state: StudyWidgetUiState.Card,
    modifier: GlanceModifier = GlanceModifier,
) {
    val context = LocalContext.current
    Row(modifier = modifier.fillMaxWidth().padding(top = 4.dp)) {
        RatingStyle.entries.forEachIndexed { index, style ->
            if (index > 0) Spacer(modifier = GlanceModifier.width(4.dp))
            WidgetButton(
                text = context.getString(style.label),
                container = overlayColor { if (state.ratingLocked) it.disabledContainer else style.container(it) },
                content = overlayColor { if (state.ratingLocked) it.disabledContent else style.content(it) },
                onClick = actionRunCallback<RateCardAction>(rateParameters(state.snapshot, style.rating)),
                modifier = GlanceModifier.defaultWeight(),
            )
        }
    }
}

@Composable
private fun WidgetButton(
    text: String,
    container: ColorProvider,
    content: ColorProvider,
    onClick: Action,
    modifier: GlanceModifier = GlanceModifier,
) {
    Box(
        modifier =
            modifier
                .height(48.dp)
                .background(container)
                .cornerRadius(12.dp)
                .clickable(onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            maxLines = 2,
            style =
                TextStyle(
                    color = content,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                ),
        )
    }
}
