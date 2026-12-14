package com.example.semantic

/**
 * A candidate insight from any device/model source. The policy layer knows
 * nothing about Android, sensors, or presentation; adapters provide these
 * facts and renderers turn the selected insights into UI.
 */
data class GlanceCandidate<T>(
    val id: String,
    val value: T,
    val priority: Int,
    val observedAtMillis: Long,
    val expiresAtMillis: Long? = null,
    val minimumPriority: Int = Int.MIN_VALUE
)

/**
 * Deterministic selection contract for a future richer Glance snapshot:
 * discard expired facts, keep facts that meet the display threshold, then
 * sort by priority (descending) and observation time (newest first).
 *
 * No fact is considered fresh merely because it exists: an explicit expiry
 * is honored; candidates without one are durable (e.g. a picked city name).
 */
object GlancePolicy {
    fun <T> select(
        candidates: Iterable<GlanceCandidate<T>>,
        nowMillis: Long,
        displayThreshold: Int = Int.MIN_VALUE,
        limit: Int = Int.MAX_VALUE
    ): List<GlanceCandidate<T>> {
        if (limit <= 0) return emptyList()
        return candidates.asSequence()
            .filter { it.expiresAtMillis == null || it.expiresAtMillis > nowMillis }
            .filter { it.priority >= displayThreshold && it.priority >= it.minimumPriority }
            .sortedWith(
                compareByDescending<GlanceCandidate<T>> { it.priority }
                    .thenByDescending { it.observedAtMillis }
                    .thenBy { it.id }
            )
            .distinctBy { it.id }
            .take(limit)
            .toList()
    }
}
