package space.oryvi.app.ui

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Alignment
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import space.oryvi.app.HEALTH_WHY
import space.oryvi.app.Health
import space.oryvi.app.OryviModel
import space.oryvi.app.Saved
import space.oryvi.app.Words
import space.oryvi.app.tr
import space.oryvi.core.BodyRow
import space.oryvi.core.Condition
import space.oryvi.core.DayLog
import space.oryvi.core.Measure
import space.oryvi.core.MoodPart
import space.oryvi.core.Phase
import space.oryvi.core.Signs
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

/** Signs of ovulation typed in by hand, and what other apps and watches have measured. */
@Composable
fun HealthPanel(model: OryviModel, saved: Saved) {
    val s = saved.data.settings; val on = saved.prefs.health
    var asking by remember { mutableStateOf(false) }
    val allowed by model.healthAllowed.collectAsStateWithLifecycle()
    val here = remember { model.health.available }
    val contract = remember { PermissionController.createRequestPermissionResultContract() }
    val forBody = rememberLauncherForActivityResult(contract) { model.connectHealth(it) }
    val forPeriods = rememberLauncherForActivityResult(contract) { model.findPeriodsInHealth(LocalDate.now()) }
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant; val small = MaterialTheme.typography.bodyMedium

    Panel {
        Column(Modifier.padding(vertical = 6.dp)) {
            SwitchRow(tr("Temperature and ovulation tests"), tr("Adds both to your daily log. They show when ovulation happened, so the next period is easier to predict."), s.signs) { v -> model.cycle { it.copy(signs = v) } }
            if (s.signs && Condition.Pmos in s.conditions) Text(
                tr("With PMOS, a test can read positive without ovulation. Logging your temperature as well helps Oryvi notice that."),
                Modifier.padding(horizontal = 18.dp).padding(bottom = 10.dp), style = small, color = quiet,
            )
            if (here) SwitchRow(tr("Read from Health Connect"), tr("Steps, sleep, resting heart rate and temperature from your watch or other apps. Oryvi only reads and never shares."), on) { v -> if (v) asking = true else model.disconnectHealth() }
            else Text(tr("Health Connect isn't available on this phone, so Oryvi can't read from a watch or other apps."), Modifier.padding(horizontal = 18.dp, vertical = 12.dp), style = small, color = quiet)
            if (here) Column(Modifier.padding(horizontal = 18.dp)) {
                if (on && allowed?.none { it in Health.body } == true) {
                    Text(tr("Android isn't letting Oryvi read anything right now."), style = small, color = quiet)
                    Link(tr("Choose what to allow")) { forBody.launch(Health.body) }
                }
                Link(tr("Find past periods in Health Connect")) { forPeriods.launch(Health.periods) }
            }
        }
    }
    if (asking) AlertDialog(
        onDismissRequest = { asking = false }, title = { Text(tr("Read from Health Connect")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp)) {
                HEALTH_WHY.forEach { Text(tr(it)) }
                Text(tr("Android asks next. You choose what to allow."))
            }
        },
        confirmButton = { TextButton({ asking = false; forBody.launch(Health.body) }) { Text(tr("Next")) } },
        dismissButton = { TextButton({ asking = false }) { Text(tr("Cancel")) } },
    )
}

/** Stored in °C. Shown in °F where people take temperatures that way. */
private val fahrenheit get() = Locale.getDefault().country == "US"
private fun temperature(c: Double, digits: Int = 1) = Words.decimal(if (fahrenheit) c * 1.8 + 32 else c, digits)

