package com.sanobld.laststats.system.notifications

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.sanobld.laststats.MainActivity
import com.sanobld.laststats.R
import com.sanobld.laststats.core.L
import com.sanobld.laststats.core.tx
import com.sanobld.laststats.system.ActiveNotification
import com.sanobld.laststats.system.ActivityBridge
import com.sanobld.laststats.system.NotifAction
import com.sanobld.laststats.system.NotifStyle
import com.sanobld.laststats.system.NotificationHost
import com.sanobld.laststats.system.NotificationSpec

/** Names of the extras that travel with a notification, a button or a tap. */
object NotifIntents {
    const val PAYLOAD = "ls_payload"
    const val ACTION = "ls_action"
    const val ID = "ls_nid"
}

/** Builds the Android notification for one [NotificationSpec]. */
object NotificationBuilder {
    private fun label(a: NotifAction): String = when (a) {
        NotifAction.MarkRead -> tx("ntf_act_read")
        NotifAction.MarkAll -> tx("ntf_act_read_all")
        NotifAction.Install -> tx("ntf_act_install")
        NotifAction.DownloadUpdate -> L.settingsDownload
    }

    private val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    private fun openApp(context: Context, spec: NotificationSpec, action: NotifAction?, code: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(NotifIntents.PAYLOAD, spec.payload)
            .putExtra(NotifIntents.ID, spec.id)
        if (action != null) intent.putExtra(NotifIntents.ACTION, action.id)
        return PendingIntent.getActivity(context, code, intent, flags)
    }

    private fun broadcast(context: Context, spec: NotificationSpec, action: NotifAction, code: Int): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java)
            .setAction("com.sanobld.laststats.NOTIFICATION_ACTION")
            .putExtra(NotifIntents.ACTION, action.id)
            .putExtra(NotifIntents.PAYLOAD, spec.payload)
            .putExtra(NotifIntents.ID, spec.id)
        return PendingIntent.getBroadcast(context, code, intent, flags)
    }

    fun build(context: Context, spec: NotificationSpec): Notification {
        val b = NotificationCompat.Builder(context, spec.channel.id)
            .setSmallIcon(R.drawable.ic_stat_laststats)
            .setColor(spec.colorArgb)
            .setContentTitle(spec.title)
            .setContentText(spec.body)
            .setAutoCancel(spec.autoCancel)
            .setOngoing(spec.ongoing)
            .setOnlyAlertOnce(spec.onlyAlertOnce)
            .setPriority(if (spec.important) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openApp(context, spec, null, spec.id * 16))
            .addExtras(Bundle().apply { putString(NotifIntents.PAYLOAD, spec.payload) })

        when (spec.style) {
            NotifStyle.Plain -> Unit
            NotifStyle.BigText -> b.setStyle(NotificationCompat.BigTextStyle().bigText(spec.body))
            NotifStyle.Inbox -> {
                val s = NotificationCompat.InboxStyle().setBigContentTitle(spec.title)
                for (line in spec.lines) s.addLine(line)
                if (spec.lines.isEmpty()) s.addLine(spec.body)
                b.setStyle(s)
            }
        }

        if (spec.progress >= 0 || spec.indeterminate) {
            b.setProgress(spec.progressMax.coerceAtLeast(0), spec.progress.coerceAtLeast(0), spec.indeterminate)
        }

        spec.actions.forEachIndexed { index, a ->
            val code = spec.id * 16 + 1 + index
            // Buttons that show the app (install, download) go straight to the activity: Android 12 blocks
            // starting an activity from a receiver.
            val pending = when (a) {
                NotifAction.Install, NotifAction.DownloadUpdate -> openApp(context, spec, a, code)
                else -> broadcast(context, spec, a, code)
            }
            b.addAction(0, label(a), pending)
        }
        return b.build()
    }
}

/** Shows notifications on Android. */
class AndroidNotifications(private val context: Context) : NotificationHost {
    private val manager = NotificationManagerCompat.from(context)

    override val supported: Boolean = true

    @Volatile
    private var channelsReady = false

    /** Creates the channels once strings are loaded (names are translated). */
    fun ensureChannels() {
        if (channelsReady) return
        channelsReady = true
        try {
            NotificationChannels.create(context)
        } catch (_: Throwable) {
        }
    }

    override fun hasPermission(): Boolean = manager.areNotificationsEnabled()

    override suspend fun requestPermission(): Boolean {
        if (hasPermission()) return true
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            return hasPermission()
        }
        ActivityBridge.requestNotifications()
        return hasPermission()
    }

    @android.annotation.SuppressLint("MissingPermission")
    override fun post(spec: NotificationSpec) {
        if (!hasPermission()) return
        ensureChannels()
        try {
            manager.notify(spec.id, NotificationBuilder.build(context, spec))
        } catch (_: Throwable) {
        }
    }

    override fun cancel(id: Int) {
        manager.cancel(id)
    }

    override fun active(): List<ActiveNotification> = try {
        val system = context.getSystemService(android.app.NotificationManager::class.java)
        system.activeNotifications.map {
            val extras = it.notification.extras
            ActiveNotification(
                id = it.id,
                channelId = it.notification.channelId.orEmpty(),
                body = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty(),
                payload = extras.getString(NotifIntents.PAYLOAD).orEmpty(),
            )
        }
    } catch (_: Throwable) {
        emptyList()
    }

    override fun startDownloadService(spec: NotificationSpec) {
        ensureChannels()
        try {
            DownloadForegroundService.start(context, spec)
        } catch (_: Throwable) {
            // The system refused a foreground service: a normal notification still shows the progress.
            post(spec)
        }
    }

    override fun stopDownloadService() {
        try {
            context.stopService(Intent(context, DownloadForegroundService::class.java))
        } catch (_: Throwable) {
        }
    }
}
