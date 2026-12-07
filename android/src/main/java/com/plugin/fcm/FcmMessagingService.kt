package com.plugin.fcm

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.tauri.plugin.JSObject
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

class FcmMessagingService : FirebaseMessagingService() {

    companion object {
        private const val META_DEFAULT_ICON = "com.google.firebase.messaging.default_notification_icon"
        private val notificationIdCounter = AtomicInteger(1000)
    }

    override fun onNewToken(token: String) {
        val plugin = FcmPlugin.instance
        if (plugin != null) {
            plugin.trigger("token-refresh", JSObject().put("token", token))
        } else {
            // Cold start: buffer token in SharedPreferences for later retrieval
            getSharedPreferences("fcm_plugin", Context.MODE_PRIVATE)
                .edit().putString("fcm_token", token).apply()
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val notification = message.notification ?: return
        if (FcmPlugin.shouldSuppressForeground(message.data)) return
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val channelId = notification.channelId ?: "default"
        if (channelId == "default") {
            ensureDefaultChannel()
        }

        val title = resolveLocalized(
            notification.title,
            notification.titleLocalizationKey,
            notification.titleLocalizationArgs,
        )
        val body = resolveLocalized(
            notification.body,
            notification.bodyLocalizationKey,
            notification.bodyLocalizationArgs,
        )

        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            // Matches what FCM adds on background notification taps so FcmPlugin.receiveNotificationTap picks it up.
            putExtra("google.message_id", message.messageId ?: UUID.randomUUID().toString())
            for ((key, value) in message.data) {
                putExtra(key, value)
            }
        }

        val tag = notification.tag
        val notificationId = if (tag != null) 0 else notificationIdCounter.incrementAndGet()
        val requestCode = (tag ?: message.messageId ?: notificationId.toString()).hashCode()
        val pendingIntent = launchIntent?.let {
            PendingIntent.getActivity(
                this,
                requestCode,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        val builder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(resolveSmallIcon(notification.icon))
            .setAutoCancel(true)

        if (title != null) builder.setContentTitle(title)
        if (body != null) builder.setContentText(body)
        if (pendingIntent != null) builder.setContentIntent(pendingIntent)

        NotificationManagerCompat.from(this).notify(tag, notificationId, builder.build())
    }

    private fun resolveLocalized(text: String?, locKey: String?, locArgs: Array<String>?): String? {
        if (text != null) return text
        if (locKey == null) return null
        val resId = resources.getIdentifier(locKey, "string", packageName)
        if (resId == 0) return null
        return if (locArgs != null && locArgs.isNotEmpty()) {
            getString(resId, *locArgs)
        } else {
            getString(resId)
        }
    }

    private fun resolveSmallIcon(icon: String?): Int {
        if (icon != null) {
            val id = resources.getIdentifier(icon, "drawable", packageName)
            if (id != 0) return id
        }
        val metaData = try {
            packageManager.getApplicationInfo(packageName, PackageManager.GET_META_DATA).metaData
        } catch (_: Exception) {
            null
        }
        val defaultIcon = metaData?.getInt(META_DEFAULT_ICON, 0) ?: 0
        return if (defaultIcon != 0) defaultIcon else applicationInfo.icon
    }

    private fun ensureDefaultChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = NotificationManagerCompat.from(this)
            if (manager.getNotificationChannel("default") == null) {
                val channel = NotificationChannel(
                    "default",
                    "Default",
                    NotificationManager.IMPORTANCE_DEFAULT,
                )
                manager.createNotificationChannel(channel)
            }
        }
    }
}
