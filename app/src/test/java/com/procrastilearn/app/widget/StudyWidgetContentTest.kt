package com.procrastilearn.app.widget

import android.content.Context
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.testing.unit.GlanceAppWidgetUnitTest
import androidx.glance.appwidget.testing.unit.hasRunCallbackClickAction
import androidx.glance.appwidget.testing.unit.runGlanceAppWidgetUnitTest
import androidx.glance.testing.unit.hasAnyDescendant
import androidx.glance.testing.unit.hasStartActivityClickAction
import androidx.glance.testing.unit.hasText
import androidx.test.core.app.ApplicationProvider
import com.procrastilearn.app.MainActivity
import com.procrastilearn.app.R
import com.procrastilearn.app.domain.model.CardSnapshot
import com.procrastilearn.app.domain.model.StudyDirection
import io.github.openspacedrepetition.Rating
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StudyWidgetContentTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val snapshot = CardSnapshot(1L, StudyDirection.FORWARD, "json", 5L)
    private val card =
        StudyWidgetUiState.Card(
            snapshot = snapshot,
            promptLines = listOf("Haus"),
            answerLines = listOf("house", "building"),
            isNew = false,
            revealed = false,
            ratingLocked = false,
        )

    private val ratingLabels =
        listOf(
            R.string.rating_again to Rating.AGAIN,
            R.string.rating_hard to Rating.HARD,
            R.string.rating_good to Rating.GOOD,
            R.string.rating_easy to Rating.EASY,
        )

    private fun render(
        state: StudyWidgetUiState,
        assertions: GlanceAppWidgetUnitTest.() -> Unit,
    ) = runGlanceAppWidgetUnitTest {
        setContext(context)
        setAppWidgetSize(DpSize(250.dp, 180.dp))
        provideComposable { StudyWidgetContent(state) }
        assertions()
    }

    private fun string(id: Int) = context.getString(id)

    @Test
    fun `a hidden card shows the word and a reveal button only`() =
        render(card) {
            onNode(hasText("Haus")).assertExists()
            onNode(hasText("house")).assertDoesNotExist()
            onNode(hasText("NEW")).assertDoesNotExist()
            onNode(hasText(string(R.string.rating_good))).assertDoesNotExist()
            onNode(hasRunCallbackClickAction<RevealCardAction>(revealParameters(snapshot)))
                .assert(hasAnyDescendant(hasText(string(R.string.learning_show_translation))))
        }

    @Test
    fun `a revealed card shows the answer and four ratings carrying its snapshot`() =
        render(card.copy(revealed = true)) {
            onNode(hasText("Haus")).assertExists()
            onNode(hasText("house")).assertExists()
            onNode(hasText("building")).assertExists()
            onNode(hasText(string(R.string.learning_show_translation))).assertDoesNotExist()
            ratingLabels.forEach { (label, rating) ->
                onNode(hasRunCallbackClickAction<RateCardAction>(rateParameters(snapshot, rating)))
                    .assert(hasAnyDescendant(hasText(string(label))))
            }
        }

    @Test
    fun `locked ratings can still be tapped`() =
        render(card.copy(revealed = true, ratingLocked = true)) {
            onNode(hasRunCallbackClickAction<RateCardAction>(rateParameters(snapshot, Rating.GOOD))).assertExists()
        }

    @Test
    fun `a new card is badged`() =
        render(card.copy(isNew = true)) {
            onNode(hasText("NEW")).assertExists()
        }

    @Test
    fun `every line of a long answer is rendered`() =
        render(card.copy(revealed = true, answerLines = List(60) { "meaning $it" })) {
            onNode(hasText("meaning 0")).assertExists()
            onNode(hasText("meaning 59")).assertExists()
        }

    @Test
    fun `the empty state opens the app`() =
        render(StudyWidgetUiState.Empty) {
            onNode(hasText(string(R.string.widget_nothing_to_review))).assertExists()
            onNode(hasStartActivityClickAction<MainActivity>()).assertExists()
        }

    @Test
    fun `loading shows nothing to tap`() =
        render(StudyWidgetUiState.Loading) {
            onNode(hasText(string(R.string.widget_nothing_to_review))).assertDoesNotExist()
            onNode(hasText(string(R.string.learning_show_translation))).assertDoesNotExist()
        }
}
