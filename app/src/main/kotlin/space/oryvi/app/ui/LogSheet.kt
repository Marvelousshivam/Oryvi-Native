package space.oryvi.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import kotlin.math.roundToInt
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import space.oryvi.core.AgeBand
import space.oryvi.core.CycleSettings
import space.oryvi.core.DayLog
import space.oryvi.core.Discharge
import space.oryvi.core.Drive
import space.oryvi.core.Flow
import space.oryvi.core.MOODS
import space.oryvi.core.Sex
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.sin
import space.oryvi.app.tr

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogSheet(date: LocalDate, start: DayLog, settings: CycleSettings, onDismiss: () -> Unit, addSymptom: (String) -> Unit, onSave: (DayLog) -> Unit) {
    var log by remember(date, start) { mutableStateOf(start) }
    // Whatever is tracked or already chosen comes first; the rest waits behind a button.
    val known = settings.allSymptoms + (start.symptoms - settings.allSymptoms.toSet()).sorted()
    val first = remember(start, settings.tracked) { known.filter { it in settings.tracked || it in start.symptoms } }
    var all by remember { mutableStateOf(first.isEmpty()) }
    var naming by remember { mutableStateOf(false) }
    var badNumber by remember { mutableStateOf(false) }
    val gap = Arrangement.spacedBy(8.dp)
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp),
                Arrangement.spacedBy(14.dp),
            ) {
                Text(date.title(), style = MaterialTheme.typography.titleLarge)
                FlowVessel(log.flow) { log = log.copy(flow = it) }
                Text(tr("Mood"), style = MaterialTheme.typography.titleMedium)
                MoodRow(MOODS, log.mood) { log = log.copy(mood = it) }
                Text(tr("Symptoms"), style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = gap, verticalArrangement = gap) {
                    (if (all) first + (known - first.toSet()) else first).forEach { s ->
                        Chip(s, s in log.symptoms) { log = log.copy(symptoms = if (s in log.symptoms) log.symptoms - s else log.symptoms + s) }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                    if (!all) Link(tr("Show all symptoms")) { all = true }
                    Link(tr("Add your own")) { naming = true }
                }
                PainScale(log.pain) { log = log.copy(pain = it) }
                if (settings.signs || start.temperature != null || start.ovulationTest != null) SignFields(log, { badNumber = it }) { log = it }
                if (settings.logDischarge || start.discharge != null) {
                    PickOne(tr("Discharge"), Discharge.entries, log.discharge, { it.label }) { log = log.copy(discharge = it) }
                    if (log.discharge == Discharge.Unusual) Text(tr("A new smell, colour or itch is worth asking a doctor or pharmacist about."), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (settings.logSex && settings.age != AgeBand.Under18 || start.sex != null || start.drive != null) {
                    PickOne(tr("Sex"), Sex.entries, log.sex, { it.label }) { log = log.copy(sex = it) }
                    PickOne(tr("Sex drive"), Drive.entries, log.drive, { it.label }) { log = log.copy(drive = it) }
                }
                // Something ticked earlier stays visible even if it has since been removed from the list.
                val medicines = (settings.medicines.map { it.name } + start.taken).distinct()
                if (medicines.isNotEmpty()) {
                    Text(tr("Medicine taken"), style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = gap, verticalArrangement = gap) {
                        medicines.forEach { m -> Chip(m, m in log.taken) { log = log.copy(taken = if (m in log.taken) log.taken - m else log.taken + m) } }
                    }
                }
                OutlinedTextField(log.note, { log = log.copy(note = it) }, Modifier.fillMaxWidth(), label = { Text(tr("Note")) }, minLines = 2)
            }
            Box(Modifier.padding(horizontal = 22.dp, vertical = 14.dp)) { BigButton(tr("Save"), enabled = !badNumber) { onSave(log) } }
        }
    }
    if (naming) NameDialog(known, { naming = false }) { name -> addSymptom(name); log = log.copy(symptoms = log.symptoms + name); all = true; naming = false }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> PickOne(title: String, options: List<T>, chosen: T?, label: (T) -> String, pick: (T?) -> Unit) {
    Text(title, style = MaterialTheme.typography.titleMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { o -> Chip(label(o), o == chosen) { pick(if (o == chosen) null else o) } }
    }
}

/** 0 to 10, the scale doctors ask for. Stays empty until it's touched. */
@Composable
private fun PainScale(pain: Int?, change: (Int?) -> Unit) = Column {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(if (pain == null) tr("Pain") else tr("Pain: {0} out of 10", pain), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        if (pain != null) Link(tr("Clear")) { change(null) }
    }
    Slider(
        (pain ?: 0).toFloat(), { change(it.roundToInt()) }, Modifier.semantics { contentDescription = tr("Pain, 0 to 10") }, valueRange = 0f..10f, steps = 9,
        colors = if (pain == null) SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.outline, activeTrackColor = MaterialTheme.colorScheme.outlineVariant) else SliderDefaults.colors(),
    )
    Row { Text(tr("None"), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium); Text(tr("Worst possible"), style = MaterialTheme.typography.labelMedium) }
}

private val levels = listOf(null) + Flow.entries

/** Flow, shown as liquid filling from the left. Tap a level or drag across. */
@Composable
private fun FlowVessel(flow: Flow?, change: (Flow?) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val level = levels.indexOf(flow)
    val current by rememberUpdatedState(level)
    val set by rememberUpdatedState { i: Int ->
        if (i != current) { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); change(levels[i]) }
    }
    val fill = animateFloatAsState(if (level == 0) 0f else (level + 1f) / levels.size, spring(.55f, Spring.StiffnessLow), label = "fill")
    val wave = rememberInfiniteTransition(label = "wave")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "wave")

    Text(tr("Flow"), style = MaterialTheme.typography.titleMedium)
    Box(
        Modifier.fillMaxWidth().height(76.dp).clip(RoundedCornerShape(26.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
            .pointerInput(Unit) {
                detectHorizontalDragGestures { c, _ ->
                    c.consume()
                    set((c.position.x / size.width * levels.size).toInt().coerceIn(0, levels.lastIndex))
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val f = fill.value
            if (f > .005f) {
                val edge = size.width * f
                // Flat when full, so the wave never shows a gap on the right.
                val swell = if (f > .97f) 0f else 5.dp.toPx()
                val liquid = Path().apply {
                    moveTo(0f, 0f)
                    for (i in 0..24) {
                        val y = i / 24f
                        lineTo(edge - swell + swell * sin((y * 1.3f + wave.value) * 2 * PI.toFloat()), y * size.height)
                    }
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(liquid, Brush.horizontalGradient(listOf(Color(0xFF8E2F62), Color(0xFFC04A7C))))
            }
        }
        Row(Modifier.fillMaxSize().selectableGroup()) {
            levels.forEachIndexed { i, l ->
                Box(
                    Modifier.weight(1f).fillMaxHeight().selectable(i == level, role = Role.RadioButton) { set(i) },
                    Alignment.Center,
                ) {
                    Text(
                        // A soft hyphen marks where a long word may break. Shown here as a real one.
                        tr(l?.label ?: "None").replace("\u00AD", "-\u200B"), Modifier.padding(horizontal = 2.dp), style = MaterialTheme.typography.labelMedium, maxLines = 2, textAlign = TextAlign.Center,
                        color = if (level > 0 && i <= level) Color.White else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}
