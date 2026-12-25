package space.oryvi.app.ui

import java.time.temporal.ChronoUnit.DAYS
import space.oryvi.core.Timing
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.width
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import space.oryvi.app.OryviModel
import space.oryvi.app.Saved
import space.oryvi.core.BodyPatterns
import space.oryvi.core.CycleEngine
import space.oryvi.core.CycleStatus
import space.oryvi.core.Moment
import space.oryvi.core.PastCycle
import space.oryvi.core.Pattern
import space.oryvi.core.Patterns
import space.oryvi.core.Phase
import space.oryvi.core.Summary
import java.time.LocalDate
import kotlin.math.roundToInt
import space.oryvi.app.tr

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PatternsScreen(model: OryviModel, saved: Saved, today: LocalDate, still: Boolean, read: (String) -> Unit) {
    val data = saved.data
    val past = remember(data, today) { CycleEngine.pastCycles(data, today).reversed() }
    val found = remember(data, today) { Patterns.find(data, today) }
    val moods = remember(data, today) { BodyPatterns.moods(data, today) }
    val body = remember(data, today) { BodyPatterns.find(data, today) }
    val record = remember(data, today) { CycleEngine.trackRecord(data, today) }
    var parts by remember { mutableStateOf(Summary.usual) }
    val word = if (data.settings.situation.hasPhases) tr("period") else tr("bleed")
    val type = MaterialTheme.typography
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    val now = remember(data, today) { CycleEngine.state(data, today)?.takeIf { it.timing !is Timing.Paused && it.timing !is Timing.NeedsUpdate } }
    val scroll = rememberScrollState(); val clock = pondClock(still, scroll.isScrollInProgress)

    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 18.dp, vertical = 16.dp), Arrangement.spacedBy(12.dp)) {
        Text(tr("Your patterns"), Modifier.padding(start = 6.dp).semantics { heading() }, style = type.headlineMedium)
        if (past.isEmpty()) {
            LotusMark(.3f, still, Modifier.fillMaxWidth().height(220.dp))
            Text(tr("Your first full cycle shows up here once you've logged two {0}s. You can add earlier ones in the calendar.", word), Modifier.padding(horizontal = 6.dp), style = type.bodyLarge)
        } else {
            val counted = past.filter { it.status == CycleStatus.Counted }
            if (counted.isNotEmpty()) NumbersPond(counted.map { it.length }.average().roundToInt(), counted.minOf { it.length }, counted.maxOf { it.length }, past.map { it.bleedDays }.average().roundToInt(), clock)
            Panel {
                Column(Modifier.padding(vertical = 12.dp)) {
                    Text(tr("Your year"), Modifier.padding(horizontal = 18.dp), style = type.titleLarge)
                    Text(tr("One bead a day, with bleeding in pink. Tap a cycle if something unusual happened."), Modifier.padding(horizontal = 18.dp).padding(bottom = 6.dp), style = type.bodyMedium, color = quiet)
                    // Sized by cycles that count. Past 60 days the beads would be too small to see, so those run off the edge.
                    val longest = maxOf(past.take(12).filter { it.status == CycleStatus.Counted }.maxOfOrNull { it.length } ?: 28, now?.day ?: 0, 28).coerceAtMost(60)
                    if (now != null) CycleBeads(now.cycleStart, now.day, CycleEngine.periods(data, today).lastOrNull()?.let { (DAYS.between(it.start, it.lastDay) + 1).toInt() } ?: 0, longest, still, today = true, modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp))
                    past.take(12).forEach { c -> CycleRow(c, longest, still) { out ->
                        model.cycle { s -> s.copy(excluded = if (out) s.excluded + c.start else s.excluded - c.start) }
                    } }
                }
            }
            if (record != null) GuessPanel(record, word, still)
        }
        Panel {
            Column(Modifier.padding(18.dp), Arrangement.spacedBy(12.dp)) {
                Text(tr("What keeps coming back"), style = type.titleLarge)
                if (found.isEmpty()) Text(tr("Nothing repeats clearly yet. Oryvi points out a symptom once it has come at the same time in at least 3 cycles."), style = type.bodyMedium, color = quiet)
                found.forEach { PatternRow(it, word) }
            }
        }
        if (moods.isNotEmpty()) MoodPanel(moods)
        if (body.isNotEmpty()) BodyPanel(body)
        Panel {
            Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 6.dp)) {
                Text(tr("Seeing a doctor?"), style = type.titleLarge)
                Text(tr("Take a page with your dates and cycle lengths. You decide what else goes in."), Modifier.padding(top = 6.dp, bottom = 12.dp), style = type.bodyMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Summary.Part.entries.filter { it != Summary.Part.Sex || data.settings.logSex || data.logs.values.any { l -> l.sex != null } }.forEach { x -> Chip(x.label, x in parts) { parts = if (x in parts) parts - x else parts + x } }
                }
                SaveFile(tr("Save a PDF summary"), "oryvi-summary.pdf", "application/pdf", tr("Anyone who opens this file can read it. It isn't encrypted like your backup.")) { model.savePdf(it, today, parts) }
            }
        }
        Panel {
            Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 6.dp)) {
                Text(tr("Learn more"), style = type.titleLarge)
                Text(tr("Cramps, late periods, PMOS, low iron and more, in short pages you can read offline and pass on."), Modifier.padding(top = 6.dp), style = type.bodyMedium)
                Link(tr("Open health pages")) { read(ALL_PAGES) }
            }
        }
        Spacer(Modifier.height(PillSpace - 16.dp))
    }
}

