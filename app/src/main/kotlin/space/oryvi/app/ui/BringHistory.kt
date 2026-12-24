package space.oryvi.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import space.oryvi.app.OryviModel
import java.time.LocalDate
import space.oryvi.app.tr
import space.oryvi.app.Words

private val withYear get() = Words.dates("d MMMM yyyy")

/** Paste dates or pick a file, check what Oryvi understood, then add it. */
@Composable
fun BringHistory(model: OryviModel) {
    var asking by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    val found by model.found.collectAsStateWithLifecycle()
    val working by model.working.collectAsStateWithLifecycle()
    val type = MaterialTheme.typography
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) { asking = false; model.readHistory(uri, LocalDate.now()) } }

    Link(tr("Bring history from another app")) { asking = true }
    if (asking) AlertDialog(
        onDismissRequest = { asking = false }, title = { Text(tr("Bring your history")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) {
                Text(tr("Paste the first day of each period, in any style. You can check them before they're added."))
                OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), label = { Text(tr("Dates")) }, placeholder = { Text(tr("3 Oct 2026, 1 Nov 2026")) }, minLines = 2, maxLines = 4)
                Text(tr("Files from Clue, Flo and drip work, and so do most spreadsheets."), style = type.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Link(tr("Choose a file instead")) { pick.launch(arrayOf("text/*", "application/zip", "application/x-zip-compressed", "application/json", "application/vnd.ms-excel", "application/octet-stream")) }
            }
        },
        confirmButton = { TextButton({ asking = false; model.readHistory(text, LocalDate.now()) }, enabled = text.isNotBlank() && !working) { Text(tr("Check dates")) } },
        dismissButton = { TextButton({ asking = false }) { Text(tr("Cancel")) } },
    )
    found?.let { f ->
        val n = f.periods.size
        AlertDialog(
            onDismissRequest = { model.found.value = null }, title = { Text(if (n == 1) tr("Found 1 period") else tr("Found {0} periods", n)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(6.dp)) {
                    Text(tr("Check that these are the first days of your periods."))
                    f.periods.reversed().take(24).forEach { p -> Text(p.start.format(withYear) + if (p.days > 1) ", ${days(p.days)}" else "", style = type.bodyLarge) }
                    if (n > 24) Text(tr("And {0} earlier ones, back to {1}.", n - 24, f.periods.first().start.format(withYear)), style = type.bodyMedium)
                    if (f.skipped > 0) Text(if (f.skipped == 1) tr("1 entry couldn't be read and is left out.") else tr("{0} entries couldn't be read and are left out.", f.skipped), style = type.bodyMedium)
                    Text(tr("Days with no flow level are added as medium."), style = type.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = { TextButton({ text = ""; model.addHistory() }) { Text(tr("Add them")) } },
            dismissButton = { TextButton({ model.found.value = null; if (text.isNotBlank()) asking = true }) { Text(tr("Not right")) } },
        )
    }
}
