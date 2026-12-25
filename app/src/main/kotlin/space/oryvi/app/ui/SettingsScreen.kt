package space.oryvi.app.ui

import space.oryvi.app.Widgets
import space.oryvi.app.Kind
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.launch
import space.oryvi.app.OryviModel
import space.oryvi.app.Prefs
import space.oryvi.app.R
import space.oryvi.app.Saved
import space.oryvi.app.Words
import space.oryvi.app.tr
import space.oryvi.core.AgeBand
import space.oryvi.core.CycleSettings
import space.oryvi.core.HeadsUp
import space.oryvi.core.Language
import space.oryvi.core.NewBackup

/** How things stand on each topic, in a few words, and whether it's set up. */
@Composable
private fun standing(pad: Pad, saved: Saved): Pair<String, Boolean> {
    val p = saved.prefs; val s = saved.data.settings
    fun or(text: String?, none: String) = (text ?: none) to (text != null)
    return when (pad) {
        Pad.Cycle -> or(s.typicalCycle?.let { days(it) } ?: s.regularity?.let { tr(it.label) }, tr("Not told"))
        Pad.Reminders -> or(listOf(p.periodReminder, p.usualReminder, p.dailyReminder, p.kitReminder).count { it }.takeIf { it > 0 }?.let { tr("{0} on", it) }, tr("All off"))
        Pad.Care -> or((s.medicines.map { it.name } + listOfNotNull(s.birthControl?.let { tr(it.method.label) }) + s.kit.items.sorted().map { tr(it) }).take(2).joinToString().ifEmpty { null }, tr("Nothing yet"))
        Pad.Signs -> or(tr("On").takeIf { s.signs || p.health }, tr("Off"))
        Pad.Safe -> or(tr("Backed up").takeIf { p.backupUri != null }, tr("No backup yet"))
        Pad.Look -> Words.language.own to true
    }
}

/** The pond from above. Each lily pad is a topic and opens its own page. */
@Composable
fun SettingsScreen(model: OryviModel, saved: Saved, still: Boolean, unlock: (() -> Unit) -> Unit, canLock: () -> Boolean, read: (String) -> Unit) {
    var at by rememberSaveable { mutableStateOf<Pad?>(null) }
    val clock = pondClock(still)
    BackHandler(at != null) { at = null }
    AnimatedContent(
        at, Modifier.fillMaxSize(), label = "topic",
        transitionSpec = {
            if (still) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            else (fadeIn(tween(260)) + scaleIn(tween(320), if (targetState != null) .94f else 1.04f)) togetherWith fadeOut(tween(160))
        },
    ) { pad ->
        if (pad == null) Pads(saved, clock, { at = it }, read) else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().heightIn(min = 156.dp)) {
                PadHeader(pad, clock, Modifier.matchParentSize())
                Column(Modifier.padding(end = 150.dp)) {
                    IconButton({ at = null }, Modifier.padding(start = 6.dp, top = 6.dp)) { Icon(painterResource(R.drawable.ic_back), tr("Back")) }
                    Text(pad.title, Modifier.padding(start = 22.dp, top = 22.dp, bottom = 18.dp).semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
                }
            }
            Column(Modifier.padding(horizontal = 18.dp).padding(bottom = PillSpace), Arrangement.spacedBy(10.dp)) {
                when (pad) {
                    Pad.Cycle -> {
                        Panel { CycleControls(saved.data.settings) { next -> model.cycle { next } } }
                        Heading(tr("About you"))
                        AboutPanel(saved.data.settings) { next -> model.cycle { next } }
                    }
                    Pad.Reminders -> ReminderPanel(model, saved.prefs)
                    Pad.Care -> CarePanel(model, saved)
                    Pad.Signs -> HealthPanel(model, saved)
                    Pad.Safe -> SafePage(model, saved.prefs, unlock, canLock)
                    Pad.Look -> LookPage(model, saved.prefs)
                }
            }
        }
    }
}

@Composable
private fun Pads(saved: Saved, clock: State<Float>, open: (Pad) -> Unit, read: (String) -> Unit) = Column(
    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 16.dp),
) {
    Text(tr("Settings"), Modifier.padding(start = 10.dp).semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
    val big = bigText()
    BoxWithConstraints(Modifier.padding(top = 4.dp, bottom = 22.dp)) {
        val across = if (big) 1 else if (maxWidth > 480.dp) 3 else 2
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Pad.entries.chunked(across).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEachIndexed { i, pad ->
                        val (state, set) = standing(pad, saved)
                        // Every second one lies a little lower, the way pads do.
                        PadTile(pad, state, set, clock, Modifier.weight(1f).padding(top = if (i % 2 == 1) 14.dp else 0.dp)) { open(pad) }
                    }
                }
            }
        }
    }
    HelpPanel { read(ALL_PAGES) }
    Text(
        tr("Oryvi gives estimates, not medical advice. It can't diagnose anything and isn't contraception."),
        Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 18.dp, bottom = PillSpace), style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
    )
}

