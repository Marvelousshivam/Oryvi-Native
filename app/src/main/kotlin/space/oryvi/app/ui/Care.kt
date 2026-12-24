package space.oryvi.app.ui

import android.Manifest
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.rememberDatePickerState
import space.oryvi.app.Words
import space.oryvi.core.BirthControl
import space.oryvi.core.Method
import java.time.LocalDate
import java.time.ZoneOffset
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import space.oryvi.app.OryviModel
import space.oryvi.app.Prefs
import space.oryvi.app.Saved
import space.oryvi.core.CycleState
import space.oryvi.core.KIT_ITEMS
import space.oryvi.core.Medicine
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import space.oryvi.app.tr

private val clock = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
fun Medicine.time(): String = LocalTime.of(at / 60, at % 60).format(clock)

/** Runs a block once notifications are allowed, asking first if needed. */
@Composable
fun askToNotify(model: OryviModel): (() -> Unit) -> Unit {
    var waiting by remember { mutableStateOf<(() -> Unit)?>(null) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) waiting?.invoke() else model.message.value = tr("Allow notifications for Oryvi in your phone's settings to use reminders.")
        waiting = null
    }
    return { block -> if (Build.VERSION.SDK_INT >= 33) { waiting = block; ask.launch(Manifest.permission.POST_NOTIFICATIONS) } else block() }
}

/** Medicines and the period kit, in Settings. */
@Composable
fun CarePanel(model: OryviModel, saved: Saved) {
    val s = saved.data.settings
    var editing by remember { mutableStateOf<Medicine?>(null) }
    var adding by remember { mutableStateOf(false) }
    var kit by remember { mutableStateOf(false) }
    var control by remember { mutableStateOf(false) }
    val allowed = askToNotify(model)
    Panel {
        Column(Modifier.padding(vertical = 6.dp)) {
            s.medicines.sortedBy { it.at }.forEach { m -> AboutRow(m.name, tr("Every day around {0}", m.time())) { editing = m } }
            AboutRow(tr("Add a medicine"), tr("A daily reminder, and a tick when you've taken it")) { adding = true }
            AboutRow(tr("Patch, ring or other birth control"), s.birthControl?.let { b -> b.next(LocalDate.now())?.let { (d, step) -> "${tr(step.label)}: ${d.format(far(d))}" } ?: tr("{0}: the date has passed", tr(b.method.label)) }, tr("A reminder on the days it needs something")) { control = true }
            AboutRow(tr("Period kit"), s.kit.items.sorted().joinToString { tr(it) }.ifEmpty { null }, tr("Pick what to have ready, and get a reminder to restock")) { kit = true }
        }
    }
    if (adding) MedicineDialog(null, s.medicines.map { it.name }, { adding = false }) { m ->
        adding = false
        // The medicine is kept either way. Without permission it just can't remind.
        model.cycle { it.copy(medicines = it.medicines + m!!) }; allowed {}
    }
    editing?.let { old ->
        MedicineDialog(old, s.medicines.map { it.name } - old.name, { editing = null }) { m ->
            model.cycle { c -> c.copy(medicines = c.medicines.filter { it.name != old.name } + listOfNotNull(m)) }; editing = null
        }
    }
    if (kit) KitDialog(model, saved) { kit = false }
    if (control) BirthControlDialog(s.birthControl, { control = false }) { b -> control = false; model.cycle { it.copy(birthControl = b) }; if (b != null) allowed {} }
}

/** A renewal can be years away, so the year shows when it isn't this one. */
private fun far(d: LocalDate) = Words.dates(if (d.year == LocalDate.now().year) "d MMM" else "d MMM yyyy")

/** [done] gets null when it should be removed. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BirthControlDialog(old: BirthControl?, close: () -> Unit, done: (BirthControl?) -> Unit) {
    var method by remember { mutableStateOf(old?.method) }
    var date by remember { mutableStateOf(old?.date) }
    var picking by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = close, title = { Text(tr("Birth control reminders")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) {
                Choices(Method.entries, method, { it.label }, clearable = false) { m -> if (m?.repeats != method?.repeats) date = null; method = m }
                Text(tr("For a daily pill, add it as a medicine instead."), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                method?.let { m ->
                    Text(if (m.repeats) tr("When did you start your current one, or when will you start?") else tr("When is the next one due? Your clinic or leaflet will say."))
                    OutlinedButton({ picking = true }) { Text(date?.let { it.format(far(it)) } ?: tr("Choose a date")) }
                    if (m.repeats) Text(tr("Counts 3 weeks on and 1 week off. If your leaflet says something else, follow the leaflet."), style = MaterialTheme.typography.bodyMedium)
                    else Text(tr("Reminds you 2 weeks before, and on the day."), style = MaterialTheme.typography.bodyMedium)
                }
                if (old != null) Link(tr("Remove these reminders")) { done(null) }
            }
        },
        confirmButton = { TextButton({ done(BirthControl(method!!, date!!)) }, enabled = method != null && date != null) { Text(tr("Save")) } },
        dismissButton = { TextButton(close) { Text(tr("Cancel")) } },
    )
    if (picking) {
        // Material's picker counts in UTC, whatever the phone's time zone.
        val state = rememberDatePickerState((date ?: LocalDate.now()).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog({ picking = false }, { TextButton({ state.selectedDateMillis?.let { date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }; picking = false }) { Text(tr("Done")) } }) { DatePicker(state, title = { Text(tr("Choose a date"), Modifier.padding(start = 24.dp, top = 18.dp), style = MaterialTheme.typography.labelLarge) }) }
    }
}

/** On the home screen the day before something is due, and on the day. */
@Composable
fun BirthControlCard(b: BirthControl, today: LocalDate) {
    val (d, step) = b.next(today) ?: return
    if (d.isAfter(today.plusDays(1))) return
    Panel { Text((if (d == today) tr("Today") else tr("Tomorrow")) + ": " + tr(step.label).replaceFirstChar { it.lowercase() }, Modifier.padding(18.dp), style = MaterialTheme.typography.titleMedium) }
}

