package com.procrastilearn.app.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.action.ActionCallback
import com.procrastilearn.app.domain.model.CardSnapshot
import com.procrastilearn.app.domain.model.StudyDirection
import io.github.openspacedrepetition.Rating

internal val VocabularyIdKey = ActionParameters.Key<Long>("vocabulary_id")
internal val DirectionKey = ActionParameters.Key<String>("direction")
internal val FsrsCardJsonKey = ActionParameters.Key<String>("fsrs_card_json")
internal val DueAtKey = ActionParameters.Key<Long>("due_at")
internal val RatingKey = ActionParameters.Key<String>("rating")

internal fun revealParameters(snapshot: CardSnapshot): ActionParameters =
    actionParametersOf(
        VocabularyIdKey to snapshot.vocabularyId,
        DirectionKey to snapshot.direction.name,
        FsrsCardJsonKey to snapshot.fsrsCardJson,
        DueAtKey to snapshot.dueAt,
    )

internal fun rateParameters(
    snapshot: CardSnapshot,
    rating: Rating,
): ActionParameters =
    actionParametersOf(
        VocabularyIdKey to snapshot.vocabularyId,
        DirectionKey to snapshot.direction.name,
        FsrsCardJsonKey to snapshot.fsrsCardJson,
        DueAtKey to snapshot.dueAt,
        RatingKey to rating.name,
    )

internal fun ActionParameters.toCardSnapshot(): CardSnapshot? {
    val vocabularyId = this[VocabularyIdKey] ?: return null
    val direction = StudyDirection.entries.firstOrNull { it.name == this[DirectionKey] } ?: return null
    return CardSnapshot(vocabularyId, direction, this[FsrsCardJsonKey].orEmpty(), this[DueAtKey] ?: 0L)
}

class RevealCardAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val snapshot = parameters.toCardSnapshot() ?: return
        context.studyWidgetController().reveal(snapshot)
    }
}

class RateCardAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val snapshot = parameters.toCardSnapshot() ?: return
        val rating = Rating.entries.firstOrNull { it.name == parameters[RatingKey] } ?: return
        context.studyWidgetController().rate(snapshot, rating)
    }
}
