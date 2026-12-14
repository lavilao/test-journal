package com.example

import com.example.semantic.GlanceCandidate
import com.example.semantic.GlancePolicy
import org.junit.Assert.assertEquals
import org.junit.Test

class GlancePolicyTest {
    private val now = 1_000_000L

    private fun candidate(
        id: String,
        priority: Int,
        observed: Long = now,
        expires: Long? = null,
        minimum: Int = Int.MIN_VALUE
    ) = GlanceCandidate(id, id, priority, observed, expires, minimum)

    @Test
    fun `expired insight is never selected`() {
        val result = GlancePolicy.select(
            listOf(candidate("live", 1, expires = now + 1), candidate("stale", 100, expires = now)),
            nowMillis = now
        )
        assertEquals(listOf("live"), result.map { it.id })
    }

    @Test
    fun `priority orders insights before recency`() {
        val result = GlancePolicy.select(
            listOf(candidate("recent", 2, observed = now), candidate("important", 5, observed = now - 500)),
            nowMillis = now
        )
        assertEquals(listOf("important", "recent"), result.map { it.id })
    }

    @Test
    fun `threshold and source minimum both have to be met`() {
        val result = GlancePolicy.select(
            listOf(
                candidate("eligible", 6, minimum = 4),
                candidate("below-screen-threshold", 3),
                candidate("below-source-threshold", 8, minimum = 9)
            ),
            nowMillis = now,
            displayThreshold = 4
        )
        assertEquals(listOf("eligible"), result.map { it.id })
    }

    @Test
    fun `selection is capped and ties are deterministic`() {
        val result = GlancePolicy.select(
            listOf(candidate("b", 2), candidate("a", 2), candidate("top", 3)),
            nowMillis = now,
            limit = 2
        )
        assertEquals(listOf("top", "a"), result.map { it.id })
    }

    @Test
    fun `nonpositive limit returns nothing`() {
        assertEquals(emptyList<GlanceCandidate<String>>(), GlancePolicy.select(
            listOf(candidate("one", 1)), nowMillis = now, limit = 0
        ))
    }
}