/** One cycle on one line: when it began, a bead for each day, and how long it was. */
@Composable
private fun CycleBeads(start: LocalDate, length: Int, bleeding: Int, longest: Int, still: Boolean, modifier: Modifier = Modifier, counted: Boolean = true, today: Boolean = false) {
    var shown by remember { mutableStateOf(still) }
    LaunchedEffect(Unit) { shown = true }
    val grow = animateFloatAsState(if (shown) 1f else 0f, tween(if (still) 0 else 900), label = "beads")
    val scheme = MaterialTheme.colorScheme; val type = MaterialTheme.typography
    val said = if (today) tr("Day {0}", length) else days(length); val color = if (today) scheme.primary else if (counted) scheme.onSurface else scheme.onSurfaceVariant
    // A past cycle sits inside a button, which already reads all of it out as one thing.
    val whole = modifier.fillMaxWidth().then(if (today) Modifier.semantics(mergeDescendants = true) {} else Modifier)
    // At very large text sizes the words go above the beads, so neither gets squeezed.
    if (bigText()) Column(whole, Arrangement.spacedBy(4.dp)) {
        Text("${start.short()}, $said", style = type.bodyMedium, color = color); BeadString(length, bleeding, longest, { grow.value }, Modifier.fillMaxWidth().height(24.dp), counted, today)
    } else Row(whole, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Text(start.short(), Modifier.width(62.dp), style = type.bodyMedium, color = color, maxLines = 1)
        BeadString(length, bleeding, longest, { grow.value }, Modifier.weight(1f).height(24.dp), counted, today)
        // Only the number fits beside the beads. Screen readers get the whole phrase.
        Text("$length", Modifier.width(28.dp).clearAndSetSemantics { contentDescription = said }, style = type.bodyMedium, color = color, textAlign = TextAlign.End, maxLines = 1)
    }
}

/** A past cycle. Tapping it offers to leave it out. */
@Composable
private fun CycleRow(c: PastCycle, longest: Int, still: Boolean, leaveOut: (Boolean) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().clickable(onClickLabel = tr("Options for this cycle")) { open = !open }.padding(horizontal = 18.dp, vertical = 9.dp)) {
        CycleBeads(c.start, c.length, c.bleedDays, longest, still, counted = c.status == CycleStatus.Counted)
        when (c.status) {
            CycleStatus.LeftOut -> Text(tr("Not counted"), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
            CycleStatus.MissedLog -> Text(tr("Not counted: a period in between may not have been logged"), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
            CycleStatus.Counted -> Unit
        }
        AnimatedVisibility(open && c.status != CycleStatus.MissedLog) {
            val out = c.status == CycleStatus.LeftOut
            Column {
                Text(
                    if (out) tr("This cycle is left out of your average and predictions.") else tr("Illness, travel or a change in medicine can make one cycle unlike the others. Leaving it out keeps predictions closer to your usual."),
                    Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant,
                )
                Link(if (out) tr("Count this cycle") else tr("Don't count this cycle")) { leaveOut(!out); open = false }
            }
        }
    }
}

/** A small ring shows when in the cycle it comes. */
@Composable
private fun PatternRow(p: Pattern, word: String) = Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
    val during = p.moment == Moment.During
    MomentRing(if (during) 0 else 21, if (during) 5 else 7, if (during) Phase.Menstrual.color else Phase.LateLuteal.color)
    Column(Modifier.weight(1f)) {
        Text(tr(p.symptom), style = MaterialTheme.typography.titleMedium)
        Text(
            tr("{0}, in {1} of your last {2} cycles", if (during) tr("During your {0}", word) else tr("In the week before your {0}", word), p.cycles, p.outOf),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
