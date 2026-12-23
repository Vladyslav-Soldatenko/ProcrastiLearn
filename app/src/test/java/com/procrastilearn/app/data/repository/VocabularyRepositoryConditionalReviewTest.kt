package com.procrastilearn.app.data.repository

import com.google.common.truth.Truth.assertThat
import com.procrastilearn.app.domain.model.CardSnapshot
import com.procrastilearn.app.domain.model.StudyDirection
import com.procrastilearn.app.domain.model.StudyDirectionMode
import com.procrastilearn.app.testing.WidgetTestEnvironment
import io.github.openspacedrepetition.Rating
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class VocabularyRepositoryConditionalReviewTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private lateinit var env: WidgetTestEnvironment

    private val repository get() = env.repository

    @Before
    fun setUp() {
        env = WidgetTestEnvironment(temporaryFolder.root)
        runBlocking { env.startToday() }
    }

    @After
    fun tearDown() {
        env.close()
    }

    private suspend fun snapshot(
        id: Long,
        direction: StudyDirection = StudyDirection.FORWARD,
    ): CardSnapshot = checkNotNull(repository.snapshotCard(id, direction))

    private suspend fun assertRejected(
        snapshot: CardSnapshot,
        undoEntries: Int = 0,
    ) {
        val before = env.database.vocabularyDao().getVocabularyById(snapshot.vocabularyId)
        val countersBefore = env.dayCounters()

        assertThat(repository.findIfStillReviewable(snapshot)).isNull()
        assertThat(repository.reviewIfUnchanged(snapshot, Rating.GOOD)).isFalse()

        assertThat(env.database.vocabularyDao().getVocabularyById(snapshot.vocabularyId)).isEqualTo(before)
        assertThat(env.dayCounters()).isEqualTo(countersBefore)
        assertThat(env.database.undoSnapshotDao().peekLatest() != null).isEqualTo(undoEntries > 0)
    }

    @Test
    fun `an unchanged new card is rated and consumes new quota`() =
        runBlocking<Unit> {
            val id = env.addNewCard("Haus")
            val snapshot = snapshot(id)

            assertThat(repository.findIfStillReviewable(snapshot)?.word).isEqualTo("Haus")
            assertThat(repository.reviewIfUnchanged(snapshot, Rating.GOOD)).isTrue()

            assertThat(env.entity(id).correctCount).isEqualTo(1)
            assertThat(env.dayCounters().newShown).isEqualTo(1)
            assertThat(env.dayCounters().reviewShown).isEqualTo(0)
        }

    @Test
    fun `an unchanged due card is rated and consumes review quota`() =
        runBlocking<Unit> {
            val id = env.addDueCard("Haus")

            assertThat(repository.reviewIfUnchanged(snapshot(id), Rating.AGAIN)).isTrue()

            assertThat(env.entity(id).incorrectCount).isEqualTo(1)
            assertThat(env.dayCounters().reviewShown).isEqualTo(1)
            assertThat(env.dayCounters().newShown).isEqualTo(0)
        }

    @Test
    fun `a widget rating can be undone`() =
        runBlocking<Unit> {
            val id = env.addNewCard("Haus")
            val before = env.entity(id)
            repository.reviewIfUnchanged(snapshot(id), Rating.EASY)

            repository.undoLastRating()

            assertThat(env.entity(id)).isEqualTo(before)
            assertThat(env.dayCounters().newShown).isEqualTo(0)
        }

    @Test
    fun `the same snapshot rates only once`() =
        runBlocking<Unit> {
            val id = env.addNewCard("Haus")
            val snapshot = snapshot(id)

            val results = List(2) { async { repository.reviewIfUnchanged(snapshot, Rating.GOOD) } }.awaitAll()

            assertThat(results).containsExactly(true, false)
            assertThat(env.entity(id).correctCount).isEqualTo(1)
            assertThat(env.dayCounters().newShown).isEqualTo(1)
        }

    @Test
    fun `a card rated elsewhere is rejected`() =
        runBlocking<Unit> {
            val id = env.addDueCard("Haus")
            val snapshot = snapshot(id)
            repository.reviewVocabularyItem(id, Rating.GOOD, StudyDirection.FORWARD)

            assertRejected(snapshot, undoEntries = 1)
        }

    @Test
    fun `a card whose progress was reset is rejected`() =
        runBlocking<Unit> {
            val id = env.addDueCard("Haus")
            val snapshot = snapshot(id)
            repository.resetVocabularyProgress(env.repository.getVocabularyItemByWord("Haus")!!)

            assertRejected(snapshot)
        }

    @Test
    fun `a deleted card is rejected`() =
        runBlocking<Unit> {
            val id = env.addNewCard("Haus")
            val snapshot = snapshot(id)
            repository.deleteVocabularyItem(repository.getVocabularyItemByWord("Haus")!!)

            assertRejected(snapshot)
        }

    @Test
    fun `an edit of the text keeps the card ratable`() =
        runBlocking<Unit> {
            val id = env.addNewCard("Haus")
            val snapshot = snapshot(id)
            val item = repository.getVocabularyItemByWord("Haus")!!
            repository.updateVocabularyItem(item.copy(translation = "house"))

            assertThat(repository.findIfStillReviewable(snapshot)?.translation).isEqualTo("house")
        }

    @Test
    fun `a forward card is rejected once only backward study is enabled`() =
        runBlocking<Unit> {
            val id = env.addNewCard("Haus")
            val snapshot = snapshot(id)
            env.counters.setStudyDirectionMode(StudyDirectionMode.BACKWARD)

            assertRejected(snapshot)
        }

    @Test
    fun `a backward card is rejected once only forward study is enabled`() =
        runBlocking<Unit> {
            val past = System.currentTimeMillis() - 60_000L
            val id = env.addDueCard("Haus", bidirectional = true, backwardDueAt = past)
            val snapshot = snapshot(id, StudyDirection.BACKWARD)
            assertThat(repository.findIfStillReviewable(snapshot)).isNotNull()
            env.counters.setStudyDirectionMode(StudyDirectionMode.FORWARD)

            assertRejected(snapshot)
        }

    @Test
    fun `a backward card is rejected once it stops being bidirectional`() =
        runBlocking<Unit> {
            val past = System.currentTimeMillis() - 60_000L
            val id = env.addDueCard("Haus", bidirectional = true, backwardDueAt = past)
            val snapshot = snapshot(id, StudyDirection.BACKWARD)
            repository.setBidirectional(setOf(id), bidirectional = false)

            assertRejected(snapshot)
        }

    @Test
    fun `a new card is rejected when the new quota is used up`() =
        runBlocking<Unit> {
            env.counters.setNewPerDay(1)
            val id = env.addNewCard("Haus")
            val snapshot = snapshot(id)
            env.counters.markNewShown()

            assertRejected(snapshot)
        }

    @Test
    fun `cards added for today extend the new quota`() =
        runBlocking<Unit> {
            env.counters.setNewPerDay(1)
            val id = env.addNewCard("Haus")
            val snapshot = snapshot(id)
            env.counters.markNewShown()
            env.counters.addExtraNewToday(amount = 1, availableNew = 1)

            assertThat(repository.reviewIfUnchanged(snapshot, Rating.GOOD)).isTrue()
        }

    @Test
    fun `a due card is rejected when the review quota is used up`() =
        runBlocking<Unit> {
            env.counters.setReviewPerDay(1)
            val id = env.addDueCard("Haus")
            val snapshot = snapshot(id)
            env.counters.markReviewShown()

            assertRejected(snapshot)
        }

    @Test
    fun `a card that is not due yet is rejected`() =
        runBlocking<Unit> {
            val id = env.addDueCard("Haus", dueAt = System.currentTimeMillis() + 60_000L)

            assertRejected(snapshot(id))
        }

    @Test
    fun `a card seeded only in the other direction is rejected`() =
        runBlocking<Unit> {
            val id = env.addDueCard("Haus", dueAt = 0L, bidirectional = true, backwardDueAt = 1L)

            assertRejected(snapshot(id))
        }

    @Test
    fun `a card drawn yesterday counts on today`() =
        runBlocking<Unit> {
            env.counters.resetFor(todayStamp() - 1)
            env.counters.setNewPerDay(1)
            env.counters.markNewShown()
            val id = env.addNewCard("Haus")

            assertThat(repository.reviewIfUnchanged(snapshot(id), Rating.GOOD)).isTrue()

            assertThat(env.dayCounters().yyyymmdd).isEqualTo(todayStamp())
            assertThat(env.dayCounters().newShown).isEqualTo(1)
        }

    @Test
    fun `no snapshot is taken of a missing card`() =
        runBlocking<Unit> {
            assertThat(repository.snapshotCard(404L, StudyDirection.FORWARD)).isNull()
        }
}
