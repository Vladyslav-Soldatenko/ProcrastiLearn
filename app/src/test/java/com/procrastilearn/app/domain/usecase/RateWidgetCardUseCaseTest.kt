package com.procrastilearn.app.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.procrastilearn.app.domain.model.CardSnapshot
import com.procrastilearn.app.domain.model.RatingDelayTargets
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
class RateWidgetCardUseCaseTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private lateinit var env: WidgetTestEnvironment
    private var id = 0L

    @Before
    fun setUp() {
        env = WidgetTestEnvironment(temporaryFolder.root)
        runBlocking {
            env.startToday()
            id = env.addNewCard("Haus")
        }
    }

    @After
    fun tearDown() {
        env.close()
    }

    private suspend fun pinnedCard(): CardSnapshot = checkNotNull(env.resolve()).snapshot

    private suspend fun assertNotRated() {
        assertThat(env.entity(id).correctCount).isEqualTo(0)
        assertThat(env.dayCounters().newShown).isEqualTo(0)
    }

    @Test
    fun `a revealed card is rated`() =
        runBlocking<Unit> {
            val card = pinnedCard()
            env.reveal(card)

            assertThat(env.rate(card, Rating.GOOD)).isTrue()
            assertThat(env.entity(id).correctCount).isEqualTo(1)
        }

    @Test
    fun `a card whose answer is hidden is not rated`() =
        runBlocking<Unit> {
            val card = pinnedCard()

            assertThat(env.rate(card, Rating.GOOD)).isFalse()
            assertNotRated()
        }

    @Test
    fun `a tap left over from another card is not rated`() =
        runBlocking<Unit> {
            val card = pinnedCard()
            env.reveal(card)

            assertThat(env.rate(card.copy(fsrsCardJson = "older"), Rating.GOOD)).isFalse()
            assertNotRated()
        }

    @Test
    fun `the second tap of a double tap is not rated`() =
        runBlocking<Unit> {
            val card = pinnedCard()
            env.reveal(card)

            env.rate(card, Rating.GOOD)

            assertThat(env.rate(card, Rating.GOOD)).isFalse()
            assertThat(env.entity(id).correctCount).isEqualTo(1)
        }

    @Test
    fun `a tap before the rating delay has passed is ignored`() =
        runBlocking<Unit> {
            env.counters.setRatingDelaySeconds(5)
            val card = pinnedCard()
            env.reveal(card)
            env.clock.currentMillis += 4_999L

            assertThat(env.rate(card, Rating.GOOD)).isFalse()
            assertNotRated()
        }

    @Test
    fun `a tap after the rating delay has passed is accepted`() =
        runBlocking<Unit> {
            env.counters.setRatingDelaySeconds(5)
            val card = pinnedCard()
            env.reveal(card)
            env.clock.currentMillis += 5_000L

            assertThat(env.rate(card, Rating.GOOD)).isTrue()
        }

    @Test
    fun `the rating delay is ignored when it does not apply to the widget`() =
        runBlocking<Unit> {
            env.counters.setRatingDelaySeconds(5)
            env.counters.setRatingDelayTargets(RatingDelayTargets(overlay = true, widget = false))
            val card = pinnedCard()
            env.reveal(card)

            assertThat(env.rate(card, Rating.GOOD)).isTrue()
            assertThat(env.entity(id).correctCount).isEqualTo(1)
        }

    @Test
    fun `a widget only delay still blocks an early tap`() =
        runBlocking<Unit> {
            env.counters.setRatingDelaySeconds(5)
            env.counters.setRatingDelayTargets(RatingDelayTargets(overlay = false, widget = true))
            val card = pinnedCard()
            env.reveal(card)
            env.clock.currentMillis += 4_999L

            assertThat(env.rate(card, Rating.GOOD)).isFalse()
            assertNotRated()
        }
}
