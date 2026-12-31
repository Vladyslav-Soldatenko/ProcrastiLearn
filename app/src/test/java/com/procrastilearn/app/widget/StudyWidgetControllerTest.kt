package com.procrastilearn.app.widget

import com.google.common.truth.Truth.assertThat
import com.procrastilearn.app.domain.model.RatingDelayTargets
import com.procrastilearn.app.domain.usecase.ResolveWidgetCardUseCase
import com.procrastilearn.app.testing.WidgetTestEnvironment
import io.github.openspacedrepetition.Rating
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StudyWidgetControllerTest {
    private class FakeSurface(
        var ids: IntArray = intArrayOf(7),
    ) : StudyWidgetSurface {
        val redraws = mutableListOf<List<Int>>()
        var failure: RuntimeException? = null

        override fun widgetIds(): IntArray = ids

        override suspend fun redraw(widgetIds: IntArray) {
            failure?.let { throw it }
            redraws += widgetIds.toList()
        }
    }

    private val StudyWidgetController.card: StudyWidgetUiState.Card
        get() = state.value as StudyWidgetUiState.Card

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private lateinit var env: WidgetTestEnvironment
    private val surface = FakeSurface()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Before
    fun setUp() {
        env = WidgetTestEnvironment(temporaryFolder.root)
        runBlocking { env.startToday() }
    }

    @After
    fun tearDown() {
        scope.cancel()
        env.close()
    }

    private fun controller(resolve: ResolveWidgetCardUseCase = env.resolve) =
        StudyWidgetController(
            resolveWidgetCard = resolve,
            revealWidgetCard = env.reveal,
            rateWidgetCard = env.rate,
            surface = surface,
            scope = scope,
        )

    @Test
    fun `starts out loading`() {
        assertThat(controller().state.value).isEqualTo(StudyWidgetUiState.Loading)
    }

    @Test
    fun `without a widget on the home screen nothing is picked`() =
        runBlocking<Unit> {
            env.addNewCard("Haus")
            surface.ids = intArrayOf()

            controller().refresh()

            assertThat(env.stateStore.read().pinned).isNull()
            assertThat(surface.redraws).isEmpty()
        }

    @Test
    fun `refresh shows the next card and redraws every widget`() =
        runBlocking<Unit> {
            env.addNewCard("Haus", translation = "house\nbuilding")
            surface.ids = intArrayOf(7, 8)
            val controller = controller()

            controller.refresh()

            assertThat(controller.card.promptLines).containsExactly("Haus")
            assertThat(controller.card.answerLines).containsExactly("house", "building").inOrder()
            assertThat(controller.card.isNew).isTrue()
            assertThat(controller.card.revealed).isFalse()
            assertThat(controller.card.ratingLocked).isFalse()
            assertThat(surface.redraws).containsExactly(listOf(7, 8))
        }

    @Test
    fun `an empty deck shows the empty state`() =
        runBlocking<Unit> {
            val controller = controller()

            controller.refresh()

            assertThat(controller.state.value).isEqualTo(StudyWidgetUiState.Empty)
        }

    @Test
    fun `very long text is capped so the widget can still be sent to the launcher`() =
        runBlocking<Unit> {
            env.addNewCard("Haus", translation = "line\n".repeat(5_000))
            val controller = controller()

            controller.load()

            assertThat(controller.card.answerLines).hasSize(100)
            assertThat(controller.card.answerLines.sumOf { it.length }).isAtMost(8_000)
        }

    @Test
    fun `reveal shows the answer and rating moves to the next card`() =
        runBlocking<Unit> {
            val id = env.addNewCard("Haus")
            env.addNewCard("Baum")
            val controller = controller()
            controller.refresh()

            controller.reveal(controller.card.snapshot)
            assertThat(controller.card.revealed).isTrue()

            controller.rate(controller.card.snapshot, Rating.GOOD)

            assertThat(env.entity(id).correctCount).isEqualTo(1)
            assertThat(controller.card.promptLines).containsExactly("Baum")
            assertThat(controller.card.revealed).isFalse()
        }

    @Test
    fun `a stale tap shows the current card`() =
        runBlocking<Unit> {
            val id = env.addDueCard("first", dueAt = 1_000L)
            env.addDueCard("second", dueAt = 2_000L)
            val controller = controller()
            controller.refresh()
            controller.reveal(controller.card.snapshot)
            val stale = controller.card.snapshot
            env.repository.resetVocabularyProgress(env.repository.getVocabularyItemByWord("first")!!)

            controller.rate(stale, Rating.EASY)

            assertThat(env.entity(id).correctCount).isEqualTo(0)
            assertThat(controller.card.promptLines).containsExactly("second")
        }

    @Test
    fun `hiding the translation keeps the same card`() =
        runBlocking<Unit> {
            env.addNewCard("Haus")
            val controller = controller()
            controller.refresh()
            val snapshot = controller.card.snapshot
            controller.reveal(snapshot)

            controller.hideTranslation()

            assertThat(controller.card.snapshot).isEqualTo(snapshot)
            assertThat(controller.card.revealed).isFalse()
        }

    @Test
    fun `ratings are locked during the delay and unlock by themselves afterwards`() =
        runBlocking<Unit> {
            env.counters.setRatingDelaySeconds(1)
            env.addNewCard("Haus")
            val controller = controller()
            controller.refresh()
            env.reveal(controller.card.snapshot)
            env.clock.currentMillis += 900L

            controller.refresh()
            assertThat(controller.card.ratingLocked).isTrue()

            env.clock.currentMillis += 100L
            withTimeout(5_000L) {
                controller.state.first { it is StudyWidgetUiState.Card && !it.ratingLocked }
            }
        }

    @Test
    fun `removing the widget from the delay unlocks a counting down card`() =
        runBlocking<Unit> {
            env.counters.setRatingDelaySeconds(60)
            env.addNewCard("Haus")
            val controller = controller()
            controller.refresh()
            controller.reveal(controller.card.snapshot)
            assertThat(controller.card.ratingLocked).isTrue()

            env.counters.setRatingDelayTargets(RatingDelayTargets(widget = false))
            controller.refresh()

            assertThat(controller.card.ratingLocked).isFalse()
            assertThat(controller.card.revealed).isTrue()
        }

    @Test
    fun `adding the widget back inside the delay window locks the card again`() =
        runBlocking<Unit> {
            env.counters.setRatingDelaySeconds(60)
            env.counters.setRatingDelayTargets(RatingDelayTargets(widget = false))
            env.addNewCard("Haus")
            val controller = controller()
            controller.refresh()
            controller.reveal(controller.card.snapshot)
            assertThat(controller.card.ratingLocked).isFalse()

            env.counters.setRatingDelayTargets(RatingDelayTargets(widget = true))
            controller.refresh()

            assertThat(controller.card.ratingLocked).isTrue()
        }

    @Test
    fun `a failed save leaves the answer on screen`() =
        runBlocking<Unit> {
            env.addNewCard("Haus")
            val controller = controller()
            controller.refresh()
            controller.reveal(controller.card.snapshot)
            env.database.openHelper.writableDatabase.execSQL(
                "CREATE TRIGGER fail_review BEFORE UPDATE ON vocabulary BEGIN SELECT RAISE(ABORT, 'disk full'); END",
            )

            controller.rate(controller.card.snapshot, Rating.GOOD)

            assertThat(controller.card.revealed).isTrue()
            assertThat(env.dayCounters().newShown).isEqualTo(0)
        }

    @Test
    fun `a failed load keeps what was on screen`() =
        runBlocking<Unit> {
            val resolve = mockk<ResolveWidgetCardUseCase>()
            coEvery { resolve() } throws IllegalStateException("database closed")
            val controller = controller(resolve)

            controller.refresh()

            assertThat(controller.state.value).isEqualTo(StudyWidgetUiState.Loading)
            assertThat(surface.redraws).hasSize(1)
        }

    @Test
    fun `a failed redraw does not escape`() =
        runBlocking<Unit> {
            env.addNewCard("Haus")
            surface.failure = IllegalStateException("launcher gone")
            val controller = controller()

            controller.refresh()

            assertThat(controller.card.promptLines).containsExactly("Haus")
        }

    @Test
    fun `requested refresh and hide run in the background`() =
        runBlocking<Unit> {
            env.addNewCard("Haus")
            val controller = controller()

            controller.requestRefresh()
            withTimeout(5_000L) { controller.state.first { it is StudyWidgetUiState.Card } }
            controller.reveal(controller.card.snapshot)
            controller.requestHideTranslation()

            withTimeout(5_000L) {
                controller.state.first { it is StudyWidgetUiState.Card && !it.revealed }
            }
        }
}