@Composable
private fun SafePage(model: OryviModel, p: Prefs, unlock: (() -> Unit) -> Unit, canLock: () -> Boolean) {
    var deleting by remember { mutableStateOf(false) }
    LockPanel(model, p, unlock, canLock)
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
    TextButton({ deleting = true }, Modifier.fillMaxWidth()) { Text(tr("Delete everything"), color = MaterialTheme.colorScheme.error) }
    if (deleting) ConfirmDialog(
        tr("Delete everything?"),
        tr("This permanently deletes all your logs and settings from this phone. Backup files you saved elsewhere stay where they are."),
        tr("Delete everything"), { deleting = false },
    ) { deleting = false; model.wipe() }
}

@Composable
private fun LookPage(model: OryviModel, p: Prefs) {
    var language by remember { mutableStateOf(false) }
    var naming by remember { mutableStateOf(false) }
    var widgets by remember { mutableStateOf(false) }
    // Named in several languages, so it can be found from any.
    Panel { Column(Modifier.padding(vertical = 6.dp)) {
        AboutRow(languageRow(), Words.language.own, told = true) { language = true }
        AboutRow(tr("What Oryvi calls you"), p.name.ifBlank { null }, tr("Nothing yet"), told = p.name.isNotBlank()) { naming = true }
        AboutRow(tr("Home screen widgets"), if (p.widgetWords && !p.lock) tr("With colours and dates") else tr("Only a number"), told = p.widgetWords && !p.lock) { widgets = true }
    } }
    Panel { Column(Modifier.padding(vertical = 6.dp)) {
        SwitchRow(tr("Plain home"), tr("Keeps the ring of days and removes the lotus."), p.plainHome) { on -> model.prefs { it.copy(plainHome = on) } }
        SwitchRow(tr("Reduce motion"), tr("Keeps the lotus and pond still."), p.reduceMotion) { on -> model.prefs { it.copy(reduceMotion = on) } }
    } }
    if (naming) {
        var name by remember { mutableStateOf(p.name) }
        PickSheet(tr("What Oryvi calls you"), { naming = false; model.prefs { it.copy(name = name.trim()) } }) { NameField(name) { name = it } }
    }
    if (widgets) PickSheet(tr("Home screen widgets"), { widgets = false }) { WidgetShelf(model, p) }
    if (language) PickSheet(languageRow(), { language = false }) {
        Choices(Language.entries, Words.language, { it.own }, clearable = false) { l -> model.prefs { it.copy(language = l) } }
        Text(tr("The translations are new and still need checking by people who speak them. Backups, spreadsheets and the PDF for a doctor stay in English."), style = MaterialTheme.typography.bodyMedium)
    }
}

/** Every widget as it looks on a home screen, with made-up days. Tapping one asks the phone to add it. */
@Composable
private fun WidgetShelf(model: OryviModel, p: Prefs) {
    val context = LocalContext.current
    var cant by remember { mutableStateOf(false) }
    SwitchRow(tr("Show more on widgets"), if (p.lock) tr("Off while Oryvi is locked, so widgets show only a number.") else tr("Adds the lotus, colours and your next dates. Off, widgets show only a number."), p.widgetWords, inset = 0.dp) { on -> model.prefs { it.copy(widgetWords = on) } }
    Text(if (cant) tr("Your home screen can't add it from here. Hold an empty spot on it, then look for Widgets.") else tr("Tap one to add it. These show made-up days."), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    val one = @Composable { kind: Kind, picture: Int, name: String, m: Modifier ->
        Column(m.clickable(role = Role.Button) { cant = !Widgets.add(context, kind) }, Arrangement.spacedBy(4.dp)) {
            Image(painterResource(picture), null, Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth)
            Text(name, Modifier.padding(start = 8.dp), style = MaterialTheme.typography.labelLarge)
        }
    }
    one(Kind.Pond, R.drawable.preview_pond, tr("Lotus"), Modifier.fillMaxWidth())
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        one(Kind.Ring, R.drawable.preview_ring, tr("Ring of days"), Modifier.weight(2f)); one(Kind.Log, R.drawable.preview_log, tr("Log today"), Modifier.weight(1.4f).padding(horizontal = 14.dp))
    }
    one(Kind.Ahead, R.drawable.preview_ahead, tr("Days ahead"), Modifier.fillMaxWidth())
    one(Kind.Mood, R.drawable.preview_mood, tr("Mood"), Modifier.fillMaxWidth())
}

/** Always says "Language" too, so it can be found from any language. */
private fun languageRow() = if (Words.language == Language.English) "Language / भाषा / ভাষা / Idioma / Langue / Sprache" else "${tr("Language")} / Language"

