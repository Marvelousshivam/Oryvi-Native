package space.oryvi.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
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

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp), Arrangement.spacedBy(12.dp)) {
        Text(tr("Your patterns"), Modifier.padding(start = 6.dp), style = type.headlineMedium)
        if (past.isEmpty()) {
            LotusMark(.3f, still, Modifier.fillMaxWidth().height(220.dp))
            Text(tr("Your first full cycle shows up here once you've logged two {0}s. You can add earlier ones in the calendar.", word), Modifier.padding(horizontal = 6.dp), style = type.bodyLarge)
        } else {
            val counted = past.filter { it.status == CycleStatus.Counted }
            if (counted.isNotEmpty()) NumbersPanel(counted.map { it.length }.average().roundToInt(), counted.minOf { it.length }, counted.maxOf { it.length }, past.map { it.bleedDays }.average().roundToInt())
            Panel {
                Column(Modifier.padding(vertical = 12.dp)) {
                    Text(tr("Past cycles"), Modifier.padding(horizontal = 18.dp), style = type.titleLarge)
                    Text(tr("The pink part is bleeding. Tap a cycle if something unusual happened."), Modifier.padding(horizontal = 18.dp).padding(bottom = 6.dp), style = type.bodyMedium, color = quiet)
                    val longest = past.maxOf { it.length }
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

/** One cycle as a bar: its length, with the bleeding days at the start. */
@Composable
private fun CycleRow(c: PastCycle, longest: Int, still: Boolean, leaveOut: (Boolean) -> Unit) {
    var open by remember { mutableStateOf(false) }
    var shown by remember { mutableStateOf(still) }
    LaunchedEffect(Unit) { shown = true }
    val grow by animateFloatAsState(if (shown) 1f else 0f, tween(if (still) 0 else 600), label = "bar")
    val scheme = MaterialTheme.colorScheme
    val counts = c.status == CycleStatus.Counted
    Column(Modifier.fillMaxWidth().clickable(onClickLabel = tr("Options for this cycle")) { open = !open }.padding(horizontal = 18.dp, vertical = 9.dp)) {
        val big = bigText()
        // At very large text sizes the words go above the bar, so neither gets squeezed.
        if (big) Text("${c.start.short()}, ${days(c.length)}", Modifier.padding(bottom = 6.dp), style = MaterialTheme.typography.bodyMedium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!big) Text(c.start.short(), Modifier.weight(.24f), style = MaterialTheme.typography.bodyMedium)
            Canvas(Modifier.weight(.52f).height(14.dp)) {
                val w = size.width * c.length / longest * grow
                val round = CornerRadius(4.dp.toPx())
                if (counts) drawRoundRect(scheme.outlineVariant, size = Size(w, size.height), cornerRadius = round)
                else drawRoundRect(scheme.outline, Offset(1f, 1f), Size((w - 2f).coerceAtLeast(0f), size.height - 2f), round, style = Stroke(1.dp.toPx()))
                val bleed = w * c.bleedDays / c.length
                drawRoundRect(Phase.Menstrual.color.copy(alpha = if (counts) 1f else .5f), size = Size(bleed, size.height), cornerRadius = round)
            }
            if (!big) Text(days(c.length), Modifier.weight(.24f), style = MaterialTheme.typography.bodyMedium, color = if (counts) scheme.onSurface else scheme.onSurfaceVariant)
        }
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

@Composable
private fun PatternRow(p: Pattern, word: String) = Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(tr(p.symptom), style = MaterialTheme.typography.titleMedium)
    Text(
        tr("{0}, in {1} of your last {2} cycles", if (p.moment == Moment.During) tr("During your {0}", word) else tr("In the week before your {0}", word), p.cycles, p.outOf),
        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val c = if (p.moment == Moment.During) Phase.Menstrual.color else Phase.LateLuteal.color
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(p.outOf) { i -> Surface(Modifier.size(12.dp), CircleShape, if (i < p.cycles) c else MaterialTheme.colorScheme.surfaceVariant) {} }
    }
}
