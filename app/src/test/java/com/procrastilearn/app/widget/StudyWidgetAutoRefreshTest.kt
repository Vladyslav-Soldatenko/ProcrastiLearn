package com.procrastilearn.app.widget

import com.procrastilearn.app.domain.model.MixMode
import com.procrastilearn.app.domain.model.RatingDelayTargets
import com.procrastilearn.app.domain.model.StudyDirectionMode
import com.procrastilearn.app.testing.WidgetTestEnvironment
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StudyWidgetAutoRefreshTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private lateinit var env: WidgetTestEnvironment
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val refreshes = Channel<Unit>(Channel.UNLIMITED)

    @Before
    fun setUp() {
        env = WidgetTestEnvironment(temporaryFolder.root)
        val controller = mockk<StudyWidgetController>()
        coEvery { controller.refresh() } coAnswers { refreshes.send(Unit) }
        runBlocking { env.startToday() }
        StudyWidgetAutoRefresh(env.database, env.counters, controller, scope).start()
        runBlocking { awaitQuiet() }
    }

    @After
    fun tearDown() {
        scope.cancel()
        env.close()
    }

    private suspend fun awaitQuiet() {
        withTimeout(TIMEOUT_MILLIS) { refreshes.receive() }
        do {
            val more = withTimeoutOrNull(QUIET_MILLIS) { refreshes.receive() }
        } while (more != null)
    }

    private fun assertRefreshesAfter(change: suspend () -> Unit) =
        runBlocking {
            change()
            awaitQuiet()
        }

    @Test
    fun `an added word refreshes the widget`() =
        assertRefreshesAfter {
            env.addNewCard("Haus")
        }

    @Test
    fun `a card rated elsewhere refreshes the widget`() {
        val id = runBlocking { env.addDueCard("Haus") }
        runBlocking { awaitQuiet() }

        assertRefreshesAfter { env.repository.reviewVocabularyItem(id, io.github.openspacedrepetition.Rating.GOOD) }
    }

    @Test
    fun `a counter change refreshes the widget`() =
        assertRefreshesAfter {
            env.counters.markNewShown()
        }

    @Test
    fun `a daily limit change refreshes the widget`() =
        assertRefreshesAfter {
            env.counters.setNewPerDay(3)
        }

    @Test
    fun `a study setting change refreshes the widget`() {
        assertRefreshesAfter { env.counters.setStudyDirectionMode(StudyDirectionMode.FORWARD) }
        assertRefreshesAfter { env.counters.setMixMode(MixMode.NEW_FIRST) }
        assertRefreshesAfter { env.counters.setRatingDelaySeconds(4) }
    }

    @Test
    fun `a rating delay target change refreshes the widget`() =
        assertRefreshesAfter {
            env.counters.setRatingDelayTargets(RatingDelayTargets(widget = false))
        }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
        const val QUIET_MILLIS = 800L
    }
}
