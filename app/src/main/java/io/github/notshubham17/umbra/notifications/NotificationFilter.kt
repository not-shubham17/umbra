package io.github.notshubham17.umbra.notifications

import io.github.notshubham17.umbra.core.IslandConfig

/**
 * Pure Kotlin notification filtering rules (allowlist, blocklist, duplicate suppression).
 */
object NotificationFilter {

    fun shouldProcessPackage(packageName: String, config: IslandConfig, ownPackageName: String): Boolean {
        if (packageName.isBlank() || packageName == ownPackageName) return false
        return config.isPackageAllowed(packageName)
    }

    /**
     * Suppresses near-identical rapid re-posts from the same notification key
     * (e.g., noisy progress or typing-indicator refreshes).
     */
    fun isDuplicate(
        previousTitle: String?,
        previousPreview: String?,
        previousTimeMs: Long,
        newTitle: String,
        newPreview: String,
        newTimeMs: Long,
        windowMs: Long = 1_500L
    ): Boolean {
        if (previousTitle == null || previousPreview == null) return false
        return previousTitle == newTitle &&
            previousPreview == newPreview &&
            (newTimeMs - previousTimeMs) in 0L..windowMs
    }
}
