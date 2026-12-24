package space.oryvi.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import space.oryvi.app.OryviModel
import space.oryvi.app.Prefs
import space.oryvi.app.Saved
import space.oryvi.core.AgeBand
import space.oryvi.core.CycleSettings
import space.oryvi.core.Language
import space.oryvi.core.NewBackup
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import space.oryvi.app.tr
import space.oryvi.app.Words

@Composable
fun SettingsScreen(model: OryviModel, saved: Saved, unlock: (() -> Unit) -> Unit, canLock: () -> Boolean, read: (String) -> Unit) {
    val p = saved.prefs
    var deleting by remember { mutableStateOf(false) }
    var language by remember { mutableStateOf(false) }
    var naming by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
        Arrangement.spacedBy(10.dp),
    ) {
        Text(tr("Settings"), Modifier.padding(start = 6.dp), style = MaterialTheme.typography.headlineMedium)

        // Named in several languages, so it can be found from any.
        Panel(Modifier.padding(top = 6.dp)) { Column(Modifier.padding(vertical = 6.dp)) {
            AboutRow(languageRow(), Words.language.own) { language = true }
            AboutRow(tr("What Oryvi calls you"), p.name.ifBlank { null }, tr("Nothing yet")) { naming = true }
        } }
        if (naming) {
            var name by remember { mutableStateOf(p.name) }
            PickDialog(tr("What Oryvi calls you"), { naming = false; model.prefs { it.copy(name = name.trim()) } }) { NameField(name) { name = it } }
        }
        Heading(tr("Your cycle"))
        Panel { CycleControls(saved.data.settings) { next -> model.cycle { next } } }

        Heading(tr("About you"))
        AboutPanel(saved.data.settings) { next -> model.cycle { next } }

        Heading(tr("Medicine and supplies"))
        CarePanel(model, saved)

        Heading(tr("Signs and health data"))
        HealthPanel(model, saved)

        Heading(tr("Privacy and reminders"))
        PrivacyControls(model, p, unlock, canLock)

        Heading(tr("Backup"))
        BackupPanel(model, p)

        Heading(tr("Your data"))
        Panel {
            Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 8.dp)) {
                Text(tr("Take your logs elsewhere, or bring your history from another app. Days already logged here stay as they are."), style = MaterialTheme.typography.bodyMedium)
                SaveFile(tr("Export a spreadsheet"), "oryvi-logs.csv", "text/csv", tr("The spreadsheet holds everything you've logged, including notes, and isn't encrypted. Delete it when you're done with it.")) { model.saveCsv(it) }
                BringHistory(model)
            }
        }

        Heading(tr("Display"))
        Panel {
            Column(Modifier.padding(vertical = 6.dp)) {
                SwitchRow(tr("Plain home"), tr("Keeps the ring of days and removes the lotus."), p.plainHome) { on -> model.prefs { it.copy(plainHome = on) } }
                SwitchRow(tr("Words on the widget"), if (p.lock) tr("Off while Oryvi is locked, so the widget shows only a number.") else tr("Adds the next date to the home screen widget. Off, it shows only a number."), p.widgetWords) { on -> model.prefs { it.copy(widgetWords = on) } }
                SwitchRow(tr("Reduce motion"), tr("Keeps the lotus and pond still."), p.reduceMotion) { on -> model.prefs { it.copy(reduceMotion = on) } }
            }
        }

        Link(tr("Health pages"), Modifier.align(Alignment.CenterHorizontally).padding(top = 6.dp)) { read(ALL_PAGES) }
        TextButton({ deleting = true }, Modifier.align(Alignment.CenterHorizontally)) {
            Text(tr("Delete everything"), color = MaterialTheme.colorScheme.error)
        }
        Text(
            tr("Oryvi gives estimates, not medical advice. It can't diagnose anything and isn't contraception."),
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = PillSpace), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
        )
    }
    if (language) PickDialog(languageRow(), { language = false }) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Choices(Language.entries, Words.language, { it.own }, clearable = false) { l -> model.prefs { it.copy(language = l) } }
            Text(tr("The translations are new and still need checking by people who speak them. Backups, spreadsheets and the PDF for a doctor stay in English."), style = MaterialTheme.typography.bodyMedium)
        }
    }
    if (deleting) ConfirmDialog(
        tr("Delete everything?"),
        tr("This permanently deletes all your logs and settings from this phone. Backup files you saved elsewhere stay where they are."),
        tr("Delete everything"), { deleting = false },
    ) { deleting = false; model.wipe() }
}

