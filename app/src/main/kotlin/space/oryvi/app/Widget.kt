package space.oryvi.app

import space.oryvi.app.ui.short
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.res.ResourcesCompat
import space.oryvi.app.ui.nextLine
import space.oryvi.core.CycleEngine
import space.oryvi.core.Timing
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.concurrent.thread
import kotlin.math.min
import kotlin.math.sqrt

/** Home screen widgets. They show only a number unless the person asks for more, and never more while Oryvi is locked. */
abstract class Tile internal constructor(private val kind: Kind) : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = refresh(context)
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) = refresh(context)
    private fun refresh(context: Context) {
        val result = goAsync()
        thread {
            try { Widgets.show(context, Store(context).load(), kind) } catch (e: Exception) { /* Unreadable record: keep the last view. */ } finally { result.finish() }
        }
    }
}

/** Keeps the name it had when it was the only one, so widgets already on a home screen stay there. */
class Widget : Tile(Kind.Ring)
class PondWidget : Tile(Kind.Pond)
class AheadWidget : Tile(Kind.Ahead)
class MoodWidget : Tile(Kind.Mood)
class LogWidget : Tile(Kind.Log)

/** What a widget asked for when it opened the app. */
data class LogAsk(val mood: String?) {
    companion object {
        fun of(i: Intent?): LogAsk? = if (i?.action == LOG) LogAsk(i.getStringExtra(MOOD)?.takeIf { it in QUICK_MOODS }) else null
        internal const val LOG = "space.oryvi.app.LOG"
        internal const val MOOD = "mood"
    }
}

object Widgets {
    internal fun provider(kind: Kind): Class<out AppWidgetProvider> = when (kind) {
        Kind.Pond -> PondWidget::class.java; Kind.Ring -> Widget::class.java; Kind.Ahead -> AheadWidget::class.java
        Kind.Mood -> MoodWidget::class.java; Kind.Log -> LogWidget::class.java
    }

    /** Asks the phone's home screen to add one. False if that home screen can't. */
    internal fun add(c: Context, kind: Kind): Boolean {
        val m = AppWidgetManager.getInstance(c) ?: return false
        return m.isRequestPinAppWidgetSupported && m.requestPinAppWidget(ComponentName(c, provider(kind)), null, null)
    }

    fun show(c: Context, saved: Saved) = Kind.entries.forEach { show(c, saved, it) }

    internal fun show(c: Context, saved: Saved, kind: Kind) {
        val manager = AppWidgetManager.getInstance(c) ?: return
        val ids = manager.getAppWidgetIds(ComponentName(c, provider(kind))); if (ids.isEmpty()) return
        Words.use(saved.prefs)
        val sight = sight(saved, LocalDate.now(), kind)
        for (id in ids) manager.updateAppWidget(id, view(c, kind, sight, manager.getAppWidgetOptions(id)))
    }

    internal fun sight(saved: Saved, today: LocalDate, kind: Kind): Sight {
        val state = CycleEngine.state(saved.data, today)?.takeIf { it.timing !is Timing.Paused }
        val open = saved.prefs.widgetWords && !saved.prefs.lock
        // The dates stay on one line: "8 to 12 Jan" is one thing.
        val line = if (open && state != null) state.nextPeriodRange.short().let { r -> nextLine(state, saved.data.settings).replace(r, r.replace(' ', '\u00A0')) } else ""
        val title = when {
            !open || state == null -> ""
            kind == Kind.Pond -> tr("Day {0}", state.day)
            else -> state.nextPeriodRange.let { r ->
                val from = ChronoUnit.DAYS.between(today, r.start); val to = ChronoUnit.DAYS.between(today, r.end)
                if (state.timing is Timing.Expected && from > 0 && to > from) tr("In {0} to {1} days", from, to) else line
            }
        }
        return Sight(state, open, line, title, tr("How's today?"), tr("Today"), if (open) saved.data.logs[today]?.mood else null)
    }

    private fun view(c: Context, kind: Kind, s: Sight, size: Bundle): RemoteViews {
        // Upright, a widget is as wide as its smallest width and as tall as its greatest height.
        val usual = when (kind) { Kind.Pond -> 320 to 160; Kind.Ring -> 150 to 150; Kind.Ahead -> 320 to 90; Kind.Mood -> 320 to 100; Kind.Log -> 72 to 72 }
        val w = (size.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).takeIf { it > 0 } ?: usual.first).toFloat()
        val h = (size.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).takeIf { it > 0 } ?: usual.second).toFloat()
        val v = RemoteViews(c.packageName, R.layout.widget_picture)
        v.setImageViewBitmap(R.id.widget_day, picture(c, kind, w, h, s, night = false)); v.setImageViewBitmap(R.id.widget_night, picture(c, kind, w, h, s, night = true))
        v.setContentDescription(R.id.widget, listOf("Oryvi", if (kind == Kind.Log) tr("Log today") else if (kind == Kind.Mood) s.question else s.state?.let { tr("Day {0}", it.day) } ?: "", if (kind == Kind.Pond || kind == Kind.Ahead) s.line else "").filter { it.isNotEmpty() }.joinToString(". "))
        v.setOnClickPendingIntent(R.id.widget, if (kind == Kind.Log) log(c, null) else PendingIntent.getActivity(c, 2, Intent(c, MainActivity::class.java).addFlags(TO_APP), PendingIntent.FLAG_IMMUTABLE))
        v.setViewVisibility(R.id.widget_taps, if (kind == Kind.Mood) View.VISIBLE else View.GONE)
        if (kind == Kind.Mood) {
            listOf(R.id.widget_tap0, R.id.widget_tap1, R.id.widget_tap2, R.id.widget_tap3).forEachIndexed { i, id -> v.setOnClickPendingIntent(id, log(c, QUICK_MOODS[i])); v.setContentDescription(id, tr(QUICK_MOODS[i])) }
            v.setOnClickPendingIntent(R.id.widget_tap4, log(c, null)); v.setContentDescription(R.id.widget_tap4, tr("Log today"))
        }
        return v
    }

    private const val TO_APP = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP

    /** Opens today's log with the mood already picked. Nothing is saved until the person says so, which also keeps it behind the lock. */
    private fun log(c: Context, mood: String?): PendingIntent = PendingIntent.getActivity(
        c, 10 + QUICK_MOODS.indexOf(mood), Intent(c, MainActivity::class.java).setAction(LogAsk.LOG).putExtra(LogAsk.MOOD, mood).addFlags(TO_APP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    internal fun picture(c: Context, kind: Kind, w: Float, h: Float, s: Sight, night: Boolean): Bitmap {
        val screen = c.resources.displayMetrics.density
        // A widget's pictures travel to the home screen in one parcel, so very large ones are drawn a little softer.
        val scale = min(screen, sqrt(1_200_000f / (w * h)))
        val b = Bitmap.createBitmap((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        fun font(id: Int) = ResourcesCompat.getFont(c, id) ?: android.graphics.Typeface.DEFAULT
        val art = WidgetArt(font(R.font.poppins_light), font(R.font.poppins_regular), font(R.font.poppins_medium), night, c.resources.configuration.fontScale)
        art.draw(Canvas(b).apply { scale(scale, scale) }, kind, w, h, s)
        return b
    }
}
