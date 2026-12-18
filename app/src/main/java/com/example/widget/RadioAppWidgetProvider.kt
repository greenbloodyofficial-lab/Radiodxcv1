package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.model.PlaybackStatus
import com.example.player.PlaybackStateBus
import com.example.player.RadioPlaybackService

class RadioAppWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, RadioAppWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                for (id in ids) {
                    updateWidget(context, manager, id)
                }
            }
        }

        private fun updateWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_dxcradio_player)
            val snap = PlaybackStateBus.snapshot.value
            val station = snap.activeStation
            val isPlaying = snap.status == PlaybackStatus.PLAYING
            val isBuffering = snap.status == PlaybackStatus.BUFFERING

            val badgeText = when {
                snap.isRecording -> "DXCRADIO • REC LIVE"
                isBuffering -> "DXCRADIO • CONNECTING"
                isPlaying -> "DXCRADIO • ON AIR"
                else -> "DXCRADIO • READY"
            }

            views.setTextViewText(R.id.widget_status_badge, badgeText)
            views.setTextViewText(
                R.id.widget_station_name,
                station?.nameSinhala ?: "Rangiri Sri Lanka"
            )
            views.setTextViewText(
                R.id.widget_station_sub,
                snap.icyMetadata
                    ?: station?.let { "${it.frequency} • ${it.category.displayLabel}" }
                    ?: "Sri Lanka Sinhala & Buddhist Radio"
            )

            views.setImageViewResource(
                R.id.widget_btn_play_pause,
                if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
            )
            views.setImageViewResource(
                R.id.widget_btn_favorite,
                if (station?.isFavorite == true) android.R.drawable.btn_star_big_on else android.R.drawable.btn_star_big_off
            )

            // Tap root or logo to open DXCRADIO
            val openAppPi = PendingIntent.getActivity(
                context,
                1001,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openAppPi)

            views.setOnClickPendingIntent(
                R.id.widget_btn_play_pause,
                serviceActionPendingIntent(context, 1002, RadioPlaybackService.ACTION_TOGGLE_PLAY_PAUSE)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_next,
                serviceActionPendingIntent(context, 1003, RadioPlaybackService.ACTION_NEXT_STATION)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_prev,
                serviceActionPendingIntent(context, 1004, RadioPlaybackService.ACTION_PREV_STATION)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_favorite,
                serviceActionPendingIntent(context, 1005, RadioPlaybackService.ACTION_TOGGLE_FAVORITE)
            )

            manager.updateAppWidget(appWidgetId, views)
        }

        private fun serviceActionPendingIntent(
            context: Context,
            requestCode: Int,
            action: String
        ): PendingIntent {
            val intent = Intent(context, RadioPlaybackService::class.java).apply {
                this.action = action
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    putExtra(RadioPlaybackService.EXTRA_STARTED_AS_FG, true)
                }
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                PendingIntent.getForegroundService(context, requestCode, intent, flags)
            } else {
                PendingIntent.getService(context, requestCode, intent, flags)
            }
        }
    }
}
