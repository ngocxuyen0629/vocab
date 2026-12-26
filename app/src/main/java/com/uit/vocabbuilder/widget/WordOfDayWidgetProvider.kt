package com.uit.vocabbuilder.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.uit.vocabbuilder.MainActivity
import com.uit.vocabbuilder.R

/**
 * Widget "Từ của ngày". Bấm vào mở app ở màn Chi tiết của từ đó.
 *
 * Android chỉ cho `updatePeriodMillis` tối thiểu 30 phút nên không đủ để đổi từ đúng lúc sang ngày; vì vậy
 * ngoài chu kỳ đó còn đặt báo thức không chính xác vào ngay sau nửa đêm, và làm mới khi đổi giờ / múi giờ.
 */
class WordOfDayWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val views = views(context, WordOfDayWidget.wordAt(System.currentTimeMillis()))
        appWidgetIds.forEach { manager.updateAppWidget(it, views) }
        scheduleNextRefresh(context)
    }

    override fun onEnabled(context: Context) = scheduleNextRefresh(context)

    override fun onDisabled(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(refreshIntent(context))
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_REFRESH, Intent.ACTION_DATE_CHANGED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, WordOfDayWidgetProvider::class.java))
                if (ids.isNotEmpty()) onUpdate(context, manager, ids)
            }
        }
    }

    private fun views(context: Context, word: String): RemoteViews {
        val open = PendingIntent.getActivity(
            context,
            OPEN_REQUEST_CODE,
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_WORD, word)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            // UPDATE_CURRENT: từ đổi mỗi ngày nên PendingIntent cũ phải mang từ mới.
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return RemoteViews(context.packageName, R.layout.widget_word_of_day).apply {
            setTextViewText(R.id.widget_word, word)
            setOnClickPendingIntent(R.id.widget_root, open)
        }
    }

    private fun scheduleNextRefresh(context: Context) {
        val at = WordOfDayWidget.nextRefreshAt(System.currentTimeMillis())
        // Không chính xác từng giây (không cần quyền báo thức chính xác) là đủ cho việc đổi từ lúc nửa đêm.
        context.getSystemService(AlarmManager::class.java)
            .setAndAllowWhileIdle(AlarmManager.RTC, at, refreshIntent(context))
    }

    private fun refreshIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, WordOfDayWidgetProvider::class.java).setAction(ACTION_REFRESH),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private companion object {
        const val ACTION_REFRESH = "com.uit.vocabbuilder.widget.REFRESH"

        // Khác 0 của thông báo nhắc học: trùng request code thì hai PendingIntent là một và ghi đè extra của nhau.
        const val OPEN_REQUEST_CODE = 1
    }
}