/** Always says "Language" too, so it can be found from any language. */
private fun languageRow() = if (Words.language == Language.English) "Language / भाषा / ভাষা / Idioma / Langue / Sprache" else "${tr("Language")} / Language"

/** App lock and reminders. Shared by setup and settings. */
@Composable
fun PrivacyControls(model: OryviModel, p: Prefs, unlock: (() -> Unit) -> Unit, canLock: () -> Boolean) {
    val allowed = askToNotify(model)
    fun reminder(on: Boolean, change: (Prefs) -> Prefs) = if (on) allowed { model.prefs(change) } else model.prefs(change)

    Panel {
        Column(Modifier.padding(vertical = 6.dp)) {
            SwitchRow(tr("Lock Oryvi"), tr("Opens with your fingerprint, face or phone PIN."), p.lock) { on ->
                when {
                    !on -> model.prefs { it.copy(lock = false) }
                    canLock() -> unlock { model.prefs { it.copy(lock = true) } }
                    else -> model.message.value = tr("Set up a screen lock on your phone first.")
                }
            }
            SwitchRow(tr("Remind me before a period"), tr("The day before it could start."), p.periodReminder) { on -> reminder(on) { it.copy(periodReminder = on) } }
            SwitchRow(tr("Remind me before my usual symptoms"), tr("Two days ahead, for symptoms that keep coming in the week before your period."), p.usualReminder) { on -> reminder(on) { it.copy(usualReminder = on) } }
            SwitchRow(tr("Daily check-in"), tr("Only on days you haven't logged."), p.dailyReminder) { on -> reminder(on) { it.copy(dailyReminder = on) } }
            SwitchRow(tr("Say what reminders are for"), if (p.openWords) tr("Like “Your period may start soon”. Anyone who sees your lock screen can read it.") else tr("Now they stay vague, like “Something may come up soon”."), p.openWords) { on -> model.prefs { it.copy(openWords = on) } }
            if (p.periodReminder || p.dailyReminder || p.kitReminder || p.usualReminder) StepRow(
                tr("Around"), p.reminderHour, 5..23, { LocalTime.of(it, 0).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)) },
            ) { h -> model.prefs { it.copy(reminderHour = h) } }
        }
    }
}

/** Every setup answer, one row each. Tapping a row opens its question. */
@Composable
private fun AboutPanel(s: CycleSettings, change: (CycleSettings) -> Unit) {
    var open by remember { mutableStateOf<String?>(null) }
    Panel {
        Column(Modifier.padding(vertical = 6.dp)) {
            AboutRow(tr("Right now"), tr(s.situation.label)) { open = "situation" }
            AboutRow(tr("Age"), s.age?.let { tr(it.label) }) { open = "age" }
            AboutRow(tr("Conditions"), s.conditions.sorted().joinToString { tr(it.label) }.ifEmpty { null }) { open = "conditions" }
            AboutRow(tr("Oryvi helps me"), s.goal?.let { tr(it.label) }?.replaceFirstChar { it.lowercase() }) { open = "goal" }
            AboutRow(tr("I keep track of"), s.tracked.size.takeIf { it > 0 }?.let { if (it == 1) tr("1 symptom") else tr("{0} symptoms", it) }) { open = "tracked" }
        }
    }
    val close = { open = null }
    when (open) {
        "situation" -> PickDialog(tr("Does any of this apply right now?"), close) { SituationQuestion(s, change) }
        "age" -> PickDialog(tr("How old are you?"), close) { AgeQuestion(s, change) }
        "conditions" -> PickDialog(tr(CONDITIONS_TITLE), close) { ConditionsQuestion(s, change) }
        "goal" -> PickDialog(tr("What would help most?"), close) { GoalQuestion(s, change) }
        "tracked" -> PickDialog(tr("What do you want to keep track of?"), close) {
            TrackedQuestion(s, change)
            SwitchRow(tr("Discharge"), null, s.logDischarge, inset = 0.dp) { on -> change(s.copy(logDischarge = on)) }
            // Never offered to someone who said they're under 18.
            if (s.age != AgeBand.Under18) SwitchRow(tr("Sex and sex drive"), tr("Goes in the PDF for a doctor only if you add it."), s.logSex, inset = 0.dp) { on -> change(s.copy(logSex = on)) }
        }
    }
}

