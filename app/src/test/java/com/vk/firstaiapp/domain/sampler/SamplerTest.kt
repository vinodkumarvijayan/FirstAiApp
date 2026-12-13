package com.vk.firstaiapp.domain.sampler

import org.junit.Assert.assertEquals
import org.junit.Test

class SamplerTest {

    @Test
    fun probabilities_sumToOne() {
        val probs = probabilities(scores, 1.0)
        val sum = probs.sumOf { it.second }
        // Verify sum is exactly 1.0 (with slight floating point tolerance)
        assertEquals(1.0, sum, 0.0001)
    }

    @Test
    fun shortlist_topK1_alwaysPicksFlexible() {
        val probs = probabilities(scores, 1.0)

        // Apply Top-K = 1, Top-P = 1.0
        val kept = shortlist(probs, 1, 1.0)

        // Verify only 1 element remains and it is "flexible"
        assertEquals(1, kept.size)
        assertEquals("flexible", kept[0].first)
        assertEquals(1.0, kept[0].second, 0.0001)

        // Verify that random pick on this list always returns "flexible"
        val picked = pick(kept)
        assertEquals("flexible", picked)
    }
}