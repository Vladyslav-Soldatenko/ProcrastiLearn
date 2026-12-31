package com.procrastilearn.app.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class RatingDelayTargetsTest {
    private fun config(
        overlay: Boolean,
        widget: Boolean,
        delaySeconds: Int = 8,
    ) = LearningPreferencesConfig(
        ratingDelaySeconds = delaySeconds,
        ratingDelayTargets = RatingDelayTargets(overlay = overlay, widget = widget),
    )

    @Test
    fun `the delay applies to both places by default`() {
        val config = LearningPreferencesConfig(ratingDelaySeconds = 8)

        assertThat(config.ratingDelayTargets).isEqualTo(RatingDelayTargets(overlay = true, widget = true))
        assertThat(config.overlayRatingDelaySeconds).isEqualTo(8)
        assertThat(config.widgetRatingDelaySeconds).isEqualTo(8)
    }

    @Test
    fun `overlay only leaves the widget without a delay`() {
        val config = config(overlay = true, widget = false)

        assertThat(config.overlayRatingDelaySeconds).isEqualTo(8)
        assertThat(config.widgetRatingDelaySeconds).isEqualTo(0)
    }

    @Test
    fun `widget only leaves the overlay without a delay`() {
        val config = config(overlay = false, widget = true)

        assertThat(config.overlayRatingDelaySeconds).isEqualTo(0)
        assertThat(config.widgetRatingDelaySeconds).isEqualTo(8)
    }

    @Test
    fun `no target means no delay anywhere`() {
        val config = config(overlay = false, widget = false)

        assertThat(config.overlayRatingDelaySeconds).isEqualTo(0)
        assertThat(config.widgetRatingDelaySeconds).isEqualTo(0)
    }

    @Test
    fun `a delay that is off stays off for every target`() {
        val config = config(overlay = true, widget = true, delaySeconds = 0)

        assertThat(config.overlayRatingDelaySeconds).isEqualTo(0)
        assertThat(config.widgetRatingDelaySeconds).isEqualTo(0)
    }
}
