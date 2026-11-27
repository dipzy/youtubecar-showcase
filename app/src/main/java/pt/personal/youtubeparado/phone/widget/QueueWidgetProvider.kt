package pt.personal.youtubeparado.phone.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pt.personal.youtubeparado.R
import pt.personal.youtubeparado.di.WidgetEntryPoint
import pt.personal.youtubeparado.domain.model.PlaybackUiState
import pt.personal.youtubeparado.phone.MainActivity

class QueueWidgetProvider : android.appwidget.AppWidgetProvider() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pending = goAsync()
        scope.launch {
            try {
                val state = loadStateAsync(context)
                appWidgetIds.forEach { id ->
                    appWidgetManager.updateAppWidget(id, buildViews(context, state))
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, QueueWidgetProvider::class.java)
            val ids = mgr.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            val intent =
                Intent(context, QueueWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
            context.sendBroadcast(intent)
        }

        private suspend fun loadStateAsync(context: Context): PlaybackUiState =
            withContext(Dispatchers.Default) {
                val coordinator =
                    EntryPointAccessors
                        .fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
                        .playbackCoordinator()
                coordinator.state.value
            }

        fun buildViews(context: Context, state: PlaybackUiState): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_queue)
            val current = state.current
            views.setTextViewText(
                R.id.widget_title,
                current?.title?.take(60) ?: context.getString(R.string.widget_empty_title),
            )
            views.setTextViewText(
                R.id.widget_subtitle,
                if (state.queue.isEmpty()) {
                    context.getString(R.string.widget_empty_subtitle)
                } else {
                    context.getString(R.string.widget_queue_count, state.queue.size)
                },
            )
            val open =
                PendingIntent.getActivity(
                    context,
                    0,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            views.setOnClickPendingIntent(R.id.widget_root, open)
            return views
        }
    }
}