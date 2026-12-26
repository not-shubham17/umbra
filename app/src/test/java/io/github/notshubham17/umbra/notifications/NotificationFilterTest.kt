package io.github.notshubham17.umbra.notifications

import io.github.notshubham17.umbra.core.IslandConfig
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationFilterTest {

    @Test
    fun `own package is always excluded`() {
        assertFalse(
            NotificationFilter.shouldProcessPackage(
                "io.github.notshubham17.umbra",
                IslandConfig(),
                "io.github.notshubham17.umbra"
            )
        )
    }

    @Test
    fun `allowlist mode permits only selected packages`() {
        val cfg = IslandConfig(allowListMode = true, allowedPackages = setOf("com.whatsapp"))
        assertTrue(NotificationFilter.shouldProcessPackage("com.whatsapp", cfg, "io.umbra"))
        assertFalse(NotificationFilter.shouldProcessPackage("com.instagram.android", cfg, "io.umbra"))
    }

    @Test
    fun `duplicate suppression catches identical posts inside window`() {
        assertTrue(
            NotificationFilter.isDuplicate("Alice", "Hi", 1_000L, "Alice", "Hi", 2_000L, windowMs = 1_500L)
        )
        assertFalse(
            NotificationFilter.isDuplicate("Alice", "Hi", 1_000L, "Alice", "Hi", 4_000L, windowMs = 1_500L)
        )
        assertFalse(
            NotificationFilter.isDuplicate("Alice", "Hi", 1_000L, "Alice", "Hello!", 1_200L, windowMs = 1_500L)
        )
    }
}
