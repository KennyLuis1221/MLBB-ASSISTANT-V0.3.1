package com.mlbb.assistant

internal object FrameBudget {
    const val INTERVAL_MS = 1_000L
    const val DEADLINE_MS = 1_000L
    const val MAX_RESULT_AGE_MS = 5_000L
    const val OCR_MS = 4_800L

    fun nextDue(now: Long, scheduled: Long): Long =
        if (scheduled <= 0 || now - scheduled >= INTERVAL_MS) now + INTERVAL_MS else scheduled + INTERVAL_MS

    fun due(now: Long, lastStarted: Long) = now - lastStarted >= INTERVAL_MS
    fun withinDeadline(now: Long, started: Long) = now - started in 0..DEADLINE_MS
}
