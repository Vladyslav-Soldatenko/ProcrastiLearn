package com.procrastilearn.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
fun rememberStudyWidgetPinAction(): (() -> Unit)? {
    val context = LocalContext.current
    return remember(context) { if (context.canPinStudyWidget()) context::requestStudyWidgetPin else null }
}

fun Context.canPinStudyWidget(): Boolean = AppWidgetManager.getInstance(this)?.isRequestPinAppWidgetSupported == true

fun Context.requestStudyWidgetPin() {
    AppWidgetManager
        .getInstance(this)
        ?.requestPinAppWidget(ComponentName(this, StudyWidgetReceiver::class.java), null, null)
}
