package space.oryvi.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import space.oryvi.core.DateRange
import java.time.LocalDate
import space.oryvi.app.tr
import space.oryvi.app.Words

/** Day and month stay on one line. */
fun LocalDate.short(): String = format(Words.dates("d MMM")).replace(' ', '\u00A0')
fun LocalDate.long(): String = format(Words.dates("EEEE d MMMM"))
/** For the start of a line: French and Spanish write weekdays small. */
fun LocalDate.title(): String = long().replaceFirstChar { it.titlecase(Words.locale) }
fun DateRange.short(): String =
    if (start == end) start.short()
    else if (start.month == end.month) tr("{0} to {1}", start.dayOfMonth, end.short()) else tr("{0} to {1}", start.short(), end.short())
fun days(n: Int) = if (n == 1) tr("1 day") else tr("{0} days", n)

@Composable
fun BigButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) =
    Button(onClick, modifier.fillMaxWidth().height(56.dp), enabled) { Text(text) }

/** A text action that lines up with the text above it. */
@Composable
fun Link(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) =
    TextButton(onClick, modifier, enabled, contentPadding = PaddingValues(vertical = 10.dp)) { Text(text) }

/** True when text is so large that side-by-side layouts stop working. */
@Composable
fun bigText(): Boolean = LocalDensity.current.fontScale > 1.3f

/** Chip that gives a small spring when chosen. */
@Composable
fun Chip(text: String, on: Boolean, toggle: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val c = MaterialTheme.colorScheme
    val scale by animateFloatAsState(if (on) 1f else .95f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "chip")
    val fill by animateColorAsState(if (on) c.primary else c.surfaceVariant, label = "fill")
    Surface(
        // Grows from its left edge, so a column of chips stays lined up.
        Modifier.graphicsLayer { scaleX = scale; scaleY = scale; transformOrigin = TransformOrigin(0f, .5f) }.clip(CircleShape).toggleable(on, role = Role.Checkbox) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); toggle()
        },
        CircleShape, fill, if (on) c.onPrimary else c.onSurface,
    ) { Text(tr(text), Modifier.padding(horizontal = 16.dp, vertical = 13.dp), style = MaterialTheme.typography.bodyMedium) }
}

@Composable
fun SwitchRow(title: String, detail: String?, on: Boolean, inset: Dp = 18.dp, change: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(on, role = Role.Switch, onValueChange = change).padding(horizontal = inset, vertical = 12.dp),
        Arrangement.spacedBy(16.dp), Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        BeadSwitch(on)
    }
}

@Composable
fun StepRow(title: String, value: Int, range: IntRange, show: (Int) -> String, change: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        FilledTonalIconButton({ change(value - 1) }, Modifier.semantics { contentDescription = tr("{0}, less", title) }, enabled = value > range.first) { Text("−") }
        Text(show(value), Modifier.widthIn(min = 76.dp), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Light, fontSize = 18.sp), textAlign = TextAlign.Center)
        FilledTonalIconButton({ change(value + 1) }, Modifier.semantics { contentDescription = tr("{0}, more", title) }, enabled = value < range.last) { Text("+") }
    }
}

/** A length someone may not know. Null shows as "Not sure". */
@Composable
fun LengthRow(title: String, value: Int?, usual: Int, range: IntRange, change: (Int?) -> Unit) {
    StepRow(title, value ?: usual, range, { if (value == null) tr("Not sure") else days(it) }) { change(if (value == null) usual else it) }
    if (value != null) TextButton({ change(null) }, Modifier.padding(start = 6.dp)) { Text(tr("I'm not sure")) }
}

/** One answer from a list, as full-width pills. Tapping the chosen one again clears it when [clearable]. */
@Composable
fun <T> Choices(options: List<T>, chosen: T?, label: (T) -> String, clearable: Boolean = true, pick: (T?) -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().selectableGroup(), Arrangement.spacedBy(8.dp)) {
        options.forEach { o ->
            val on = o == chosen
            val fill by animateColorAsState(if (on) c.primary else c.surfaceVariant, label = "choice")
            Surface(
                Modifier.fillMaxWidth().clip(CircleShape).selectable(on, role = Role.RadioButton) { pick(if (on && clearable) null else o) },
                CircleShape, fill, if (on) c.onPrimary else c.onSurface,
            ) { Text(tr(label(o)), Modifier.padding(horizontal = 22.dp, vertical = 15.dp), style = MaterialTheme.typography.titleMedium) }
        }
    }
}

@Composable
fun ConfirmDialog(title: String, text: String, action: String, onDismiss: () -> Unit, onConfirm: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) }, text = { Text(text) },
    confirmButton = { TextButton(onConfirm) { Text(action, color = MaterialTheme.colorScheme.error) } },
    dismissButton = { TextButton(onDismiss) { Text(tr("Cancel")) } },
)

/** Names a symptom that isn't on the list. */
@Composable
fun NameDialog(taken: Collection<String>, onDismiss: () -> Unit, onDone: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    val clean = name.trim().replaceFirstChar { it.uppercase() }
    val used = taken.any { it.equals(clean, ignoreCase = true) }
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text(tr("Add your own symptom")) },
        text = {
            OutlinedTextField(
                name, { name = it.filter { c -> c != ';' && c != '\n' }.take(30) }, Modifier.fillMaxWidth(), label = { Text(tr("Name")) }, singleLine = true,
                isError = used, supportingText = if (used) { { Text(tr("That's already on your list")) } } else null,
            )
        },
        confirmButton = { TextButton({ onDone(clean) }, enabled = clean.isNotEmpty() && !used) { Text(tr("Add")) } },
        dismissButton = { TextButton(onDismiss) { Text(tr("Cancel")) } },
    )
}

/** Warns first, then asks where to save. */
@Composable
fun SaveFile(label: String, fileName: String, mime: String, warning: String, save: (Uri) -> Unit) {
    var warn by remember { mutableStateOf(false) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(mime)) { it?.let(save) }
    Link(label) { warn = true }
    if (warn) AlertDialog(
        onDismissRequest = { warn = false }, title = { Text(tr("This copy can be read by anyone")) }, text = { Text(warning) },
        confirmButton = { TextButton({ warn = false; pick.launch(fileName) }) { Text(tr("Choose where to save")) } },
        dismissButton = { TextButton({ warn = false }) { Text(tr("Cancel")) } },
    )
}

@Composable
fun SecretField(value: String, label: String, error: String? = null, change: (String) -> Unit) = OutlinedTextField(
    value, change, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true,
    visualTransformation = PasswordVisualTransformation(),
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
    isError = error != null, supportingText = error?.let { { Text(it) } },
)

@Composable
fun SecretDialog(title: String, text: String, label: String, action: String, working: Boolean, onDismiss: () -> Unit, onDone: (String) -> Unit) {
    var secret by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { if (!working) onDismiss() },
        title = { Text(title) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { Text(text); SecretField(secret, label) { secret = it } } },
        confirmButton = { TextButton({ onDone(secret) }, enabled = secret.isNotBlank() && !working) { Text(if (working) tr("Opening…") else action) } },
        dismissButton = { TextButton(onDismiss, enabled = !working) { Text(tr("Cancel")) } },
    )
}
