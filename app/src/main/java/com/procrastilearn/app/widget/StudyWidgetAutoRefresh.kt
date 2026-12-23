package com.procrastilearn.app.widget

import com.procrastilearn.app.data.local.database.AppDatabase
import com.procrastilearn.app.data.local.prefs.DayCountersStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

private const val SETTLE_MILLIS = 250L

@Singleton
class StudyWidgetAutoRefresh internal constructor(
    private val database: AppDatabase,
    private val dayCountersStore: DayCountersStore,
    private val controller: StudyWidgetController,
    private val scope: CoroutineScope,
) {
    @Inject
    constructor(
        database: AppDatabase,
        dayCountersStore: DayCountersStore,
        controller: StudyWidgetController,
    ) : this(database, dayCountersStore, controller, CoroutineScope(SupervisorJob() + Dispatchers.Default))

    fun start(): Job =
        scope.launch {
            changes().conflate().collect {
                delay(SETTLE_MILLIS)
                controller.refresh()
            }
        }

    private fun changes(): Flow<Unit> =
        merge(
            database.invalidationTracker.createFlow("vocabulary").map {},
            dayCountersStore.read().distinctUntilChanged().map {},
            dayCountersStore.readPolicy().distinctUntilChanged().map {},
        )
}
