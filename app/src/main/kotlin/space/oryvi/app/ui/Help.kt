package space.oryvi.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import space.oryvi.app.BuildConfig
import space.oryvi.app.Words
import space.oryvi.app.tr
import space.oryvi.core.Feedback
import kotlin.math.roundToInt

/** A way to say what's wrong or missing, and to find a newer version. Oryvi can't go online, so each one hands over to another app. */
@Composable
fun HelpPanel(pages: () -> Unit) {
    val context = LocalContext.current
    var writing by rememberSaveable { mutableStateOf(false) }
    Panel {
        Column(Modifier.padding(vertical = 6.dp)) {
            AboutRow(tr("Health pages"), tr("These are stored in the app, so nobody can tell what you read.")) { pages() }
            AboutRow(tr("Send feedback"), tr("A problem, or something you wish Oryvi did.")) { writing = true }
            AboutRow(tr("Check for updates"), tr("You have {0}. This opens the download page in your browser.", BuildConfig.VERSION_NAME)) { context.browse(Feedback.VERSIONS) }
        }
    }
    if (writing) FeedbackDialog { writing = false }
}

/** Shows every word that will be sent before anything leaves the app. */
@Composable
private fun FeedbackDialog(done: () -> Unit) {
    val context = LocalContext.current
    var words by rememberSaveable { mutableStateOf("") }
    var withPhone by rememberSaveable { mutableStateOf(false) }
    val size = (LocalDensity.current.fontScale * 100).roundToInt()
    val facts = Feedback.facts(BuildConfig.VERSION_NAME, if (withPhone) Feedback.phone(Build.MANUFACTURER, Build.MODEL, Build.VERSION.RELEASE, Words.language, size) else null)
    PickSheet(tr("Send feedback"), done, tr("Send"), words.isNotBlank(), { context.mail(Feedback.message(words, facts)); done() }) {
        Text(tr("What happened, or what would help you?"), style = MaterialTheme.typography.bodyLarge)
        OutlinedTextField(words, { words = it }, Modifier.fillMaxWidth(), label = { Text(tr("Message")) }, minLines = 3, maxLines = 8)
        SwitchRow(tr("Add my phone model"), tr("Some problems only happen on some phones."), withPhone, 0.dp) { withPhone = it }
        Text(tr("Sent with your message: {0}", facts), style = MaterialTheme.typography.bodyMedium)
        Text(tr("Please leave out your own dates and symptoms. Your email app opens next, and nothing goes out until you press send there. We'll see your address and only use it to reply."), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A phone without a browser is rare, and then nothing happens rather than a crash. */
private fun Context.browse(address: String) { runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(address))) } }

/** Opens the person's own email app with everything filled in. Without one, any other app that can share text will do. */
private fun Context.mail(text: String) {
    val mail = Intent(Intent.ACTION_SENDTO, Uri.parse(Feedback.link(text)))
    runCatching { startActivity(mail) }.onFailure {
        runCatching { startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_EMAIL, arrayOf(Feedback.MAIL)).putExtra(Intent.EXTRA_TEXT, text), null)) }
    }
}
