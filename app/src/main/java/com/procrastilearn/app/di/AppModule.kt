package com.procrastilearn.app.di

import com.procrastilearn.app.data.AppRepository
import com.procrastilearn.app.data.AppRepositoryImpl
import com.procrastilearn.app.data.parser.anki.AnkiApkgVocabularyParser
import com.procrastilearn.app.data.parser.json.JsonVocabularyParser
import com.procrastilearn.app.data.repository.AppPreferencesRepositoryImpl
import com.procrastilearn.app.data.repository.PendingWordRepositoryImpl
import com.procrastilearn.app.data.repository.VocabularyRepositoryImpl
import com.procrastilearn.app.data.time.RealTimeTicker
import com.procrastilearn.app.data.time.TimeTicker
import com.procrastilearn.app.data.translation.AiTranslationProvider
import com.procrastilearn.app.data.translation.OpenAiTranslationProvider
import com.procrastilearn.app.domain.parser.VocabularyParser
import com.procrastilearn.app.domain.repository.AppPreferencesRepository
import com.procrastilearn.app.domain.repository.PendingWordRepository
import com.procrastilearn.app.domain.repository.VocabularyCatalogRepository
import com.procrastilearn.app.domain.repository.VocabularyStudyRepository
import com.procrastilearn.app.widget.GlanceStudyWidgetSurface
import com.procrastilearn.app.widget.StudyWidgetSurface
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {
    @Binds
    @Singleton
    abstract fun bindAppRepository(impl: AppRepositoryImpl): AppRepository

    @Binds
    @Singleton
    abstract fun bindVocabularyCatalogRepository(impl: VocabularyRepositoryImpl): VocabularyCatalogRepository

    @Binds
    @Singleton
    abstract fun bindVocabularyStudyRepository(impl: VocabularyRepositoryImpl): VocabularyStudyRepository

    @Binds
    @Singleton
    abstract fun bindAppPreferencesRepository(impl: AppPreferencesRepositoryImpl): AppPreferencesRepository

    @Binds
    @Singleton
    abstract fun bindAiTranslationProvider(impl: OpenAiTranslationProvider): AiTranslationProvider

    @Binds
    @Singleton
    abstract fun bindPendingWordRepository(impl: PendingWordRepositoryImpl): PendingWordRepository

    @Binds
    @Singleton
    abstract fun bindTimeTicker(impl: RealTimeTicker): TimeTicker

    @Binds
    abstract fun bindStudyWidgetSurface(impl: GlanceStudyWidgetSurface): StudyWidgetSurface

    @Binds
    @IntoSet
    abstract fun bindAnkiApkgParser(impl: AnkiApkgVocabularyParser): VocabularyParser

    @Binds
    @IntoSet
    abstract fun bindJsonParser(impl: JsonVocabularyParser): VocabularyParser

    companion object {
        @Provides
        @Singleton
        fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO
    }
}
