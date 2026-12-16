package io.github.mikejhill.activityworkbench.platform.packages

import android.content.Intent
import android.net.Uri
import io.github.mikejhill.activityworkbench.core.domain.ComponentKind

/**
 * Android does not expose other apps' intent filters, so the scanner asks which components
 * answer a fixed set of common intents. Each probe that resolves to a component adds its
 * action to that component's known actions. Phase 2 replaces this with manifest parsing.
 */
internal data class ActionProbe(
    val kind: ComponentKind,
    val action: String,
    val data: String? = null,
    val type: String? = null,
    val category: String? = null,
) {
    fun toIntent(packageName: String?): Intent {
        val intent = Intent(action)
        val uri = data?.let(Uri::parse)
        when {
            uri != null && type != null -> intent.setDataAndType(uri, type)
            uri != null -> intent.setData(uri)
            type != null -> intent.setType(type)
        }
        category?.let(intent::addCategory)
        packageName?.let(intent::setPackage)
        return intent
    }

    companion object {
        private fun activity(
            action: String,
            data: String? = null,
            type: String? = null,
            category: String? = null,
        ) = ActionProbe(ComponentKind.ACTIVITY, action, data, type, category)

        private fun service(action: String) = ActionProbe(ComponentKind.SERVICE, action)

        private fun receiver(
            action: String,
            data: String? = null,
        ) = ActionProbe(ComponentKind.RECEIVER, action, data)

        private const val ANY = "*/*"

        val ALL: List<ActionProbe> =
            listOf(
                activity(Intent.ACTION_MAIN),
                activity(Intent.ACTION_VIEW, data = "https://example.com"),
                activity(Intent.ACTION_VIEW, data = "http://example.com"),
                activity(Intent.ACTION_VIEW, data = "geo:0,0"),
                activity(Intent.ACTION_VIEW, data = "tel:0"),
                activity(Intent.ACTION_VIEW, data = "mailto:a@example.com"),
                activity(Intent.ACTION_VIEW, data = "market://details?id=x"),
                activity(Intent.ACTION_VIEW, data = "content://x/y", type = ANY),
                activity(Intent.ACTION_SEND, type = ANY),
                activity(Intent.ACTION_SEND_MULTIPLE, type = ANY),
                activity(Intent.ACTION_SENDTO, data = "mailto:a@example.com"),
                activity(Intent.ACTION_SENDTO, data = "smsto:0"),
                activity(Intent.ACTION_EDIT, data = "content://x/y", type = ANY),
                activity(Intent.ACTION_PICK, type = ANY),
                activity(Intent.ACTION_GET_CONTENT, type = ANY),
                activity(Intent.ACTION_OPEN_DOCUMENT, type = ANY),
                activity(Intent.ACTION_DIAL),
                activity(Intent.ACTION_DIAL, data = "tel:0"),
                activity(Intent.ACTION_SEARCH),
                activity(Intent.ACTION_WEB_SEARCH),
                activity(Intent.ACTION_ASSIST),
                activity(Intent.ACTION_VOICE_COMMAND),
                activity(Intent.ACTION_CREATE_SHORTCUT),
                activity(Intent.ACTION_APPLICATION_PREFERENCES),
                activity(Intent.ACTION_MANAGE_NETWORK_USAGE),
                activity(Intent.ACTION_PROCESS_TEXT, type = "text/plain"),
                activity(Intent.ACTION_SET_WALLPAPER),
                activity("android.media.action.IMAGE_CAPTURE"),
                activity("android.media.action.VIDEO_CAPTURE"),
                activity("android.media.action.STILL_IMAGE_CAMERA"),
                activity("android.intent.action.SHOW_ALARMS"),
                activity("android.intent.action.SET_ALARM"),
                activity("android.intent.action.SET_TIMER"),
                activity("android.intent.action.MEDIA_PLAY_FROM_SEARCH"),
                activity("android.service.quicksettings.action.QS_TILE_PREFERENCES"),
                activity("android.intent.action.NOTIFICATION_PREFERENCES"),
                service("android.service.quicksettings.action.QS_TILE"),
                service("android.accessibilityservice.AccessibilityService"),
                service("android.service.notification.NotificationListenerService"),
                service("android.view.InputMethod"),
                service("android.service.wallpaper.WallpaperService"),
                service("android.service.dreams.DreamService"),
                service("android.media.browse.MediaBrowserService"),
                service("android.telecom.InCallService"),
                service("android.service.autofill.AutofillService"),
                service("android.service.voice.VoiceInteractionService"),
                service("android.nfc.cardemulation.action.HOST_APDU_SERVICE"),
                service("android.accounts.AccountAuthenticator"),
                service("android.content.SyncAdapter"),
                service("android.service.controls.ControlsProviderService"),
                receiver("android.appwidget.action.APPWIDGET_UPDATE"),
                receiver(Intent.ACTION_BOOT_COMPLETED),
                receiver(Intent.ACTION_LOCKED_BOOT_COMPLETED),
                receiver(Intent.ACTION_MY_PACKAGE_REPLACED),
                receiver(Intent.ACTION_PACKAGE_ADDED, data = "package:x"),
                receiver(Intent.ACTION_TIMEZONE_CHANGED),
                receiver(Intent.ACTION_LOCALE_CHANGED),
                receiver(Intent.ACTION_MEDIA_BUTTON),
                receiver("android.provider.Telephony.SMS_RECEIVED"),
                receiver("android.app.action.DEVICE_ADMIN_ENABLED"),
                receiver(Intent.ACTION_POWER_CONNECTED),
            )
    }
}
