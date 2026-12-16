package io.github.mikejhill.activityworkbench.core.testing

import io.github.mikejhill.activityworkbench.core.application.ShortcutPublisher
import io.github.mikejhill.activityworkbench.core.domain.SavedLaunch

/** A [ShortcutPublisher] that records pin requests. */
public class FakeShortcutPublisher(
    private val supported: Boolean = true,
) : ShortcutPublisher {
    /** Launches pinned, in order. */
    public val pinned: MutableList<SavedLaunch> = mutableListOf()

    override fun isSupported(): Boolean = supported

    override suspend fun requestPin(launch: SavedLaunch): Boolean {
        if (supported) pinned += launch
        return supported
    }
}
