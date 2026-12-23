package com.procrastilearn.app.overlay.theme

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.procrastilearn.app.R
import io.github.openspacedrepetition.Rating

internal const val NEW_BADGE_TEXT = "NEW"

internal enum class RatingStyle(
    val rating: Rating,
    @param:StringRes val label: Int,
    val container: (OverlayColors) -> Color,
    val content: (OverlayColors) -> Color,
) {
    AGAIN(Rating.AGAIN, R.string.rating_again, { it.difficultyAgainContainer }, { it.difficultyAgainContent }),
    HARD(Rating.HARD, R.string.rating_hard, { it.difficultyHardContainer }, { it.difficultyHardContent }),
    GOOD(Rating.GOOD, R.string.rating_good, { it.difficultyGoodContainer }, { it.difficultyGoodContent }),
    EASY(Rating.EASY, R.string.rating_easy, { it.difficultyEasyContainer }, { it.difficultyEasyContent }),
}
