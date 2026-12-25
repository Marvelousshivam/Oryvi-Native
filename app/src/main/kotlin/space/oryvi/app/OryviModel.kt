package space.oryvi.app

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import space.oryvi.core.*
import java.time.LocalDate
import java.util.Base64

sealed interface Screen {
    data object Loading : Screen
    /** A record exists but can't be decrypted. Nothing is overwritten until the person decides. */
    data object Unreadable : Screen
    data class Ready(val saved: Saved) : Screen
}

class OryviModel(private val app: Application) : AndroidViewModel(app) {
    private val store = Store(app)
    private val _screen = MutableStateFlow<Screen>(Screen.Loading)
    val screen: StateFlow<Screen> = _screen
    val message = MutableStateFlow<String?>(null)
    /** True while a passphrase is being turned into a key, which is slow on purpose. */
    val working = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            val first = withContext(disk) {
                try { Screen.Ready(store.load()) } catch (e: Exception) { Screen.Unreadable }
            }
            if (first is Screen.Ready) Words.use(first.saved.prefs)
            _screen.value = first
            readHealth()
        }
    }

    private val saved: Saved? get() = (_screen.value as? Screen.Ready)?.saved

    private fun commit(next: Saved) {
        Words.use(next.prefs)
        _screen.value = Screen.Ready(next)
        // Not tied to the screen: closing the app must not cancel a save.
        background.launch(disk) {
            try { store.save(next) } catch (e: Exception) { message.value = tr("Couldn't save. Check that your phone has free space.") }
            Reminders.schedule(app, next)
            Widgets.show(app, next)
        }
    }

    private fun edit(change: (OryviData) -> OryviData) {
        val s = saved ?: return
        commit(Saved(change(s.data), s.prefs.copy(backupPending = s.prefs.backupUri != null)))
    }

    fun log(date: LocalDate, log: DayLog) = edit { it.withLog(date, log) }
    /** Saves which days were bleeding, after marking them on the calendar. */
    fun periodDays(marked: Set<LocalDate>) = edit { PeriodDays.save(it, marked) }
    fun cycle(change: (CycleSettings) -> CycleSettings) = edit { it.copy(settings = change(it.settings)) }
    fun prefs(change: (Prefs) -> Prefs) { saved?.let { commit(it.copy(prefs = change(it.prefs))) } }

    fun finishSetup(settings: CycleSettings, name: String = "") {
        val s = saved ?: return
        commit(Saved(s.data.copy(settings = settings), s.prefs.copy(onboarded = true, name = name.trim())))
    }

    fun wipe() {
        viewModelScope.launch {
            withContext(disk) { store.wipe(); Reminders.cancel(app); Widgets.show(app, Saved()) }
            // The language stays: someone starting over still wants to be able to read.
            _screen.value = Screen.Ready(Saved(prefs = Prefs(language = saved?.prefs?.language)))
        }
    }

    // Backup

    fun createKeys(passphrase: String, done: (NewBackup) -> Unit) = slow { val b = Backup.create(passphrase); { done(b) } }

    fun startBackup(uri: Uri, keys: BackupKeys) {
        val s = saved ?: return
        slow {
            write(uri, Backup.seal(s.data, keys))
            // Some storage apps don't allow lasting access. The backup is still good, but later ones are manual.
            val lasting = try {
                app.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                true
            } catch (e: SecurityException) { false };
            {
                prefs {
                    it.copy(
                        backupHeader = keys.header, backupKey = Base64.getEncoder().encodeToString(keys.dataKey),
                        backupUri = if (lasting) uri.toString() else null, lastBackup = System.currentTimeMillis(), backupPending = false,
                    )
                }
                message.value = if (lasting) tr("Backup saved. Oryvi will keep it up to date.")
                else tr("Backup saved. This location doesn't allow automatic updates, so save a new one now and then.")
            }
        }
    }

    fun backUpNow(quiet: Boolean = false) {
        val s = saved ?: return
        val uri = s.prefs.backupUri ?: return
        val keys = BackupKeys(s.prefs.backupHeader ?: return, Base64.getDecoder().decode(s.prefs.backupKey ?: return))
        background.launch(disk) {
            try {
                write(Uri.parse(uri), Backup.seal(s.data, keys))
                withContext(Dispatchers.Main) {
                    // Changes made while this was writing still count as pending.
                    val unchanged = saved?.data == s.data
                    prefs { it.copy(lastBackup = System.currentTimeMillis(), backupPending = !unchanged) }
                    if (!quiet) message.value = tr("Backup updated")
                }
            } catch (e: Exception) {
                message.value = tr("Couldn't update your backup. If the file was moved or deleted, set up backup again in Settings.")
            }
        }
    }

    fun backUpIfPending() { if (saved?.prefs?.backupPending == true) backUpNow(quiet = true) }

    fun forgetBackup() = prefs { it.copy(backupHeader = null, backupKey = null, backupUri = null, lastBackup = 0, backupPending = false) }

    fun restore(uri: Uri, secret: String, done: () -> Unit) = slow {
        val bytes = app.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: throw BadBackup(tr("Couldn't open that file"))
        val data = Backup.open(bytes, secret);
        {
            val prefs = saved?.prefs ?: Prefs()
            commit(Saved(data, prefs.copy(onboarded = true, backupPending = prefs.backupUri != null)))
            message.value = tr("Backup restored")
            done()
        }
    }

    // Readable copies. The screens warn that these aren't encrypted.

    fun saveCsv(uri: Uri) = saveCopy(uri, tr("Spreadsheet saved")) { ("\uFEFF" + Csv.export(it)).toByteArray() }

    fun savePdf(uri: Uri, today: LocalDate, parts: Set<Summary.Part> = Summary.usual) = saveCopy(uri, tr("Summary saved")) { data ->
        java.io.ByteArrayOutputStream().also { Pdf.write(Summary.build(data, today, parts), today, it) }.toByteArray()
    }

    /** A health page to print or pass on. It holds nothing about the person. */
    fun saveLeaflet(uri: Uri, a: Article) = slow {
        val bytes = java.io.ByteArrayOutputStream().also { Pdf.leaflet(app, a, it) }.toByteArray()
        write(uri, bytes); { message.value = tr("Leaflet saved") }
    }

    private fun saveCopy(uri: Uri, done: String, make: (OryviData) -> ByteArray) {
        val data = saved?.data ?: return
        slow { write(uri, make(data)); { message.value = done } }
    }

    // Health Connect

    val health = Health(app)
    /** What Android allows right now. Null until it's been asked. */
    val healthAllowed = MutableStateFlow<Set<String>?>(null)

    /** Brings in the last month. Android keeps no more than that for apps, so older days stay here once read. */
    fun readHealth() {
        if (saved?.prefs?.health != true) return
        viewModelScope.launch {
            try {
                if (!health.available) return@launch
                val allowed = health.granted(); healthAllowed.value = allowed
                if (allowed.none { it in Health.body }) return@launch
                val today = LocalDate.now()
                val r = withContext(Dispatchers.IO) { health.read(today.minusDays(29), today) }
                val before = saved?.data ?: return@launch
                // What someone typed in themselves always wins.
                var logs = before.logs
                for (d in r.temperatures.keys + r.tests.keys) {
                    val l = logs[d] ?: DayLog()
                    val next = l.copy(temperature = l.temperature ?: r.temperatures[d], ovulationTest = l.ovulationTest ?: r.tests[d])
                    if (next != l) logs = logs + (d to next)
                }
                val body = before.body + r.body
                if (logs != before.logs || body != before.body) edit { it.copy(logs = logs, body = body) }
            } catch (e: Exception) {
                // Health Connect may be updating or switched off. The next start tries again.
            }
        }
    }

    fun connectHealth(allowed: Set<String>) {
        healthAllowed.value = allowed
        if (allowed.none { it in Health.body }) { message.value = "Nothing was allowed, so nothing is read."; return }
        prefs { it.copy(health = true) }; readHealth()
    }

    /** Stops reading and removes what was read, except temperatures and tests, which are part of the log. */
    fun disconnectHealth() {
        prefs { it.copy(health = false) }; edit { it.copy(body = emptyMap()) }; healthAllowed.value = null
        viewModelScope.launch { try { health.disconnect() } catch (e: Exception) { /* Can also be done in Android's settings. */ } }
    }

    fun findPeriodsInHealth(today: LocalDate) {
        viewModelScope.launch {
            try {
                val f = withContext(Dispatchers.IO) { health.periods(today) }
                if (f.periods.isEmpty()) message.value = "Health Connect has no periods that Oryvi can read." else found.value = f
            } catch (e: Exception) { message.value = "Couldn't read from Health Connect. Try again in a moment." }
        }
    }

    /** History read from another app or a spreadsheet, waiting for the person to check it. */
    val found = MutableStateFlow<History.Found?>(null)

    fun readHistory(uri: Uri, today: LocalDate) = slow {
        val bytes = app.contentResolver.openInputStream(uri)?.use { file ->
            // Stops early instead of loading a huge file into memory.
            val out = java.io.ByteArrayOutputStream(); val part = ByteArray(64 * 1024)
            while (true) { val n = file.read(part); if (n < 0) break; out.write(part, 0, n); if (out.size() > MOST) throw BadBackup(tr("That file is too big to be a period history")) }
            out.toByteArray()
        } ?: throw BadBackup(tr("Couldn't open that file"))
        if (History.locked(bytes)) throw BadBackup(tr("This zip has a password. Open it first, then choose the file inside."))
        look { History.read(bytes, today) }
    }
    fun readHistory(text: String, today: LocalDate) = slow { look { History.read(text, today) } }

    private fun look(read: () -> History.Found): () -> Unit {
        val r = try { read() } catch (e: IllegalArgumentException) { throw BadBackup(tr("Couldn't find any period dates in that. Try pasting just the first day of each period.")) }
        return { found.value = r }
    }

    /** Days already logged here win. */
    fun addHistory() {
        val r = found.value ?: return; found.value = null
        val before = saved?.data?.logs.orEmpty()
        edit { it.copy(logs = r.logs + it.logs) }
        val added = r.logs.keys.count { it !in before }
        message.value = if (added == 1) tr("Added 1 day.") else tr("Added {0} days.", added)
    }

    private fun write(uri: Uri, bytes: ByteArray) {
        val out = app.contentResolver.openOutputStream(uri, "wt") ?: throw BadBackup(tr("Couldn't write to that location"))
        out.use { it.write(bytes) }
    }

    /** Runs [work] off the main thread, then the block it returns on the main thread. */
    private fun slow(work: () -> (() -> Unit)) {
        if (working.value) return
        working.value = true
        viewModelScope.launch {
            try {
                val after = withContext(disk) { work() }
                after()
            } catch (e: WrongSecret) { message.value = e.message
            } catch (e: BadBackup) { message.value = e.message
            } catch (e: Exception) { message.value = tr("Couldn't use that file. Check that it still exists, then try again.")
            } finally { working.value = false }
        }
    }

    private companion object {
        const val MOST = 20_000_000
        /** One lane, so saves always land in order. */
        val disk = Dispatchers.IO.limitedParallelism(1)
        val background = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}
