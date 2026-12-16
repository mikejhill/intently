package io.github.mikejhill.activityworkbench.platform.launcher

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.suspendCancellableCoroutine
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume

/**
 * Tracks the activity in front so launches start from it (no new task, no background-start
 * limits) and start-for-result has an activity result registry to use.
 */
public class ActivityHost {
    private var activity: WeakReference<ComponentActivity>? = null
    private val requestCounter = AtomicInteger()

    /** The attached activity, if it is still alive. */
    public val current: ComponentActivity? get() = activity?.get()?.takeUnless { it.isFinishing || it.isDestroyed }

    /** Makes [activity] the launch host. Call from `onCreate`. */
    public fun attach(activity: ComponentActivity) {
        this.activity = WeakReference(activity)
    }

    /** Clears [activity] if it is the host. Call from `onDestroy`. */
    public fun detach(activity: ComponentActivity) {
        if (this.activity?.get() === activity) this.activity = null
    }

    /**
     * Starts [intent] for a result and suspends until it returns. A result is lost if the host
     * activity is recreated while waiting.
     *
     * @throws IllegalStateException when no activity is attached.
     */
    public suspend fun startForResult(intent: Intent): ActivityResult {
        val host = checkNotNull(current) { "Start for result needs the app in front." }
        return suspendCancellableCoroutine { continuation ->
            val key = "workbench-result-${requestCounter.incrementAndGet()}"
            var launcher: androidx.activity.result.ActivityResultLauncher<Intent>? = null
            launcher =
                host.activityResultRegistry.register(key, ActivityResultContracts.StartActivityForResult()) { result ->
                    launcher?.unregister()
                    if (continuation.isActive) continuation.resume(result)
                }
            continuation.invokeOnCancellation { launcher.unregister() }
            try {
                launcher.launch(intent)
            } catch (
                @Suppress("TooGenericExceptionCaught") e: RuntimeException,
            ) {
                launcher.unregister()
                throw e
            }
        }
    }
}