/** [onDone] gets null when the medicine should be removed. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MedicineDialog(old: Medicine?, taken: List<String>, onDismiss: () -> Unit, onDone: (Medicine?) -> Unit) {
    var name by remember { mutableStateOf(old?.name ?: "") }
    val time = rememberTimePickerState((old?.at ?: 540) / 60, (old?.at ?: 540) % 60, DateFormat.is24HourFormat(LocalContext.current))
    val clean = name.trim(); val used = taken.any { it.equals(clean, ignoreCase = true) }
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text(if (old == null) tr("Add a medicine") else tr("Change this medicine")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    name, { name = it.filter { c -> c != ';' && c != '\n' }.take(30) }, Modifier.fillMaxWidth(), label = { Text(tr("Name")) }, singleLine = true, isError = used,
                    supportingText = { Text(if (used) tr("That's already on your list. For a second dose, add the time of day to its name.") else tr("Shown in the reminder only if you let reminders say what they're for.")) },
                )
                TimeInput(time)
                Text(tr("Your phone may deliver it a few minutes late."), style = MaterialTheme.typography.bodyMedium)
                if (old != null) Link(tr("Remove this medicine")) { onDone(null) }
            }
        },
        confirmButton = { TextButton({ onDone(Medicine(clean, time.hour * 60 + time.minute)) }, enabled = clean.isNotEmpty() && !used) { Text(tr("Save")) } },
        dismissButton = { TextButton(onDismiss) { Text(tr("Cancel")) } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KitDialog(model: OryviModel, saved: Saved, close: () -> Unit) {
    val kit = saved.data.settings.kit
    val allowed = askToNotify(model)
    PickDialog(tr("What do you like to have ready?"), close) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KIT_ITEMS.forEach { x -> Chip(x, x in kit.items) {
                    model.cycle { s -> s.copy(kit = s.kit.copy(items = if (x in s.kit.items) s.kit.items - x else s.kit.items + x)) }
                } }
            }
            Text(tr("Oryvi lists these 5 days before your period could start."), style = MaterialTheme.typography.bodyMedium)
            SwitchRow(tr("Remind me to restock"), tr("When your period is near and something is missing."), saved.prefs.kitReminder, inset = 0.dp) { on ->
                if (on) allowed { model.prefs { it.copy(kitReminder = true) } } else model.prefs { it.copy(kitReminder = false) }
            }
        }
    }
}

/** Shown on the home screen in the days before a period. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KitCard(model: OryviModel, saved: Saved, state: CycleState, word: String) {
    val kit = saved.data.settings.kit
    var choosing by remember { mutableStateOf(false) }
    val missing = kit.missing(state.cycleStart)
    if (kit.items.isNotEmpty() || !saved.prefs.kitAsked || choosing) Panel {
        Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = if (kit.items.isEmpty()) 6.dp else 18.dp), Arrangement.spacedBy(8.dp)) {
            if (kit.items.isEmpty()) {
                Text(tr("Running low on anything?"), style = MaterialTheme.typography.titleMedium)
                Text(tr("Choose what you like to have at home, and Oryvi can remind you to restock a few days before each {0}.", word), style = MaterialTheme.typography.bodyMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                    Link(tr("Choose items")) { choosing = true }
                    Link(tr("No thanks")) { model.prefs { it.copy(kitAsked = true) } }
                }
            } else {
                Text(if (missing.isEmpty()) tr("You're all set for this {0}", word) else tr("Ready for your {0}?", word), style = MaterialTheme.typography.titleMedium)
                if (missing.isNotEmpty()) Text(tr("Tap what you already have."), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    KIT_ITEMS.filter { it in kit.items }.forEach { x -> Chip(x, x !in missing) { model.cycle { s -> s.copy(kit = s.kit.toggle(x, state.cycleStart)) } } }
                }
            }
        }
    }
    if (choosing) KitDialog(model, saved) { choosing = false; model.prefs { it.copy(kitAsked = true) } }
}

/** A nudge to change a pad or tampon, offered on bleeding days. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChangeCard(model: OryviModel, p: Prefs) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(p.changeAt) { while (true) { now = System.currentTimeMillis(); delay(30_000) } }
    val allowed = askToNotify(model)
    Panel {
        Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 12.dp), Arrangement.spacedBy(8.dp)) {
            if (p.changeAt > now) {
                Text(tr("Reminder at {0}", Instant.ofEpochMilli(p.changeAt).atZone(ZoneId.systemDefault()).toLocalTime().format(clock)), style = MaterialTheme.typography.titleMedium)
                Link(tr("Cancel it")) { model.prefs { it.copy(changeAt = 0) } }
            } else {
                Text(tr("Remind me to change in"), style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 4, 6).forEach { h -> Chip(tr("{0} hours", h), false) { allowed { model.prefs { it.copy(changeAt = System.currentTimeMillis() + h * 3_600_000L) } } } }
                }
                Text(tr("Never leave a tampon in for more than 8 hours."), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
