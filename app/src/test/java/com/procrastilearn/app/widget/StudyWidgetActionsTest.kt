package com.procrastilearn.app.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.actionParametersOf
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.procrastilearn.app.domain.model.CardSnapshot
import com.procrastilearn.app.domain.model.StudyDirection
import io.github.openspacedrepetition.Rating
import io.mockk.coVerify
import io.mockk.confirmVerified
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StudyWidgetActionsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val glanceId = mockk<GlanceId>()
    private val controller = mockk<StudyWidgetController>(relaxed = true)
    private val snapshot = CardSnapshot(9L, StudyDirection.BACKWARD, "json", 11L)

    @Before
    fun setUp() {
        mockkStatic("com.procrastilearn.app.widget.StudyWidgetEntryPointKt")
        every { any<Context>().studyWidgetController() } returns controller
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun `parameters carry the whole snapshot`() {
        assertThat(revealParameters(snapshot).toCardSnapshot()).isEqualTo(snapshot)
        assertThat(rateParameters(snapshot, Rating.HARD).toCardSnapshot()).isEqualTo(snapshot)
    }

    @Test
    fun `reveal passes the tapped card on`() =
        runBlocking<Unit> {
            RevealCardAction().onAction(context, glanceId, revealParameters(snapshot))

            coVerify { controller.reveal(snapshot) }
        }

    @Test
    fun `rate passes the tapped card and rating on`() =
        runBlocking<Unit> {
            RateCardAction().onAction(context, glanceId, rateParameters(snapshot, Rating.EASY))

            coVerify { controller.rate(snapshot, Rating.EASY) }
        }

    @Test
    fun `incomplete parameters are ignored`() =
        runBlocking<Unit> {
            val incomplete = actionParametersOf(VocabularyIdKey to 9L)

            RevealCardAction().onAction(context, glanceId, incomplete)
            RateCardAction().onAction(context, glanceId, incomplete)
            RateCardAction().onAction(context, glanceId, revealParameters(snapshot))

            confirmVerified(controller)
        }
}
