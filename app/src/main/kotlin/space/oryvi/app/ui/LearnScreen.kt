package space.oryvi.app.ui

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.runtime.remember
import androidx.compose.runtime.State
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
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
fun LearnScreen(open: String, settings: CycleSettings, still: Boolean, leaflet: (Uri, Article) -> Unit, close: () -> Unit) {
    var at by rememberSaveable(open) { mutableStateOf(open) }
    val back = { if (at != ALL_PAGES && open == ALL_PAGES) at = ALL_PAGES else close() }
    BackHandler { back() }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        // Each page starts at its top.
        key(at) {
            val scroll = rememberScrollState(); val clock = pondClock(still, scroll.isScrollInProgress)
            Box(Modifier.fillMaxSize(), Alignment.TopCenter) { Column(Modifier.widthIn(max = 620.dp).fillMaxSize().verticalScroll(scroll).padding(bottom = 32.dp)) {
                val page = Learn[at]
                if (page != null) Page(page, clock, back) { leaflet(it, page) } else {
                    IconButton(back, Modifier.padding(start = 6.dp, top = 6.dp)) { Icon(painterResource(R.drawable.ic_back), tr("Back")) }
                    Text(tr("Health pages"), Modifier.padding(start = 22.dp, end = 22.dp, top = 10.dp).semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
                    Text(tr("These are stored in the app, so nobody can tell what you read."), Modifier.padding(horizontal = 22.dp).padding(top = 4.dp, bottom = 12.dp), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val mine = remember(settings) { Learn.fitting(settings) }
                    // The ones that fit this person lie at the front of the pond, a little larger.
                    if (mine.isNotEmpty()) { Name(tr("For you")); mine.forEach { a -> PageRow(a, clock, large = true) { at = a.id } }; Name(tr("All the others")) }
                    (Learn.ordered(settings) - mine.toSet()).forEach { a -> PageRow(a, clock) { at = a.id } }
                    Box(Modifier.padding(horizontal = 22.dp)) { Unreviewed() }
                }
            } }
        }
    }
}

@Composable
private fun Name(text: String) = Text(text, Modifier.padding(start = 22.dp, end = 22.dp, top = 12.dp, bottom = 2.dp).semantics { heading() }, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

/** What lies on each page's pad. */
private val ICONS = mapOf(
    "pmos" to R.drawable.ic_set_cycle, "pain" to R.drawable.ic_page_pain, "heavy" to R.drawable.ic_page_heavy, "pmdd" to R.drawable.ic_page_pmdd, "thyroid" to R.drawable.ic_page_thyroid,
    "perimenopause" to R.drawable.ic_page_perimenopause, "products" to R.drawable.ic_page_products, "typical" to R.drawable.ic_page_typical, "cramps" to R.drawable.ic_page_cramps, "first" to R.drawable.ic_page_first,
    "late" to R.drawable.ic_page_late, "discharge" to R.drawable.ic_page_discharge, "ovulation" to R.drawable.ic_page_ovulation, "iron" to R.drawable.ic_page_iron,
)
private fun icon(a: Article) = ICONS[a.id] ?: R.drawable.ic_calendar
private fun number(a: Article) = Learn.articles.indexOf(a)
/** Which way a page's pad points: the same in the list and on the page. */
private fun turn(a: Article) = listOf(-.6f, 2.4f, -2.2f, .8f, 2f, -1f, 1.4f)[number(a) % 7]

/** A page to open: its pad, its name, and what it's about. The whole row is the button. */
@Composable
private fun PageRow(a: Article, clock: State<Float>, large: Boolean = false, open: () -> Unit) {
    val touch = remember { MutableInteractionSource() }; val pressed by touch.collectIsPressedAsState()
    val press = animateFloatAsState(if (pressed) 1f else 0f, spring(.5f, Spring.StiffnessMediumLow), label = "pad")
    val type = MaterialTheme.typography
    Row(Modifier.fillMaxWidth().clickable(touch, null, role = Role.Button, onClick = open).padding(start = 12.dp, end = 22.dp), Arrangement.spacedBy(if (large) 12.dp else 10.dp), Alignment.CenterVertically) {
        PadSpot(turn(a), number(a), if (large) 46.dp else 30.dp, clock, if (large) Modifier.size(122.dp, 88.dp) else Modifier.size(82.dp, 64.dp), { press.value }) {
            Icon(painterResource(icon(a)), null, Modifier.size(if (large) 28.dp else 21.dp), MaterialTheme.colorScheme.primary)
        }
        Column(Modifier.weight(1f).padding(vertical = 8.dp)) { Text(tr(a.title), style = type.titleMedium); Text(tr(a.line), style = type.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Page(a: Article, clock: State<Float>, back: () -> Unit, leaflet: (Uri) -> Unit) {
    val type = MaterialTheme.typography; val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    val browser = LocalUriHandler.current
    Box(Modifier.fillMaxWidth().heightIn(min = 156.dp)) {
        PadHeader(icon(a), turn(a), number(a), clock, Modifier.matchParentSize())
        Column {
            IconButton(back, Modifier.padding(start = 6.dp, top = 6.dp)) { Icon(painterResource(R.drawable.ic_back), tr("Back")) }
            // Large text gets the whole width, below the pad.
            val big = bigText(); var short by remember { mutableStateOf(true) }
            Text(tr(a.title), Modifier.padding(start = 22.dp, end = if (big) 22.dp else 150.dp, top = if (big) 96.dp else 14.dp).semantics { heading() }, style = type.headlineMedium, onTextLayout = { short = it.lineCount == 1 })
            // Beside a one-line title the pad still reaches down this far.
            Text(tr(a.line), Modifier.padding(start = 22.dp, end = if (short && !big) 150.dp else 22.dp, top = 8.dp, bottom = 6.dp), style = type.bodyLarge, color = quiet)
        }
    }
    Column(Modifier.padding(horizontal = 22.dp), Arrangement.spacedBy(12.dp)) {
        a.urgent?.let { Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.large, MaterialTheme.colorScheme.errorContainer) {
            Text(tr(it), Modifier.padding(18.dp), style = type.bodyLarge, color = MaterialTheme.colorScheme.onErrorContainer)
        } }
        a.sections.forEach { s ->
            if (s.title.isNotEmpty()) Text(tr(s.title), Modifier.padding(top = 10.dp).semantics { heading() }, style = type.titleLarge)
            if (s.text.isNotEmpty()) Text(tr(s.text), style = type.bodyLarge)
            Points(s.points, true)
        }
        // Warm rather than red: this part is a hand on the shoulder, not an alarm.
        val dark = isSystemInDarkTheme()
        Column(
            Modifier.padding(top = 10.dp).fillMaxWidth().background(Brush.linearGradient(if (dark) listOf(Color(0xFF4A2C4A), Color(0xFF3A2350)) else listOf(Color(0xFFFBE3D8), Color(0xFFF6D3DF))), RoundedCornerShape(26.dp)).padding(20.dp),
            Arrangement.spacedBy(10.dp),
        ) {
            Text(tr("Talk to a doctor if"), Modifier.semantics { heading() }, style = type.titleMedium)
            Points(a.doctor, false)
        }
        val context = LocalContext.current
        val pick = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { if (it != null) leaflet(it) }
        Text(tr("Pass it on"), Modifier.padding(top = 10.dp).semantics { heading() }, style = type.titleMedium)
        Text(tr("For a friend, a daughter, a partner, or a classroom wall. It holds nothing about you."), style = type.bodyMedium, color = quiet)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton({ context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, tr(a.title)).putExtra(Intent.EXTRA_TEXT, plain(a)), null)) }) { Text(tr("Share")) }
            OutlinedButton({ pick.launch("oryvi-${a.id}.pdf") }) { Text(tr("Save as a leaflet")) }
        }
        Text(tr("Sources"), Modifier.padding(top = 10.dp).semantics { heading() }, style = type.titleMedium)
        Text(tr("These open in your browser, outside Oryvi."), style = type.bodyMedium, color = quiet)
        a.sources.forEach { s ->
            // A phone with no browser can't open these, and that shouldn't close the app.
            Text(s.title, Modifier.fillMaxWidth().clickable { runCatching { browser.openUri(s.url) } }.padding(vertical = 10.dp), style = type.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
        Unreviewed()
    }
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
private fun Points(points: List<String>, filled: Boolean) = points.forEach { p ->
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Bead(filled, Modifier.padding(top = 8.dp)); Text(tr(p), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge) }
}

@Composable
private fun Unreviewed() = Text(
    tr("Written from the sources listed on each page. A doctor hasn't reviewed these pages yet, and they can't tell you what you have."),
    Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
)
