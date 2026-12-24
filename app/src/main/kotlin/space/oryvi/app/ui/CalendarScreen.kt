package space.oryvi.app.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import space.oryvi.app.OryviModel
import space.oryvi.app.R
import space.oryvi.app.Saved
import space.oryvi.core.CycleEngine
import space.oryvi.core.CycleState
import space.oryvi.core.DayLog
import space.oryvi.core.Flow
import space.oryvi.core.PeriodDays
import space.oryvi.core.Phase
import space.oryvi.core.Thing
import space.oryvi.core.Timing
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import space.oryvi.app.tr
import space.oryvi.app.Words

private enum class Mark { Logged, Predicted, Fertile, Note, Open, Thing }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(model: OryviModel, saved: Saved, today: LocalDate) {
    val state = remember(saved.data, today) { CycleEngine.state(saved.data, today) }
    val forecast = remember(state, today) { state?.let { CycleEngine.forecast(it, today, 6) }.orEmpty() }
    val fertile = state?.usefulFertileDays()
    var selected by remember { mutableStateOf<LocalDate?>(null) }
    var editing by remember { mutableStateOf<LocalDate?>(null) }
    /** Bleeding days while they're being marked, or null the rest of the time. */
    var marking by remember { mutableStateOf<Set<LocalDate>?>(null) }
    val things = remember(saved.data) { Thing.logged(saved.data) }
    /** One thing to follow across the month, with everything else turned down. */
    var showing by remember { mutableStateOf<Thing?>(null) }
    if (showing != null && showing !in things) showing = null
    val before = remember(saved.data) { PeriodDays.marked(saved.data) }
    val hasPhases = saved.data.settings.situation.hasPhases
    var telling by remember { mutableStateOf(false) }
    if (telling && state != null) TellSomeone(state) { telling = false }
    BackHandler(marking != null) { marking = null }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp)) {
        MonthGrid(
            today, selected, latest = if (marking != null) today else today.plusMonths(6),
            onSelect = { d -> val m = marking; if (m != null) marking = PeriodDays.tap(m, d, today, state?.periodLength ?: saved.data.settings.typicalPeriod ?: 5) else selected = if (selected == d) null else d },
            describe = { d -> marking?.let { return@MonthGrid if (d in it) tr("bleeding") else "" }
                val log = saved.data.logs[d]
                listOfNotNull(
                    log?.flow?.let { tr("{0} flow", tr(it.label)) }, tr("logged").takeIf { log != null && log.flow == null },
                    showing?.takeIf { it.on(log) }?.let { tr(it.name) },
                    tr("predicted period").takeIf { d.isAfter(today) && forecast.any { r -> d in r } },
                ).joinToString()
            },
            strong = { d -> val t = showing; if (t != null && marking == null) t.on(saved.data.logs[d]) else saved.data.logs[d]?.flow == Flow.Heavy && marking.let { m -> m == null || d in m } },
            draw = { d ->
                val m = marking
                if (m != null) { if (d in m) mark(Mark.Logged, if (saved.data.logs[d]?.flow == Flow.Heavy) 1f else .62f) else if (!d.isAfter(today)) mark(Mark.Open); return@MonthGrid }
                val log = saved.data.logs[d]
                showing?.let { t ->
                    if (log?.flow != null || d in saved.data.settings.knownStarts) mark(Mark.Logged, .22f)
                    if (t.on(log)) mark(Mark.Thing)
                    return@MonthGrid
                }
                when {
                    log?.flow != null -> mark(Mark.Logged, when (log.flow) { Flow.Spotting -> .28f; Flow.Light -> .5f; Flow.Medium -> .62f; else -> 1f })
                    d in saved.data.settings.knownStarts -> mark(Mark.Logged, .5f)
                    !d.isBefore(today) && forecast.any { d in it } -> mark(Mark.Predicted)
                    fertile?.contains(d) == true -> mark(Mark.Fertile)
                }
                if (log != null && (log.symptoms.isNotEmpty() || log.mood != null || log.note.isNotBlank())) mark(Mark.Note)
            },
        ) { d ->
            val log = saved.data.logs[d]
            Panel(Modifier.padding(vertical = 6.dp)) {
                Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 6.dp)) {
                    Text(d.title(), style = MaterialTheme.typography.titleMedium)
                    Text(
                        summary(log) ?: when {
                            d in saved.data.settings.knownStarts -> tr("Period started")
                            d.isAfter(today) -> tr("You can log this day once it arrives.")
                            else -> tr("Nothing logged.")
                        },
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (d.isAfter(today)) Spacer(Modifier.height(10.dp))
                    else TextButton({ editing = d }, Modifier.align(Alignment.End)) { Text(if (saved.data.draft(d).isEmpty) tr("Log this day") else tr("Edit")) }
                }
            }
        }
        val m = marking
        if (m == null) TextButton({ selected = null; marking = before }, Modifier.align(Alignment.CenterHorizontally).padding(top = 6.dp)) { Text(if (hasPhases) tr("Mark period days") else tr("Mark bleeding days")) }
        else Panel(Modifier.padding(vertical = 10.dp)) {
            Column(Modifier.padding(18.dp), Arrangement.spacedBy(12.dp)) {
                Text(tr("Tap the day it started and Oryvi fills in the usual length. Then tap any day to add or remove it."), style = MaterialTheme.typography.bodyLarge)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton({ marking = null }) { Text(tr("Cancel")) }
                    Spacer(Modifier.weight(1f))
                    Button({ model.periodDays(m); marking = null }, enabled = m != before) { Text(tr("Save")) }
                }
            }
        }
        if (m == null) {
        Spacer(Modifier.height(10.dp))
        FlowRow(Modifier.fillMaxWidth().padding(horizontal = 6.dp), Arrangement.spacedBy(22.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(10.dp)) {
            val t = showing
            Legend(if (saved.data.settings.situation.hasPhases) tr("Period") else tr("Bleed")) { mark(Mark.Logged, if (t == null) .62f else .22f) }
            if (t != null) Legend(tr(t.name)) { mark(Mark.Thing) } else {
                Legend(tr("Predicted")) { mark(Mark.Predicted) }
                if (fertile != null) Legend(tr("Fertile, est.")) { mark(Mark.Fertile) }
                Legend(tr("Notes")) { mark(Mark.Note) }
            }
        }
        if (things.isNotEmpty()) ThingPicker(saved, things, showing) { showing = it }
        val word = if (saved.data.settings.situation.hasPhases) tr("period") else tr("bleed")
        // Told as "around" a date, because each one further out is less certain.
        val next = forecast.take(3)
        if (next.isNotEmpty()) Panel(Modifier.padding(top = 18.dp)) {
            Column(Modifier.padding(18.dp), Arrangement.spacedBy(8.dp)) {
                Text(tr("Coming up"), style = MaterialTheme.typography.titleMedium)
                next.forEachIndexed { i, r ->
                    Row {
                        Text(if (r.start.isAfter(today)) tr("Around {0}", r.start.short()) else tr("Any day now"), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        Text(if (i == 0) tr("Next {0}", word) else tr("in {0}", weeks(today, r.start)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(tr("The further ahead, the rougher the guess."), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (hasPhases) Link(tr("Tell someone")) { telling = true }
            }
        }
        }
        Spacer(Modifier.height(PillSpace))
    }
    editing?.let { d -> LogSheet(d, saved.data.draft(d), saved.data.settings, { editing = null }, { n -> model.cycle { it.copy(customSymptoms = it.customSymptoms + n) } }) { model.log(d, it); editing = null } }
}

/** The dates in a message of the person's own, sent through whatever app they pick. No account, and nothing but these words leaves the phone. */
@Composable
private fun TellSomeone(s: CycleState, done: () -> Unit) {
    var words by remember { mutableStateOf(if (s.timing is Timing.Expected) tr("My next period is likely {0}.", s.nextPeriodRange.short()) else tr("My period could start any day now.")) }
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = done, title = { Text(tr("Tell someone")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(words, { words = it }, Modifier.fillMaxWidth(), label = { Text(tr("Message")) }, minLines = 2, maxLines = 6)
                Text(tr("Change the words however you like. Only these words are sent, only to the person you choose."), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton({ context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, words.trim()), null)); done() }, enabled = words.isNotBlank()) { Text(tr("Share")) } },
        dismissButton = { TextButton(done) { Text(tr("Cancel")) } },
    )
}

/** Chips for whatever this person logs. Choosing one marks its days, so a pattern can be seen and not only read about. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThingPicker(saved: Saved, things: List<Thing>, showing: Thing?, show: (Thing?) -> Unit) = Panel(Modifier.padding(top = 18.dp)) {
    Column(Modifier.padding(18.dp), Arrangement.spacedBy(10.dp)) {
        Text(tr("Show on the calendar"), style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // The ones logged most, plus the chosen one if it's further down.
            (things.take(10) + listOfNotNull(showing)).distinct().forEach { t -> Chip(t.name, t == showing) { show(if (t == showing) null else t) } }
        }
        Text(
            showing?.let { t -> tr("Logged on {0} so far.", days(remember(saved.data, t) { saved.data.logs.values.count(t::on) })) } ?: tr("Pick one to see which days it came."),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun weeks(from: LocalDate, to: LocalDate) = (java.time.temporal.ChronoUnit.DAYS.between(from, to) / 7).let { if (it == 1L) tr("1 week") else tr("{0} weeks", it) }

private fun summary(log: DayLog?): String? = log?.let {
    listOfNotNull(
        it.flow?.let { f -> if (f == Flow.Spotting) tr("Spotting") else tr("{0} flow", tr(f.label)) }, it.mood?.let { m -> tr(m) },
        it.symptoms.sorted().joinToString { x -> tr(x) }.ifEmpty { null }, it.pain?.let { p -> tr("Pain {0} out of 10", p) },
        it.temperature?.let { tr("Temperature added") }, it.ovulationTest?.let { t -> if (t) tr("Positive ovulation test") else tr("Negative ovulation test") },
        it.discharge?.let { x -> tr("Discharge") + ": " + tr(x.label).replaceFirstChar { c -> c.lowercase() } }, it.sex?.let { x -> tr("Sex") + ": " + tr(x.label).replaceFirstChar { c -> c.lowercase() } }, it.drive?.let { x -> tr("Sex drive") + ": " + tr(x.label).replaceFirstChar { c -> c.lowercase() } },
        it.taken.sorted().joinToString().ifEmpty { null }, it.note.ifBlank { null },
    ).joinToString("\n")
}

private fun DrawScope.mark(kind: Mark, strength: Float = 1f) {
    val r = size.minDimension * .42f
    when (kind) {
        Mark.Logged -> drawCircle(Phase.Menstrual.color.copy(alpha = strength), r)
        Mark.Predicted -> drawCircle(
            Phase.Menstrual.color, r,
            style = Stroke(1.6.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))),
        )
        // Kept faint: a wide guess must never outshine what was really logged.
        Mark.Fertile -> drawCircle(Phase.Ovulation.color.copy(alpha = .15f), r)
        Mark.Thing -> drawCircle(Phase.Follicular.color, r * .9f)
        // A day that can be tapped while marking.
        Mark.Open -> drawCircle(Phase.Menstrual.color.copy(alpha = .35f), r, style = Stroke(1.dp.toPx()))
        Mark.Note -> drawCircle(Phase.EarlyLuteal.color, 2.6.dp.toPx(), Offset(center.x, center.y + r * .74f))
    }
}

@Composable
private fun Legend(text: String, draw: DrawScope.() -> Unit) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Canvas(Modifier.size(26.dp)) { draw() }
    Text(text, style = MaterialTheme.typography.labelMedium)
}

/** A month of days. The chosen day opens [detail] right under its week. */
@Composable
fun MonthGrid(
    today: LocalDate,
    selected: LocalDate?,
    chosen: Set<LocalDate> = setOfNotNull(selected),
    latest: LocalDate,
    onSelect: (LocalDate) -> Unit,
    describe: (LocalDate) -> String = { "" },
    draw: DrawScope.(LocalDate) -> Unit = {},
    strong: (LocalDate) -> Boolean = { false },
    detail: @Composable (LocalDate) -> Unit = {},
) {
    var month by remember { mutableStateOf(YearMonth.from(selected ?: today)) }
    val locale = Words.locale
    val firstDay = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    val ink = MaterialTheme.colorScheme.onBackground
    val narrow = bigText()

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(month.format(Words.dates("MMMM yyyy")), Modifier.weight(1f).padding(start = 8.dp), style = MaterialTheme.typography.headlineMedium)
        IconButton({ month = month.minusMonths(1) }) { Icon(painterResource(R.drawable.ic_back), tr("Previous month")) }
        IconButton({ month = month.plusMonths(1) }, enabled = month < YearMonth.from(latest)) { Icon(painterResource(R.drawable.ic_forward), tr("Next month")) }
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        for (i in 0L..6L) Text(
            firstDay.plus(i).getDisplayName(if (narrow) TextStyle.NARROW else TextStyle.SHORT, locale), Modifier.weight(1f), textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    val first = month.atDay(1)
    val lead = offset(firstDay, first.dayOfWeek)
    val cells = List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    for (week in cells.chunked(7)) {
        Row(Modifier.fillMaxWidth()) {
            for (i in 0..6) {
                val d = week.getOrNull(i)
                if (d == null) Spacer(Modifier.weight(1f)) else {
                    val enabled = !d.isAfter(latest)
                    val on = d in chosen
                    Box(
                        Modifier.weight(1f).aspectRatio(1f).clip(CircleShape).clickable(enabled) { onSelect(d) }.semantics(mergeDescendants = true) {
                            contentDescription = listOf(d.long(), if (d == today) tr("today") else "", describe(d)).filter { it.isNotEmpty() }.joinToString()
                            this.selected = on
                        },
                        Alignment.Center,
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            draw(d)
                            if (on) drawCircle(ink, size.minDimension * .47f, style = Stroke(1.8.dp.toPx()))
                        }
                        Text(
                            d.dayOfMonth.toString(), color = if (strong(d)) Color(0xFF2A1636) else if (enabled) ink else ink.copy(alpha = .35f),
                            style = if (d == today) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                            textDecoration = if (d == today) androidx.compose.ui.text.style.TextDecoration.Underline else null,
                        )
                    }
                }
            }
        }
        val here = selected?.takeIf { it in week }
        // Remembers the last day so the panel keeps its text while it closes.
        var shown by remember(month) { mutableStateOf(here) }
        if (here != null && shown != here) shown = here
        AnimatedVisibility(here != null, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            shown?.let { detail(it) }
        }
    }
}

private fun offset(first: DayOfWeek, day: DayOfWeek) = (day.value - first.value + 7) % 7
