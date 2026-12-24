package space.oryvi.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import space.oryvi.app.ui.nextLine
import space.oryvi.core.CycleEngine
import space.oryvi.core.Timing
import java.time.LocalDate
import kotlin.concurrent.thread

/** Shows only the day number unless the person asks for words. With the app lock on, it's always just the number. */
class Widget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val result = goAsync()
        thread {
            try { show(context, Store(context).load()) } catch (e: Exception) { /* Unreadable record: keep the last view. */ } finally { result.finish() }
        }
    }

    companion object {
        fun show(c: Context, saved: Saved) {
            val manager = AppWidgetManager.getInstance(c) ?: return
            val me = ComponentName(c, Widget::class.java)
            if (manager.getAppWidgetIds(me).isEmpty()) return
            Words.use(saved.prefs)
            val settings = saved.data.settings
            val state = CycleEngine.state(saved.data, LocalDate.now())?.takeIf { it.timing !is Timing.Paused }
            val words = saved.prefs.widgetWords && !saved.prefs.lock && state != null
            val view = RemoteViews(c.packageName, R.layout.widget).apply {
                setTextViewText(R.id.widget_number, state?.day?.toString() ?: "Oryvi")
                setTextViewText(R.id.widget_line, if (words) nextLine(state!!, settings) else "")
                setViewVisibility(R.id.widget_line, if (words) View.VISIBLE else View.GONE)
                setOnClickPendingIntent(R.id.widget, PendingIntent.getActivity(c, 2, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
            }
            manager.updateAppWidget(me, view)
        }
    }
}