@Composable
fun AboutRow(title: String, value: String?, none: String = tr("Not told"), onClick: () -> Unit) = Column(
    Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 12.dp),
) {
    Text(tr(title), style = MaterialTheme.typography.titleMedium)
    Text(tr(value ?: none), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
fun PickDialog(title: String, close: () -> Unit, content: @Composable () -> Unit) = AlertDialog(
    onDismissRequest = close, title = { Text(title) },
    text = { Column(Modifier.verticalScroll(rememberScrollState())) { content() } },
    confirmButton = { TextButton(close) { Text(tr("Done")) } },
)

@Composable
private fun Heading(text: String) = Text(text, Modifier.padding(start = 6.dp, top = 12.dp), style = MaterialTheme.typography.titleLarge)

private const val MIN_PASSPHRASE = 10

@Composable
private fun BackupPanel(model: OryviModel, p: Prefs) {
    val working by model.working.collectAsStateWithLifecycle()
    var choosing by remember { mutableStateOf(false) }
    var made by remember { mutableStateOf<NewBackup?>(null) }
    var forgetting by remember { mutableStateOf(false) }
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri: Uri? ->
        val b = made
        if (uri != null && b != null) { model.startBackup(uri, b.keys); made = null }
    }

    Panel {
        Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 8.dp)) {
            Text(
                when {
                    p.backupUri != null -> tr("Backed up {0}. Updates when you leave the app.", stamp(p.lastBackup))
                    p.lastBackup > 0 -> tr("Last saved {0}. This location needs a new backup each time.", stamp(p.lastBackup))
                    else -> tr("Save an encrypted file to Google Drive or anywhere else on your phone. Only your passphrase or recovery key can open it.")
                },
                style = MaterialTheme.typography.bodyMedium,
            )
            if (p.backupUri != null) {
                Link(tr("Back up now")) { model.backUpNow() }
                Link(tr("Stop backing up")) { forgetting = true }
            } else Link(if (p.lastBackup > 0) tr("Save a new backup") else tr("Set up backup")) { choosing = true }
            RestoreButton(model, tr("Restore a backup"))
        }
    }

    if (choosing) PassphraseDialog(working, { choosing = false }) { pass -> model.createKeys(pass) { choosing = false; made = it } }
    made?.let { b ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text(tr("Write down your recovery key")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(tr("If you forget your passphrase, this is the only other way in. Nobody can reset it for you. You won't see it again."))
                    Text(
                        b.recoveryKey.split("-").chunked(4).joinToString("\n") { it.joinToString("  ") },
                        Modifier.fillMaxWidth(), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
                    )
                }
            },
            confirmButton = { TextButton({ create.launch("oryvi-backup.oryvi") }, enabled = !working) { Text(tr("I've written it down")) } },
            dismissButton = { TextButton({ made = null }) { Text(tr("Cancel")) } },
        )
    }
    if (forgetting) ConfirmDialog(
        tr("Stop backing up?"), tr("The file you already saved stays where it is and still opens with your passphrase."), tr("Stop backing up"), { forgetting = false },
    ) { forgetting = false; model.forgetBackup() }
}

@Composable
private fun PassphraseDialog(working: Boolean, onDismiss: () -> Unit, onDone: (String) -> Unit) {
    var one by remember { mutableStateOf("") }
    var two by remember { mutableStateOf("") }
    val short = one.isNotEmpty() && one.length < MIN_PASSPHRASE
    val differs = two.isNotEmpty() && one != two
    AlertDialog(
        onDismissRequest = { if (!working) onDismiss() },
        title = { Text(tr("Choose a passphrase")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr("Four or five random words work well."))
                SecretField(one, tr("Passphrase"), if (short) tr("Use at least {0} characters", MIN_PASSPHRASE) else null) { one = it }
                SecretField(two, tr("Type it again"), if (differs) tr("These don't match") else null) { two = it }
            }
        },
        confirmButton = {
            TextButton({ onDone(one) }, enabled = !working && one.length >= MIN_PASSPHRASE && one == two) { Text(if (working) tr("Working…") else tr("Next")) }
        },
        dismissButton = { TextButton(onDismiss, enabled = !working) { Text(tr("Cancel")) } },
    )
}

private fun stamp(ms: Long): String =
    Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(Words.dates("d MMM, HH:mm"))
