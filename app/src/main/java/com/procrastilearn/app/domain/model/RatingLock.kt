package com.procrastilearn.app.domain.model

private const val MILLIS_PER_SECOND = 1_000L

fun ratingLockRemainingMillis(
    revealedAt: Long,
    delaySeconds: Int,
    now: Long,
): Long {
    val delayMillis = delaySeconds * MILLIS_PER_SECOND
    val elapsedMillis = now - revealedAt
    return if (elapsedMillis in 0 until delayMillis) delayMillis - elapsedMillis else 0L
}
