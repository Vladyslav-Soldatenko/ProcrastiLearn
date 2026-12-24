package com.procrastilearn.app.widget

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent

class StudyWidget : GlanceAppWidget() {
    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val controller = context.studyWidgetController()
        controller.load()
        provideContent {
            val state by controller.state.collectAsState()
            StudyWidgetContent(state)
        }
    }
}
