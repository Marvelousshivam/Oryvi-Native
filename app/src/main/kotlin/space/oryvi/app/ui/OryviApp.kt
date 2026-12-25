package space.oryvi.app.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import space.oryvi.app.LogAsk
import space.oryvi.app.OryviModel
import space.oryvi.app.Screen
import java.time.LocalDate
import space.oryvi.app.tr

@Composable
fun OryviApp(model: OryviModel, unlocked: Boolean, unlock: (() -> Unit) -> Unit, canLock: () -> Boolean, asked: LogAsk? = null, answered: () -> Unit = {}) = OryviTheme {
    val screen by model.screen.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(model) { model.message.collect { text -> if (text != null) { model.message.value = null; snackbar.showSnackbar(tr(text)) } } }

    // The date can change while the app sits in the background.
    var today by remember { mutableStateOf(LocalDate.now()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { today = LocalDate.now() }

    val ready = (screen as? Screen.Ready)?.saved
    val inside = ready != null && ready.prefs.onboarded && (!ready.prefs.lock || unlocked)
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var logging by remember { mutableStateOf(false) }
    var mood by remember { mutableStateOf<String?>(null) }
    // A tap on a widget opens today's log, once the app is unlocked and set up.
    LaunchedEffect(asked, inside) { if (asked != null && inside) { mood = asked.mood; logging = true; answered() } }
    BackHandler(inside && tab != 0) { tab = 0 }
    var reading by rememberSaveable { mutableStateOf<String?>(null) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar, Modifier.padding(bottom = if (inside) 84.dp else 0.dp)) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (val s = screen) {
                Screen.Loading -> Unit
                Screen.Unreadable -> Unreadable(model)
                is Screen.Ready -> {
                    val still = s.saved.prefs.reduceMotion || animationsOff()
                    when {
                        !s.saved.prefs.onboarded -> Box(Modifier.widthIn(max = 600.dp).fillMaxSize().align(Alignment.TopCenter)) { Onboarding(model, s.saved, today, still, unlock, canLock) }
                        !inside -> Locked(still) { unlock {} }
                        else -> AnimatedContent(
                            tab, Modifier.fillMaxSize(), label = "tab", contentAlignment = Alignment.TopCenter,
                            transitionSpec = {
                                if (still) fadeIn(tween(0)) togetherWith fadeOut(tween(0)) else {
                                    val way = if (targetState > initialState) 1 else -1
                                    (slideInHorizontally(tween(320)) { w -> way * w / 8 } + fadeIn(tween(260))) togetherWith
                                        (slideOutHorizontally(tween(220)) { w -> -way * w / 8 } + fadeOut(tween(160)))
                                }
                            },
                        ) {
                            // Home uses the whole width; lists stay narrow enough to read.
                            Box(Modifier.fillMaxSize(), Alignment.TopCenter) { Box(Modifier.widthIn(max = if (it == 0) 1000.dp else 560.dp).fillMaxHeight()) { when (it) {
                                0 -> HomeScreen(model, s.saved, today, still) { id -> reading = id }
                                1 -> CalendarScreen(model, s.saved, today)
                                2 -> PatternsScreen(model, s.saved, today, still) { id -> reading = id }
                                else -> SettingsScreen(model, s.saved, still, unlock, canLock) { id -> reading = id }
                            } } }
                        }
                    }
                    // Content fades out behind the pill instead of colliding with it.
                    if (inside) Box(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(118.dp)
                            .background(Brush.verticalGradient(0f to Color.Transparent, .6f to MaterialTheme.colorScheme.background)),
                    )
                    if (inside) FloatingPill(tab, { tab = it }, { mood = null; logging = true }, Modifier.align(Alignment.BottomCenter))
                    if (inside) AnimatedContent(
                        reading, Modifier.fillMaxSize(), label = "reading",
                        transitionSpec = {
                            if (still) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            else (slideInVertically(tween(300)) { it / 10 } + fadeIn(tween(220))) togetherWith (slideOutVertically(tween(220)) { it / 10 } + fadeOut(tween(160)))
                        },
                    ) { id -> if (id != null) LearnScreen(id, s.saved.data.settings, still, model::saveLeaflet) { reading = null } }
                    if (inside && logging) LogSheet(
                        today, s.saved.data.draft(today).let { d -> mood?.let { d.copy(mood = it) } ?: d }, s.saved.data.settings, { logging = false },
                        { name -> model.cycle { c -> c.copy(customSymptoms = c.customSymptoms + name) } },
                    ) { model.log(today, it); logging = false }
                }
            }
        }
    }
}

/** Follows the phone's own "Remove animations" setting. */
@Composable
private fun animationsOff(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember { android.provider.Settings.Global.getFloat(resolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
}

@Composable
private fun Locked(still: Boolean, unlock: () -> Unit) {
    LaunchedEffect(Unit) { unlock() }
    Column(Modifier.fillMaxSize().padding(28.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        LotusMark(.08f, still, Modifier.fillMaxWidth().height(220.dp))
        Spacer(Modifier.height(24.dp))
        BigButton(tr("Unlock"), onClick = unlock)
    }
}

@Composable
private fun Unreadable(model: OryviModel) {
    var asking by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(28.dp), Arrangement.Center) {
        Text(tr("Your records can't be opened"), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(12.dp))
        Text(
            tr("The encryption key on this phone no longer matches the file. Restarting the phone sometimes fixes it. If not, restore a backup. Nothing has been deleted."),
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.height(24.dp))
        RestoreButton(model, tr("Restore a backup"))
        TextButton({ asking = true }) { Text(tr("Start over"), color = MaterialTheme.colorScheme.error) }
    }
    if (asking) ConfirmDialog(
        tr("Start over?"), tr("This permanently deletes the unreadable records on this phone."), tr("Delete and start over"),
        onDismiss = { asking = false },
    ) { asking = false; model.wipe() }
}

/** Picks a file, then asks for the passphrase or recovery key. */
@Composable
fun RestoreButton(model: OryviModel, label: String) {
    var picked by remember { mutableStateOf<android.net.Uri?>(null) }
    val working by model.working.collectAsStateWithLifecycle()
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked = it }
    Link(label) { pick.launch(arrayOf("*/*")) }
    picked?.let { uri ->
        SecretDialog(
            title = tr("Open your backup"),
            text = tr("This replaces what's in Oryvi on this phone with the backup."),
            label = tr("Passphrase or recovery key"),
            action = tr("Restore"), working = working, onDismiss = { picked = null },
        ) { secret -> model.restore(uri, secret) { picked = null } }
    }
}

@Composable
fun Centered(text: String, style: androidx.compose.ui.text.TextStyle, modifier: Modifier = Modifier) =
    Text(text, modifier.fillMaxWidth(), style = style, textAlign = TextAlign.Center)

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable () -> Unit) =
    Surface(modifier.fillMaxWidth(), MaterialTheme.shapes.large, MaterialTheme.colorScheme.surfaceContainerLow, content = content)
