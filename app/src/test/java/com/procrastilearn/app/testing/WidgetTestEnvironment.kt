package com.procrastilearn.app.testing

import android.content.Context
import android.content.ContextWrapper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.procrastilearn.app.data.local.database.AppDatabase
import com.procrastilearn.app.data.local.entity.VocabularyEntity
import com.procrastilearn.app.data.local.prefs.DayCountersStore
import com.procrastilearn.app.data.local.prefs.StudyPreferencesDataStore
import com.procrastilearn.app.data.local.prefs.WidgetStateStore
import com.procrastilearn.app.data.repository.FsrsSchedulerFactory
import com.procrastilearn.app.data.repository.VocabularyRepositoryImpl
import com.procrastilearn.app.data.repository.todayStamp
import com.procrastilearn.app.data.time.TimeTicker
import com.procrastilearn.app.domain.usecase.GetNextVocabularyItemUseCase
import com.procrastilearn.app.domain.usecase.RateWidgetCardUseCase
import com.procrastilearn.app.domain.usecase.ResolveWidgetCardUseCase
import com.procrastilearn.app.domain.usecase.RevealWidgetCardUseCase
import io.github.openspacedrepetition.Card
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import java.io.File

class FakeTimeTicker(
    var currentMillis: Long = 1_000_000L,
) : TimeTicker {
    override fun nowTicks() = emptyFlow<Long>()

    override fun now(): Long = currentMillis
}

class WidgetTestEnvironment(
    filesRoot: File,
) {
    val context: Context =
        object : ContextWrapper(ApplicationProvider.getApplicationContext()) {
            override fun getFilesDir(): File = filesRoot

            override fun getApplicationContext(): Context = this
        }
    val database =
        Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    val counters = DayCountersStore(StudyPreferencesDataStore(context))
    val repository = VocabularyRepositoryImpl(database, FsrsSchedulerFactory(), counters)
    val clock = FakeTimeTicker()

    private var stateScope = newScope()
    var stateStore = WidgetStateStore(context, stateScope)
        private set

    val resolve
        get() =
            ResolveWidgetCardUseCase(
                repository,
                GetNextVocabularyItemUseCase(repository),
                stateStore,
                counters,
                clock,
            )
    val reveal get() = RevealWidgetCardUseCase(stateStore, clock)
    val rate get() = RateWidgetCardUseCase(repository, stateStore, counters, clock)

    suspend fun restartStateStore() {
        stateScope.coroutineContext.job.cancelAndJoin()
        stateScope = newScope()
        stateStore = WidgetStateStore(context, stateScope)
    }

    suspend fun addNewCard(
        word: String,
        translation: String = "$word translation",
        bidirectional: Boolean = false,
    ): Long =
        database.vocabularyDao().insertVocabulary(
            VocabularyEntity(
                word = word,
                translation = translation,
                bidirectional = bidirectional,
                position = database.vocabularyDao().getMaxPosition() + 1,
            ),
        )

    suspend fun addDueCard(
        word: String,
        dueAt: Long = System.currentTimeMillis() - 60_000L,
        bidirectional: Boolean = false,
        backwardDueAt: Long = 0L,
    ): Long =
        database.vocabularyDao().insertVocabulary(
            VocabularyEntity(
                word = word,
                translation = "$word translation",
                fsrsCardJson = Card.builder().build().toJson(),
                fsrsDueAt = dueAt,
                bidirectional = bidirectional,
                backwardFsrsDueAt = backwardDueAt,
                position = database.vocabularyDao().getMaxPosition() + 1,
            ),
        )

    suspend fun entity(id: Long): VocabularyEntity = checkNotNull(database.vocabularyDao().getVocabularyById(id))

    suspend fun startToday() = counters.resetFor(todayStamp())

    suspend fun dayCounters() = counters.read().first()

    fun close() {
        stateScope.coroutineContext.job.cancel()
        database.close()
    }

    private fun newScope() = CoroutineScope(SupervisorJob() + Dispatchers.IO)
}