/** Waking temperature and ovulation test for one day. [bad] tells the sheet that the number can't be a temperature. */
@Composable
fun SignFields(log: DayLog, bad: (Boolean) -> Unit, change: (DayLog) -> Unit) {
    var text by remember { mutableStateOf(log.temperature?.let { temperature(it, 2).trimEnd('0').trimEnd('.', ',') }.orEmpty()) }
    val wrong = text.isNotBlank() && Signs.celsius(text) == null
    OutlinedTextField(
        text, { t -> text = t; bad(t.isNotBlank() && Signs.celsius(t) == null); change(log.copy(temperature = Signs.celsius(t))) }, Modifier.fillMaxWidth(),
        label = { Text(tr("Waking temperature") + if (fahrenheit) " (°F)" else " (°C)") }, singleLine = true, isError = wrong,
        supportingText = { Text(if (wrong) tr("Enter a body temperature, such as 36.5 °C or 97.7 °F.") else if (!fahrenheit && (text.trim().replace(',', '.').toDoubleOrNull() ?: 0.0) > 90) "= ${temperature(log.temperature ?: 0.0)} °C" else tr("Take it before you get up, at about the same time each day.")) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
    Text(tr("Ovulation test"), style = MaterialTheme.typography.titleMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Chip("Positive", log.ovulationTest == true) { change(log.copy(ovulationTest = if (log.ovulationTest == true) null else true)) }
        Chip("Negative", log.ovulationTest == false) { change(log.copy(ovulationTest = if (log.ovulationTest == false) null else false)) }
    }
}

private val PARTS = listOf("Period", "Before ovulation", "After ovulation")

/** The moods logged most in each part of the cycle, as a share of the days with a mood. */
@Composable
fun MoodPanel(parts: List<MoodPart?>) = Panel {
    val type = MaterialTheme.typography; val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    val colours = listOf(Phase.Menstrual.color, Phase.Follicular.color, Phase.LateLuteal.color)
    Column(Modifier.padding(18.dp), Arrangement.spacedBy(16.dp)) {
        Text(tr("Moods through the cycle"), style = type.titleLarge)
        val said = @Composable { p: MoodPart?, align: TextAlign ->
            if (p == null) Text(tr("Not enough moods logged here yet."), style = type.bodyMedium, color = quiet, textAlign = align)
            else p.top.take(2).forEachIndexed { k, (mood, n) ->
                Text(tr(mood), Modifier.padding(top = if (k == 1) 4.dp else 0.dp), style = type.bodyMedium, textAlign = align); Text(tr("{0} of {1} days", n, p.days), style = type.labelMedium, color = quiet, textAlign = align)
            }
        }
        // The large face is the mood that came up most.
        val faces = @Composable { i: Int -> Box(Modifier.height(66.dp), Alignment.Center) { parts[i]?.top?.let { MoodPair(it[0].first, it.getOrNull(1)?.first, colours[i]) } ?: Bead(false) } }
        if (bigText()) parts.forEachIndexed { i, p -> Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) { Box(Modifier.width(84.dp), Alignment.Center) { faces(i) }; Column(Modifier.weight(1f)) { Text(tr(PARTS[i]), style = type.titleMedium); said(p, TextAlign.Start) } } }
        else Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { parts.forEachIndexed { i, p ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                faces(i); Text(tr(PARTS[i]), Modifier.padding(top = 6.dp, bottom = 2.dp), style = type.labelLarge, textAlign = TextAlign.Center); said(p, TextAlign.Center)
            }
        } }
        Text(tr("From your last 6 cycles, counting only days with a mood."), style = type.bodyMedium, color = quiet)
    }
}

/** This person's own averages, side by side. */
@Composable
fun BodyPanel(rows: List<BodyRow>) = Panel {
    val type = MaterialTheme.typography; val quiet = MaterialTheme.colorScheme.onSurfaceVariant; val big = bigText()
    Column(Modifier.padding(18.dp), Arrangement.spacedBy(14.dp)) {
        Text(tr("Your body through the cycle"), style = type.titleLarge)
        for (r in rows) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(tr(r.measure.label), style = type.titleMedium)
            val parts = listOf("Period" to r.period, "Before ovulation" to r.before, "After ovulation" to r.after)
            if (big) parts.forEach { (name, v) -> Text(tr(name) + ": " + r.measure.show(v), style = type.bodyMedium) }
            else Row(Modifier.fillMaxWidth()) { parts.forEach { (name, v) ->
                Column(Modifier.weight(1f)) { Text(r.measure.show(v), style = type.bodyLarge); Text(tr(name), style = type.labelMedium, color = quiet) }
            } }
        }
        Text(tr("Averages from your last 6 cycles. Small differences are often chance. Without a test or temperature, the ovulation day is an estimate."), style = type.bodyMedium, color = quiet)
    }
}

private fun Measure.show(v: Double?): String = if (v == null) "–" else when (this) {
    Measure.Heart -> tr("{0} a minute", v.roundToInt())
    // Watches report skin temperature as a change from the person's own usual.
    Measure.Skin -> Words.decimal(if (fahrenheit) v * 1.8 else v, 2, sign = true) + "°"
    Measure.Waking -> temperature(v, 2) + "°"
    Measure.Sleep -> tr("{0} h {1} min", v.roundToInt() / 60, v.roundToInt() % 60)
    Measure.Steps -> Words.whole((v / 10).roundToInt() * 10)
}
