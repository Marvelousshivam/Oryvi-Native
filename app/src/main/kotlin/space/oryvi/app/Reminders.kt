package space.oryvi.app

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import space.oryvi.core.CycleEngine
import space.oryvi.core.HeadsUp
import space.oryvi.core.Timing
import space.oryvi.core.Usual
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.concurrent.thread

/** Alarms set on the phone itself. They stay vague unless the person chose plain words, since others may see the lock screen. */
object Reminders {
    private const val CHANNEL = "reminders"
    const val DAILY = "space.oryvi.DAILY"
    const val CHANGE = "space.oryvi.CHANGE"
    const val MINUTE = "minute"

    private fun pending(c: Context, action: String, minute: Int = 0) = PendingIntent.getBroadcast(
        c, if (action == CHANGE) 3 else 1, Intent(c, ReminderReceiver::class.java).setAction(action).putExtra(MINUTE, minute),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    fun cancel(c: Context) = c.getSystemService(AlarmManager::class.java).let { it.cancel(pending(c, DAILY)); it.cancel(pending(c, CHANGE)) }

    /** Sets the next alarm only. Each one sets the one after it when it fires. */
    fun schedule(c: Context, saved: Saved) {
        val p = saved.prefs; val alarms = c.getSystemService(AlarmManager::class.java)
        cancel(c)
        if (p.changeAt > System.currentTimeMillis()) alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, p.changeAt, pending(c, CHANGE))
        val times = saved.data.settings.medicines.map { it.at } + listOfNotNull((p.reminderHour * 60).takeIf { p.periodReminder || p.dailyReminder || p.kitReminder || p.usualReminder || saved.data.settings.birthControl != null })
        val now = LocalDateTime.now()
        val next = times.distinct().map { m -> now.toLocalDate().atTime(m / 60, m % 60).let { if (it.isAfter(now)) it else it.plusDays(1) } }.minOrNull() ?: return
        alarms.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP, next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), pending(c, DAILY, next.hour * 60 + next.minute),
        )
    }

    fun check(c: Context, saved: Saved, minute: Int) {
        val today = LocalDate.now()
        val p = saved.prefs
        Words.use(p)
        val taken = saved.data.logs[today]?.taken.orEmpty()
        val plain = p.openWords
        val due = saved.data.settings.medicines.filter { it.at == minute && it.name !in taken }
        if (due.isNotEmpty()) show(c, 2, if (plain) tr("Time for {0}", due.joinToString { it.name }) else tr("Time for something on your list"))
        if (minute != p.reminderHour * 60) return
        saved.data.settings.birthControl?.next(today)?.takeIf { it.first == today }?.let { (_, step) -> show(c, 4, if (plain) tr("Today") + ": " + tr(step.label).replaceFirstChar { it.lowercase() } else tr("Something on your list is due today")) }
        val state = CycleEngine.state(saved.data, today)
        val timing = state?.timing
        val word = if (saved.data.settings.situation.hasPhases) tr("period") else tr("bleed")
        val usual = if (p.usualReminder) Usual.warning(saved.data, today) else null
        val text = when {
            p.periodReminder && state != null && HeadsUp.due(state, today, p.periodAhead) -> if (plain) tr("Your {0} may start soon", word) else tr("Something may come up soon")
            usual != null -> if (plain) tr("Going by your past cycles, this may come in a few days: {0}", tr(usual.name)) else tr("Something may come up soon")
            p.kitReminder && CycleEngine.kitReminderDue(saved.data, today) -> if (plain) tr("Your {0} is near. Time to restock?", word) else tr("Something to pick up this week")
            p.periodReminder && timing is Timing.Late && timing.days % 7 == 0 -> if (plain) (if (saved.data.settings.varies) tr("Has your {0} started?", word) else tr("Has your {0} started? It's later than usual.", word)) else tr("Your calendar could use an update")
            p.dailyReminder && today !in saved.data.logs -> tr("How was today?")
            else -> return
        }
        show(c, 1, text)
    }

    fun change(c: Context, plain: Boolean) = show(c, 3, if (plain) tr("Time to change your pad or tampon") else tr("Time for a quick break"))

    private fun show(c: Context, id: Int, text: String) {
        if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, tr("Reminders"), NotificationManager.IMPORTANCE_DEFAULT))
        nm.notify(
            id,
            Notification.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_today)
                .setContentTitle(text)
                .setAutoCancel(true)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setContentIntent(PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
                .build(),
        )
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        thread {
            try {
                val read = runCatching { Store(context).load() }.onSuccess { Words.use(it.prefs) }
                // Doesn't need the record, so it still works if that can't be opened.
                if (intent.action == Reminders.CHANGE) Reminders.change(context, read.getOrNull()?.prefs?.openWords == true)
                val saved = read.getOrThrow()
                if (intent.action == Reminders.DAILY) Reminders.check(context, saved, intent.getIntExtra(Reminders.MINUTE, 0))
                Reminders.schedule(context, saved)
            } catch (e: Exception) {
                // Unreadable record: the app explains it when it's next opened.
            } finally { result.finish() }
        }
    }
}
