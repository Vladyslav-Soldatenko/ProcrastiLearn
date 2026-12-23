package com.procrastilearn.app.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class RatingLockTest {
    @Test
    fun `no delay never locks`() {
        assertThat(ratingLockRemainingMillis(revealedAt = 100L, delaySeconds = 0, now = 100L)).isEqualTo(0L)
    }

    @Test
    fun `the whole delay remains at the moment of reveal`() {
        assertThat(ratingLockRemainingMillis(revealedAt = 100L, delaySeconds = 3, now = 100L)).isEqualTo(3_000L)
    }

    @Test
    fun `the remaining time counts down to the end of the delay`() {
        assertThat(ratingLockRemainingMillis(revealedAt = 100L, delaySeconds = 3, now = 3_099L)).isEqualTo(1L)
        assertThat(ratingLockRemainingMillis(revealedAt = 100L, delaySeconds = 3, now = 3_100L)).isEqualTo(0L)
    }

    @Test
    fun `a clock moved back does not lock ratings for longer than the delay`() {
        assertThat(ratingLockRemainingMillis(revealedAt = 10_000L, delaySeconds = 3, now = 100L)).isEqualTo(0L)
    }
}
