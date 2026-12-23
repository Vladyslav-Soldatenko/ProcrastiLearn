package com.procrastilearn.app.data.local.prefs

import com.google.common.truth.Truth.assertThat
import com.procrastilearn.app.domain.model.CardSnapshot
import com.procrastilearn.app.domain.model.StudyDirection
import com.procrastilearn.app.domain.model.WidgetState
import com.procrastilearn.app.testing.WidgetTestEnvironment
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WidgetStateStoreTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private lateinit var env: WidgetTestEnvironment

    private val store get() = env.stateStore
    private val card = CardSnapshot(1L, StudyDirection.BACKWARD, "{\"card\":1}", 123L)
    private val otherCard = CardSnapshot(2L, StudyDirection.FORWARD, "", 0L)

    @Before
    fun setUp() {
        env = WidgetTestEnvironment(temporaryFolder.root)
    }

    @After
    fun tearDown() {
        env.close()
    }

    @Test
    fun `nothing is pinned at first`() =
        runBlocking<Unit> {
            assertThat(store.read()).isEqualTo(WidgetState())
        }

    @Test
    fun `a pinned card survives a process restart along with its reveal time`() =
        runBlocking<Unit> {
            store.pin(card)
            store.reveal(card, revealedAt = 500L)

            env.restartStateStore()

            assertThat(env.stateStore.read()).isEqualTo(WidgetState(card, 500L))
        }

    @Test
    fun `revealing keeps the first reveal time`() =
        runBlocking<Unit> {
            store.pin(card)
            store.reveal(card, revealedAt = 500L)
            store.reveal(card, revealedAt = 900L)

            assertThat(store.read().revealedAt).isEqualTo(500L)
        }

    @Test
    fun `revealing a card that is no longer pinned does nothing`() =
        runBlocking<Unit> {
            store.pin(card)
            store.reveal(otherCard, revealedAt = 500L)

            assertThat(store.read()).isEqualTo(WidgetState(card, null))
        }

    @Test
    fun `hiding keeps the card pinned`() =
        runBlocking<Unit> {
            store.pin(card)
            store.reveal(card, revealedAt = 500L)

            store.hide()

            assertThat(store.read()).isEqualTo(WidgetState(card, null))
        }

    @Test
    fun `pinning another card hides its answer`() =
        runBlocking<Unit> {
            store.pin(card)
            store.reveal(card, revealedAt = 500L)

            store.pin(otherCard)

            assertThat(store.read()).isEqualTo(WidgetState(otherCard, null))
        }

    @Test
    fun `clearing forgets the card`() =
        runBlocking<Unit> {
            store.pin(card)

            store.clear()

            assertThat(store.read()).isEqualTo(WidgetState())
        }
}
