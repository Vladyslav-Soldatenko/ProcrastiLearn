package com.procrastilearn.app.widget

import android.content.Context
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface StudyWidgetEntryPoint {
    fun studyWidgetController(): StudyWidgetController
}

internal fun Context.studyWidgetController(): StudyWidgetController =
    EntryPointAccessors
        .fromApplication(applicationContext, StudyWidgetEntryPoint::class.java)
        .studyWidgetController()
