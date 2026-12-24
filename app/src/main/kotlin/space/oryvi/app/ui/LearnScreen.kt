package space.oryvi.app.ui

import androidx.compose.ui.platform.LocalContext
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.net.Uri
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import space.oryvi.app.R
import space.oryvi.core.Article
import space.oryvi.core.CycleSettings
import space.oryvi.core.Learn
import space.oryvi.app.tr

/** Opens the list instead of one page. */
const val ALL_PAGES = "all"

/** Health pages, over the whole screen. [open] is a page's id or [ALL_PAGES]. */
@Composable
fun LearnScreen(open: String, settings: CycleSettings, leaflet: (Uri, Article) -> Unit, close: () -> Unit) {
    var at by rememberSaveable(open) { mutableStateOf(open) }
    val back = { if (at != ALL_PAGES && open == ALL_PAGES) at = ALL_PAGES else close() }
    BackHandler { back() }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column {
            IconButton(back, Modifier.padding(start = 6.dp, top = 6.dp)) { Icon(painterResource(R.drawable.ic_back), tr("Back")) }
            Box(Modifier.fillMaxSize(), Alignment.TopCenter) {
                // Each page starts at its top.
                key(at) {
                    Column(Modifier.widthIn(max = 620.dp).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).padding(bottom = 32.dp), Arrangement.spacedBy(12.dp)) {
                        val page = Learn[at]
                        if (page != null) Page(page) { leaflet(it, page) } else {
                            Text(tr("Health pages"), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
                            Text(tr("These are stored in the app, so nobody can tell what you read."), style = MaterialTheme.typography.bodyLarge)
                            Panel { Column(Modifier.padding(vertical = 6.dp)) { Learn.ordered(settings).forEach { a -> AboutRow(a.title, a.line) { at = a.id } } } }
                            Unreviewed()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Page(a: Article, leaflet: (Uri) -> Unit) {
    val type = MaterialTheme.typography; val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    val browser = LocalUriHandler.current
    Text(tr(a.title), Modifier.semantics { heading() }, style = type.headlineMedium)
    Text(tr(a.line), style = type.bodyLarge, color = quiet)
    a.urgent?.let { Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.large, MaterialTheme.colorScheme.errorContainer) {
        Text(tr(it), Modifier.padding(18.dp), style = type.bodyLarge, color = MaterialTheme.colorScheme.onErrorContainer)
    } }
    a.sections.forEach { s ->
        if (s.title.isNotEmpty()) Text(tr(s.title), Modifier.padding(top = 10.dp).semantics { heading() }, style = type.titleLarge)
        if (s.text.isNotEmpty()) Text(tr(s.text), style = type.bodyLarge)
        Bullets(s.points)
    }
    Panel(Modifier.padding(top = 10.dp)) {
        Column(Modifier.padding(18.dp), Arrangement.spacedBy(8.dp)) {
            Text(tr("Talk to a doctor if"), style = type.titleMedium)
            Bullets(a.doctor)
        }
    }
    Panel(Modifier.padding(top = 4.dp)) {
        val context = LocalContext.current
        val pick = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { if (it != null) leaflet(it) }
        Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 6.dp)) {
            Text(tr("Pass it on"), style = type.titleMedium)
            Text(tr("For a friend, a daughter, a partner, or a classroom wall. It holds nothing about you."), Modifier.padding(top = 4.dp), style = type.bodyMedium, color = quiet)
            Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                Link(tr("Share")) { context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, tr(a.title)).putExtra(Intent.EXTRA_TEXT, plain(a)), null)) }
                Link(tr("Save as a leaflet")) { pick.launch("oryvi-${a.id}.pdf") }
            }
        }
    }
    Text(tr("Sources"), Modifier.padding(top = 10.dp).semantics { heading() }, style = type.titleMedium)
    Text(tr("These open in your browser, outside Oryvi."), style = type.bodyMedium, color = quiet)
    a.sources.forEach { s ->
        // A phone with no browser can't open these, and that shouldn't close the app.
        Text(s.title, Modifier.fillMaxWidth().clickable { runCatching { browser.openUri(s.url) } }.padding(vertical = 10.dp), style = type.bodyMedium, color = MaterialTheme.colorScheme.primary)
    }
    Unreviewed()
}

/** The page as text for a message. */
private fun plain(a: Article): String = buildString {
    fun points(p: List<String>) = p.forEach { append("• ").append(tr(it)).append('\n') }
    append(tr(a.title)).append("\n\n"); a.urgent?.let { append(tr(it)).append("\n\n") }
    for (s in a.sections) { if (s.title.isNotEmpty()) append(tr(s.title)).append('\n'); if (s.text.isNotEmpty()) append(tr(s.text)).append('\n'); points(s.points); append('\n') }
    append(tr("Talk to a doctor if")).append('\n'); points(a.doctor)
    append('\n').append(tr("Sources")).append('\n'); a.sources.forEach { append(it.title).append(": ").append(it.url).append('\n') }
}

@Composable
private fun Bullets(points: List<String>) = points.forEach { p ->
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Text("•", style = MaterialTheme.typography.bodyLarge); Text(tr(p), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge) }
}

@Composable
private fun Unreviewed() = Text(
    tr("Written from the sources listed on each page. A doctor hasn't reviewed these pages yet, and they can't tell you what you have."),
    Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
)
