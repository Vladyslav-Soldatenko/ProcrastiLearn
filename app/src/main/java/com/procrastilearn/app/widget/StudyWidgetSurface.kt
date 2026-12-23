package com.procrastilearn.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

interface StudyWidgetSurface {
    fun widgetIds(): IntArray

    suspend fun redraw(widgetIds: IntArray)
}

class GlanceStudyWidgetSurface
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) : StudyWidgetSurface {
        override fun widgetIds(): IntArray =
            AppWidgetManager
                .getInstance(context)
                ?.getAppWidgetIds(ComponentName(context, StudyWidgetReceiver::class.java))
                ?: intArrayOf()

        override suspend fun redraw(widgetIds: IntArray) {
            val manager = GlanceAppWidgetManager(context)
            val widget = StudyWidget()
            widgetIds.forEach { widget.update(context, manager.getGlanceIdBy(it)) }
        }
    }
