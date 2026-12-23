package com.procrastilearn.app.domain.usecase

import com.google.common.truth.Truth.assertThat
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
class RevealWidgetCardUseCaseTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private lateinit var env: WidgetTestEnvironment

    @Before
    fun setUp() {
        env = WidgetTestEnvironment(temporaryFolder.root)
        runBlocking {
            env.startToday()
            env.addNewCard("Haus")
        }
    }

    @After
    fun tearDown() {
        env.close()
    }

    @Test
    fun `revealing records when the answer was shown`() =
        runBlocking<Unit> {
            val card = checkNotNull(env.resolve())
            env.clock.currentMillis = 42L

            env.reveal(card.snapshot)

            assertThat(env.stateStore.read().revealedAt).isEqualTo(42L)
        }
}
