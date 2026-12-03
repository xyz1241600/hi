package com.ndavocab.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class VocabWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_NEXT_WORD = "com.ndavocab.app.ACTION_NEXT_WORD"

        fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val all = VocabRepository.getAll(context)
            if (all.isEmpty()) return
            val idx = VocabRepository.getWidgetIndex(context) % all.size
            val entry = all[idx]

            val views = RemoteViews(context.packageName, R.layout.widget_vocab)
            views.setTextViewText(R.id.tvWidgetTag, "${entry.examTag} • ${entry.category}")
            views.setTextViewText(R.id.tvWidgetTerm, entry.term)
            views.setTextViewText(R.id.tvWidgetPos, entry.pos)
            views.setTextViewText(R.id.tvWidgetMeaning, entry.meaning)

            val syn = entry.synonyms.take(2).joinToString(", ").ifEmpty { "—" }
            val ant = entry.antonyms.take(2).joinToString(", ").ifEmpty { "—" }
            views.setTextViewText(R.id.tvWidgetSyn, "SYN: $syn")
            views.setTextViewText(R.id.tvWidgetAnt, "ANT: $ant")

            val detailIntent = Intent(context, WordDetailActivity::class.java).apply {
                putExtra(WordDetailActivity.EXTRA_ID, entry.id)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val detailPi = PendingIntent.getActivity(
                context, widgetId, detailIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            views.setOnClickPendingIntent(R.id.widgetRoot, detailPi)

            val nextIntent = Intent(context, VocabWidgetProvider::class.java).apply {
                action = ACTION_NEXT_WORD
            }
            val nextPi = PendingIntent.getBroadcast(
                context, 0, nextIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            views.setOnClickPendingIntent(R.id.btnWidgetNext, nextPi)

            manager.updateAppWidget(widgetId, views)
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updateWidget(context, appWidgetManager, id)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_NEXT_WORD) {
            val all = VocabRepository.getAll(context)
            VocabRepository.advanceWidgetIndex(context, all.size)
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, VocabWidgetProvider::class.java))
            for (id in ids) updateWidget(context, manager, id)
        }
    }
}
