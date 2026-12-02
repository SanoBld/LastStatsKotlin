package com.sanobld.laststats.system.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.graphics.Bitmap
import android.os.Bundle
import android.widget.RemoteViews
import com.sanobld.laststats.R
import kotlin.concurrent.thread

/** Shows the current (or last played) track with its cover. */
class NowPlayingWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        draw(context, manager, ids)
        val pending = try { goAsync() } catch (_: Throwable) { null }
        WidgetRefresher.refresh(context, NowPlayingWidgetProvider::class.java, track = true) { changed ->
            try {
                if (changed) draw(context, manager, ids)
            } finally {
                pending?.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle) {
        draw(context, manager, intArrayOf(id))
    }

    private fun draw(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val data = WidgetStore.data(context)
        val track = data.getString("track_name", "") ?: ""
        val artist = data.getString("artist_name", "") ?: ""
        val artUrl = data.getString("track_art", "") ?: ""
        val playing = data.getBoolean("is_playing", false)
        val palette = WidgetTheme.resolve(context, data)

        fun build(id: Int, art: Bitmap?): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_now_playing_default)
            if (track.isEmpty()) {
                views.setTextViewText(R.id.widget_track, context.getString(R.string.widget_no_scrobble))
                views.setTextViewText(R.id.widget_artist, "")
            } else {
                views.setTextViewText(R.id.widget_track, track)
                views.setTextViewText(R.id.widget_artist, artist)
            }
            views.setTextViewText(
                R.id.widget_status,
                if (playing) context.getString(R.string.widget_now_playing_status)
                else context.getString(R.string.widget_last_played_status),
            )
            WidgetBackground.apply(context, manager, id, views, palette)
            views.setInt(R.id.status_bg, "setColorFilter", palette.chip)
            views.setTextColor(R.id.widget_status, palette.onChip)
            views.setTextColor(R.id.widget_track, palette.text)
            views.setTextColor(R.id.widget_artist, palette.muted)
            if (art != null) views.setImageViewBitmap(R.id.widget_art, art)
            WidgetUtils.setOpenAppIntent(context, views, R.id.widget_root)
            return views
        }
        for (id in ids) manager.updateAppWidget(id, build(id, null))

        // The cover loads on another thread: push a second update when it is ready.
        thread {
            val bitmap = WidgetImageLoader.fetch(artUrl) ?: return@thread
            for (id in ids) manager.updateAppWidget(id, build(id, bitmap))
        }
    }
}
