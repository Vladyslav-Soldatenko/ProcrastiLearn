package com.procrastilearn.app.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.procrastilearn.app.domain.model.NewCardOrder
import com.procrastilearn.app.domain.model.RatingDelayTargets
import com.procrastilearn.app.domain.model.StudyDirection
import com.procrastilearn.app.domain.model.StudyDirectionMode
import com.procrastilearn.app.domain.model.WidgetState
import com.procrastilearn.app.testing.WidgetTestEnvironment
import io.github.openspacedrepetition.Rating
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ResolveWidgetCardUseCaseTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private lateinit var env: WidgetTestEnvironment

    @Before
    fun setUp() {
        env = WidgetTestEnvironment(temporaryFolder.root)
        runBlocking { env.startToday() }
    }

    @After
    fun tearDown() {
        env.close()
    }

    @Test
    fun `an empty deck gives no card`() =
        runBlocking<Unit> {
            assertThat(env.resolve()).isNull()
            assertThat(env.stateStore.read()).isEqualTo(WidgetState())
        }

    @Test
    fun `the next card is pinned with its answer hidden`() =
        runBlocking<Unit> {
            val id = env.addNewCard("Haus")

            val card = checkNotNull(env.resolve())

            assertThat(card.item.word).isEqualTo("Haus")
            assertThat(card.item.isNew).isTrue()
            assertThat(card.revealedAt).isNull()
            assertThat(card.snapshot.vocabularyId).isEqualTo(id)
            assertThat(env.stateStore.read().pinned).isEqualTo(card.snapshot)
        }

    @Test
    fun `the pinned card is kept while another one becomes more overdue`() =
        runBlocking<Unit> {
            env.addDueCard("first", dueAt = 2_000L)
            val pinned = checkNotNull(env.resolve())
            env.reveal(pinned.snapshot)
            env.addDueCard("older", dueAt = 1_000L)

            val card = checkNotNull(env.resolve())

            assertThat(card.item.word).isEqualTo("first")
            assertThat(card.revealedAt).isEqualTo(env.clock.currentMillis)
        }

    @Test
    fun `random new card order does not swap the card on redraw`() =
        runBlocking<Unit> {
            env.counters.setNewCardOrder(NewCardOrder.RANDOM)
            repeat(20) { env.addNewCard("word$it") }
            val first = checkNotNull(env.resolve())

            repeat(10) {
                assertThat(env.resolve()?.snapshot).isEqualTo(first.snapshot)
            }
        }

    @Test
    fun `a card rated elsewhere is replaced`() =
        runBlocking<Unit> {
            val id = env.addDueCard("first", dueAt = 1_000L)
            env.addDueCard("second", dueAt = 2_000L)
            env.reveal(checkNotNull(env.resolve()).snapshot)
            env.repository.reviewVocabularyItem(id, Rating.GOOD, StudyDirection.FORWARD)

            val card = checkNotNull(env.resolve())

            assertThat(card.item.word).isEqualTo("second")
            assertThat(card.revealedAt).isNull()
        }

    @Test
    fun `a disallowed direction is replaced`() =
        runBlocking<Unit> {
            env.addNewCard("Haus", translation = "house", bidirectional = true)
            checkNotNull(env.resolve())
            env.counters.setStudyDirectionMode(StudyDirectionMode.BACKWARD)

            val card = checkNotNull(env.resolve())

            assertThat(card.snapshot.direction).isEqualTo(StudyDirection.BACKWARD)
            assertThat(card.item.word).isEqualTo("house")
            assertThat(card.item.translation).isEqualTo("Haus")
        }

    @Test
    fun `reaching the daily limit empties the widget`() =
        runBlocking<Unit> {
            env.counters.setNewPerDay(1)
            env.addNewCard("Haus")
            env.addNewCard("Baum")
            val card = checkNotNull(env.resolve())
            env.repository.reviewIfUnchanged(card.snapshot, Rating.GOOD)

            assertThat(env.resolve()).isNull()
            assertThat(env.stateStore.read()).isEqualTo(WidgetState())
        }

    @Test
    fun `a new day brings cards back`() =
        runBlocking<Unit> {
            env.counters.resetFor(1)
            env.counters.setNewPerDay(1)
            env.counters.markNewShown()
            env.addNewCard("Haus")

            assertThat(env.resolve()?.item?.word).isEqualTo("Haus")
        }

    @Test
    fun `a revealed card reports the remaining lock when the delay applies to the widget`() =
        runBlocking<Unit> {
            env.counters.setRatingDelaySeconds(5)
            env.counters.setRatingDelayTargets(RatingDelayTargets(overlay = false, widget = true))
            env.addNewCard("Haus")
            env.reveal(checkNotNull(env.resolve()).snapshot)
            env.clock.currentMillis += 2_000L

            assertThat(env.resolve()?.ratingLockMillis).isEqualTo(3_000L)
        }

    @Test
    fun `a revealed card is not locked when the delay does not apply to the widget`() =
        runBlocking<Unit> {
            env.counters.setRatingDelaySeconds(5)
            env.counters.setRatingDelayTargets(RatingDelayTargets(overlay = true, widget = false))
            env.addNewCard("Haus")
            env.reveal(checkNotNull(env.resolve()).snapshot)

            assertThat(env.resolve()?.ratingLockMillis).isEqualTo(0L)
        }
}
