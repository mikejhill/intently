package io.github.mikejhill.activityworkbench.platform.launcher

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.ComponentInfo
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import io.github.mikejhill.activityworkbench.core.application.IntentLauncher
import io.github.mikejhill.activityworkbench.core.domain.FailureReason
import io.github.mikejhill.activityworkbench.core.domain.LaunchOutcome
import io.github.mikejhill.activityworkbench.core.intent.IntentSpec
import io.github.mikejhill.activityworkbench.core.intent.LaunchMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.content.ComponentName as AndroidComponentName

/**
 * Sends intents with clear failure reasons. Explicit intents are checked against the target's
 * manifest first, so "not exported" and "permission required" are reported precisely instead of
 * as a generic SecurityException.
 */
public class AndroidIntentLauncher(
    context: Context,
    private val host: ActivityHost,
) : IntentLauncher {
    private val appContext = context.applicationContext
    private val pm = appContext.packageManager

    override suspend fun launch(
        spec: IntentSpec,
        mode: LaunchMode,
    ): LaunchOutcome =
        withContext(Dispatchers.Main.immediate) {
            val intent =
                try {
                    AndroidIntents.toIntent(spec)
                } catch (e: IllegalArgumentException) {
                    return@withContext LaunchOutcome.Failed(FailureReason.INVALID, e.message ?: "Malformed intent.")
                }
            preflight(intent, mode)?.let { return@withContext it }
            try {
                deliver(intent, mode)
            } catch (e: ActivityNotFoundException) {
                LaunchOutcome.Failed(FailureReason.NOT_FOUND, e.message ?: FailureReason.NOT_FOUND.explanation)
            } catch (e: SecurityException) {
                classify(e)
            } catch (e: IllegalStateException) {
                if (mode == LaunchMode.START_SERVICE) {
                    LaunchOutcome.Failed(FailureReason.BACKGROUND_RESTRICTED, e.message ?: "")
                } else {
                    LaunchOutcome.Failed(FailureReason.OTHER, e.message ?: e.javaClass.simpleName)
                }
            } catch (
                @Suppress("TooGenericExceptionCaught") e: RuntimeException,
            ) {
                LaunchOutcome.Failed(FailureReason.OTHER, "${e.javaClass.simpleName}: ${e.message}")
            }
        }

    private suspend fun deliver(
        intent: Intent,
        mode: LaunchMode,
    ): LaunchOutcome =
        when (mode) {
            LaunchMode.START_ACTIVITY -> {
                val activity = host.current
                if (activity != null) {
                    activity.startActivity(intent)
                } else {
                    appContext.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
                LaunchOutcome.Delivered
            }

            LaunchMode.START_ACTIVITY_FOR_RESULT -> {
                val result = host.startForResult(intent)
                LaunchOutcome.ResultReturned(
                    resultCode = result.resultCode,
                    data = result.data?.dataString,
                    extras = AndroidIntents.describe(result.data?.extras),
                )
            }

            LaunchMode.SEND_BROADCAST -> {
                appContext.sendBroadcast(intent)
                LaunchOutcome.Delivered
            }

            LaunchMode.START_SERVICE -> {
                val started = appContext.startService(intent)
                if (started == null) {
                    LaunchOutcome.Failed(FailureReason.NOT_FOUND, "No service matches this intent.")
                } else {
                    LaunchOutcome.Delivered
                }
            }
        }

    /** Checks an explicit target's manifest entry; null when the launch may proceed. */
    private suspend fun preflight(
        intent: Intent,
        mode: LaunchMode,
    ): LaunchOutcome? {
        val target = intent.component ?: return null
        val info =
            withContext(Dispatchers.IO) {
                try {
                    componentInfo(target, mode)
                } catch (e: PackageManager.NameNotFoundException) {
                    Log.d(TAG, "No ${noun(mode)} ${target.flattenToShortString()}", e)
                    null
                }
            } ?: return LaunchOutcome.Failed(
                FailureReason.NOT_FOUND,
                "${target.flattenToShortString()} is not installed or is not a ${noun(mode)}.",
            )
        val ownPackage = target.packageName == appContext.packageName
        if (!info.exported && !ownPackage) {
            return LaunchOutcome.Failed(FailureReason.NOT_EXPORTED, FailureReason.NOT_EXPORTED.explanation)
        }
        if (!info.isEnabled) {
            return LaunchOutcome.Failed(FailureReason.NOT_FOUND, "${target.flattenToShortString()} is disabled.")
        }
        val permission = requiredPermission(info)
        if (permission != null && appContext.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
            return LaunchOutcome.Failed(FailureReason.PERMISSION_DENIED, "Requires $permission.")
        }
        return null
    }

    private fun componentInfo(
        target: AndroidComponentName,
        mode: LaunchMode,
    ): ComponentInfo {
        val flags = PackageManager.MATCH_DISABLED_COMPONENTS.toLong()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val of = PackageManager.ComponentInfoFlags.of(flags)
            when (mode) {
                LaunchMode.START_ACTIVITY, LaunchMode.START_ACTIVITY_FOR_RESULT -> pm.getActivityInfo(target, of)
                LaunchMode.SEND_BROADCAST -> pm.getReceiverInfo(target, of)
                LaunchMode.START_SERVICE -> pm.getServiceInfo(target, of)
            }
        } else {
            @Suppress("DEPRECATION") // The only overloads before API 33.
            when (mode) {
                LaunchMode.START_ACTIVITY, LaunchMode.START_ACTIVITY_FOR_RESULT -> {
                    pm.getActivityInfo(
                        target,
                        flags.toInt(),
                    )
                }

                LaunchMode.SEND_BROADCAST -> {
                    pm.getReceiverInfo(target, flags.toInt())
                }

                LaunchMode.START_SERVICE -> {
                    pm.getServiceInfo(target, flags.toInt())
                }
            }
        }
    }

    private fun requiredPermission(info: ComponentInfo): String? =
        when (info) {
            is android.content.pm.ActivityInfo -> info.permission
            is android.content.pm.ServiceInfo -> info.permission
            else -> null
        }

    private fun noun(mode: LaunchMode): String =
        when (mode) {
            LaunchMode.START_ACTIVITY, LaunchMode.START_ACTIVITY_FOR_RESULT -> "activity"
            LaunchMode.SEND_BROADCAST -> "receiver"
            LaunchMode.START_SERVICE -> "service"
        }

    private fun classify(e: SecurityException): LaunchOutcome.Failed {
        val message = e.message.orEmpty()
        val reason =
            when {
                message.contains("not exported", ignoreCase = true) -> FailureReason.NOT_EXPORTED
                message.contains("permission", ignoreCase = true) -> FailureReason.PERMISSION_DENIED
                else -> FailureReason.SECURITY
            }
        return LaunchOutcome.Failed(reason, message.ifEmpty { reason.explanation })
    }

    private companion object {
        const val TAG = "IntentLauncher"
    }
}
