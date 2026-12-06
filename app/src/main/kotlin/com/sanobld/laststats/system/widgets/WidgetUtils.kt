package com.sanobld.laststats.system.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.util.SizeF
import android.widget.RemoteViews
import com.sanobld.laststats.MainActivity
import com.sanobld.laststats.system.WidgetHost
import com.sanobld.laststats.system.WidgetNames

/** Where the values for the widgets are kept. The app writes them, the widgets read them. */
object WidgetStore {
    private const val FILE = "laststats_widgets"

    fun data(context: Context): SharedPreferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
}

/** Small helpers shared by every home screen widget. */
object WidgetUtils {
    /** Opens the app when the person taps the widget. */
    fun setOpenAppIntent(context: Context, views: RemoteViews, viewId: Int) {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        val pending = PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(viewId, pending)
    }

    /**
     * A widget that follows its size. Android 12 and later picks the layout itself while the widget is
     * resized: only the number, then a pill, then the full card. Older versions get the full layout.
     */
    fun responsiveViews(tiny: RemoteViews, pill: RemoteViews, full: RemoteViews): RemoteViews =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            RemoteViews(
                mapOf(
                    SizeF(40f, 40f) to tiny,
                    SizeF(110f, 40f) to pill,
                    SizeF(130f, 130f) to full,
                ),
            )
        } else {
            full
        }

    /** Provider classes by the names the shared code uses. */
    fun providerClass(name: String): Class<*>? = when (name) {
        WidgetNames.SCROBBLES -> ScrobbleCountWidgetProvider::class.java
        WidgetNames.NOW_PLAYING -> NowPlayingWidgetProvider::class.java
        WidgetNames.LOVED -> LovedCountWidgetProvider::class.java
        WidgetNames.WEEKLY -> WeeklyScrobblesWidgetProvider::class.java
        WidgetNames.RECAP -> RecapWidgetProvider::class.java
        WidgetNames.HEATMAP -> HeatmapWidgetProvider::class.java
        WidgetNames.OVERVIEW -> OverviewWidgetProvider::class.java
        WidgetNames.OV_PLAYS -> OverviewPlaysWidgetProvider::class.java
        WidgetNames.OV_TOP -> OverviewTopWidgetProvider::class.java
        WidgetNames.TODAY -> TodayWidgetProvider::class.java
        WidgetNames.STREAK -> StreakWidgetProvider::class.java
        WidgetNames.TOP_ARTIST -> TopArtistWidgetProvider::class.java
        WidgetNames.WEEK_CHART -> WeekChartWidgetProvider::class.java
        else -> null
    }
}

/** What the shared code uses to send values to the widgets and to ask for a redraw. */
class AndroidWidgets(private val context: Context) : WidgetHost {
    override val supported: Boolean = true

    override fun save(values: Map<String, Any>) {
        val edit = WidgetStore.data(context).edit()
        for ((k, v) in values) {
            when (v) {
                is String -> edit.putString(k, v)
                is Boolean -> edit.putBoolean(k, v)
                is Long -> edit.putLong(k, v)
                is Int -> edit.putLong(k, v.toLong())
                else -> edit.putString(k, v.toString())
            }
        }
        edit.apply()
    }

    override fun update(providers: List<String>) {
        try {
            val manager = AppWidgetManager.getInstance(context)
            for (name in providers) {
                val cls = WidgetUtils.providerClass(name) ?: continue
                val ids = manager.getAppWidgetIds(ComponentName(context, cls))
                if (ids.isEmpty()) continue
                context.sendBroadcast(
                    Intent(context, cls)
                        .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids),
                )
            }
        } catch (_: Throwable) {
        }
    }
}
