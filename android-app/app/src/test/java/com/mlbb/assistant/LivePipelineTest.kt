package com.mlbb.assistant

import org.junit.Assert.*
import org.junit.Test

class LivePipelineTest {
    @Test
    fun oneSecondBudgetAlsoPermitsTemporalConfirmation() {
        assertFalse(FrameBudget.due(5_999, 5_000))
        assertTrue(FrameBudget.due(6_000, 5_000))
        assertTrue(FrameBudget.withinDeadline(6_000, 5_000))
        assertFalse(FrameBudget.withinDeadline(6_001, 5_000))
        assertFalse(FrameBudget.withinDeadline(4_999, 5_000))
        assertTrue(Evidence14.pairFresh(5_000 + FrameBudget.INTERVAL_MS, 5_000))
        assertFalse(Evidence14.pairFresh(65_000, 5_000))
    }
}