/** App lock and reminders together, for setup. */
@Composable
fun PrivacyControls(model: OryviModel, p: Prefs, unlock: (() -> Unit) -> Unit, canLock: () -> Boolean) {
    LockPanel(model, p, unlock, canLock)
    ReminderPanel(model, p)
}

@Composable
private fun LockPanel(model: OryviModel, p: Prefs, unlock: (() -> Unit) -> Unit, canLock: () -> Boolean) = Panel {
    Column(Modifier.padding(vertical = 6.dp)) {
        SwitchRow(tr("Lock Oryvi"), tr("Opens with your fingerprint, face or phone PIN."), p.lock) { on ->
            when {
                !on -> model.prefs { it.copy(lock = false) }
                canLock() -> unlock { model.prefs { it.copy(lock = true) } }
                else -> model.message.value = tr("Set up a screen lock on your phone first.")
            }
        }
    }
}

@Composable
private fun ReminderPanel(model: OryviModel, p: Prefs) {
    val allowed = askToNotify(model)
    fun reminder(on: Boolean, change: (Prefs) -> Prefs) = if (on) allowed { model.prefs(change) } else model.prefs(change)
    Panel {
        Column(Modifier.padding(vertical = 6.dp)) {
            SwitchRow(tr("Remind me before a period"), if (p.periodAhead <= 1) tr("The day before it could start.") else tr("{0} before it could start.", days(p.periodAhead)), p.periodReminder) { on -> reminder(on) { it.copy(periodReminder = on) } }
            if (p.periodReminder) DayBeads(p.periodAhead, HeadsUp.CHOICES) { n -> model.prefs { it.copy(periodAhead = n) } }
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
            AboutRow(tr("Right now"), tr(s.situation.label), told = true) { open = "situation" }
            AboutRow(tr("Age"), s.age?.let { tr(it.label) }, told = s.age != null) { open = "age" }
            AboutRow(tr("Conditions"), s.conditions.sorted().joinToString { tr(it.label) }.ifEmpty { null }, told = s.conditions.isNotEmpty()) { open = "conditions" }
            AboutRow(tr("Oryvi helps me"), s.goal?.let { tr(it.label) }?.replaceFirstChar { it.lowercase() }, told = s.goal != null) { open = "goal" }
            AboutRow(tr("I keep track of"), s.tracked.size.takeIf { it > 0 }?.let { if (it == 1) tr("1 symptom") else tr("{0} symptoms", it) }, told = s.tracked.isNotEmpty()) { open = "tracked" }
        }
    }
    val close = { open = null }
    when (open) {
        "situation" -> PickSheet(tr("Does any of this apply right now?"), close) { SituationQuestion(s, change) }
        "age" -> PickSheet(tr("How old are you?"), close) { AgeQuestion(s, change) }
        "conditions" -> PickSheet(tr(CONDITIONS_TITLE), close) { ConditionsQuestion(s, change) }
        "goal" -> PickSheet(tr("What would help most?"), close) { GoalQuestion(s, change) }
        "tracked" -> PickSheet(tr("What do you want to keep track of?"), close) {
            TrackedQuestion(s, change)
            SwitchRow(tr("Discharge"), null, s.logDischarge, inset = 0.dp) { on -> change(s.copy(logDischarge = on)) }
            // Never offered to someone who said they're under 18.
            if (s.age != AgeBand.Under18) SwitchRow(tr("Sex and sex drive"), tr("Goes in the PDF for a doctor only if you add it."), s.logSex, inset = 0.dp) { on -> change(s.copy(logSex = on)) }
        }
    }
}

/** [told] puts a bead in front: filled once there's an answer. */
@Composable
fun AboutRow(title: String, value: String?, none: String = tr("Not told"), told: Boolean? = null, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 12.dp), Arrangement.spacedBy(14.dp),
) {
    if (told != null) Bead(told, Modifier.padding(top = 7.dp))
    Column {
        Text(tr(title), style = MaterialTheme.typography.titleMedium)
        Text(tr(value ?: none), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** One question or form, on the same sheet that logging uses. With [act], the button does that and there's a way to cancel. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickSheet(title: String, close: () -> Unit, action: String = tr("Done"), enabled: Boolean = true, act: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    ModalBottomSheet(close, sheetState = sheet) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding()) {
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp), Arrangement.spacedBy(14.dp)) {
                Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                content()
            }
            Column(Modifier.padding(horizontal = 22.dp).padding(top = 14.dp, bottom = if (act == null) 14.dp else 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                BigButton(action, enabled = enabled) { scope.launch { sheet.hide(); (act ?: close)() } }
                if (act != null) TextButton({ scope.launch { sheet.hide(); close() } }) { Text(tr("Cancel")) }
            }
        }
    }
}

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
