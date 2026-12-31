package com.huggingpal.android.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GenerationPolicyTest {
    @Test fun veryShortBudgetUsesSmallLimit() {
        assertEquals(96, responseTokenBudget(ResponseLength.VERY_SHORT, 4096, 2048, 400))
    }
    @Test fun outputNeverExceedsConfiguredModelMaximum() {
        assertEquals(512, responseTokenBudget(ResponseLength.VERY_LONG, 8192, 512, 400))
    }
    @Test fun unlimitedUsesRemainingContextWithinConfiguredCap() {
        assertEquals(3080, responseTokenBudget(ResponseLength.UNLIMITED, 4096, 8192, 4000))
    }
    @Test fun promptCannotConsumeAllContextWithoutLeavingOutputRoom() {
        assertEquals(16, responseTokenBudget(ResponseLength.UNLIMITED, 512, 8192, 100000))
    }
    @Test fun allResponseLengthsHaveDistinctLabels() {
        assertEquals(5, ResponseLength.values().map { it.label }.distinct().size)
        assertTrue(ReasoningEffort.MEDIUM.instruction.isNotBlank())
    }
}
