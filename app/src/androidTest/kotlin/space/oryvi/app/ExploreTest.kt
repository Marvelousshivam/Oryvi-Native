package space.oryvi.app

import android.Manifest
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.toSize
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import space.oryvi.core.CycleEngine
import space.oryvi.core.Flow
import space.oryvi.core.Language
import space.oryvi.core.Learn
import space.oryvi.core.OryviData
import java.io.File
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.random.Random

/**
 * Taps around the app at random, the way a bored person would, and writes every step to interactions.log.
 * A new seed each run finds new paths; the seed in the log replays an old one.
 */
@RunWith(AndroidJUnit4::class)
class ExploreTest {
    @get:Rule val ui = createEmptyComposeRule()

    /** These leave the app (file picker, system prompts), where a random tap could touch something of yours. */
    private val avoid = listOf("backup", "Lock Oryvi", "Remind me", "Daily check-in", "written it down", "Restore", "spreadsheet", "summary",
        "Share", "leaflet", "Health Connect", "allow", "Choose a file", "medicine", "Remove these reminders", "Say what", "restock", "Remind me to change", "Check for updates", "Send")
    /** The same buttons in every language, since a random tap can switch the language too. */
    private val leaves: Set<String> = Language.entries.flatMap { l -> l.words.filterKeys { en -> avoid.any { it in en } }.values }.toSet() + Learn.articles.flatMap { a -> a.sources.map { it.title } }
    /** This pad only opens a page. What's on that page is still avoided one by one. */
    private val doors = Language.entries.map { it.words["Privacy and backup"] ?: "Privacy and backup" }
    private fun safe(n: String) = doors.any { n.startsWith(it) } || avoid.none { it in n } && leaves.none { it in n }

    private val args = InstrumentationRegistry.getArguments()
    private val seed = args.getString("seed")?.toLongOrNull() ?: System.currentTimeMillis()
    private val today = LocalDate.now()
    /** Women from the study data, when this laptop has it. */
    private val real = args.getString("real").orEmpty().split("-").filter { it.isNotEmpty() }

    /** Four people nobody chose, real ones first, through every tab, with a picture of each. */
    @Test fun differentPeople() {
        val context: Context = ApplicationProvider.getApplicationContext(); val out = args.getString("additionalTestOutputDir")?.let(::File)
        val people = real.take(2).map { People.real(it, seed, today) }.let { r -> r + (r.size until 4).map { People.madeUp(seed + it, today) } }
        for ((n, p) in people.withIndex()) {
            val s = checkNotNull(CycleEngine.state(p.data, today)) { "No prediction for ${p.about}, seed $seed" }
            out?.let { File(it, "people.txt").appendText("seed $seed, person ${n + 1}: ${p.about}. Lengths, newest first: ${s.completedLengths.take(6)}, day ${s.day}, next ${s.nextPeriodRange.start} to ${s.nextPeriodRange.end}\n") }
            Store(context).wipe(); Store(context).save(Saved(p.data, Prefs(onboarded = true)))
            ActivityScenario.launch(MainActivity::class.java).use {
                for (name in listOf("Today", "Calendar", "Patterns")) {
                    val tab = hasContentDescription(name).or(hasText(name)).and(isSelectable())
                    ui.waitUntil(8_000) { ui.onAllNodes(tab).fetchSemanticsNodes().isNotEmpty() }
                    ui.onNode(tab).performClick(); ui.waitForIdle(); Thread.sleep(700)
                    if (out != null) InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()?.let { b ->
                        File(out, "person-${n + 1}-${name.lowercase()}.png").outputStream().use { f -> b.compress(Bitmap.CompressFormat.PNG, 100, f) }
                    }
                }
            }
            check(Store(context).load().data == p.data) { "Looking around changed the record of ${p.about}, seed $seed" }
        }
    }

    /**
     * Lives through real women's cycles in the real app, one period at a time. Each step is the morning a period really began:
     * the app opens knowing only what came before, the period is logged by tapping, and the app has to start a new cycle.
     * The clock can't be changed from here, so the record slides back in time instead.
     */
    @Test fun realLives() {
        val context: Context = ApplicationProvider.getApplicationContext(); val out = args.getString("additionalTestOutputDir")?.let(::File)
        val began = System.nanoTime(); val store = Store(context)
        fun note(line: String) { out?.let { File(it, "real-lives.csv").appendText(line + "\n") } }
        note("seed,woman,cycles known,real length,predicted from,predicted to,inside")
        for ((n, text) in real.withIndex()) {
            val cycles = People.cycles(text).takeLast(13)
            // Setup, then the first period, already a few days old when the second one starts.
            var d = OryviData(settings = People.settings(text)); d = People.bleed(d, today, cycles[0].second, 0)
            for (k in 1 until cycles.size) {
                if (System.nanoTime() - began > 300_000_000_000) return   // Five minutes is enough for one round.
                val length = cycles[k - 1].first; val flow = cycles[k].second
                d = d.copy(logs = d.logs.mapKeys { it.key.minusDays(length.toLong()) })
                d = People.bleed(d, today.minusDays(length.toLong()), cycles[k - 1].second, 1)
                val start = today.minusDays(length.toLong())
                val said = checkNotNull(CycleEngine.state(d, start.plusDays(minOf(7, length - 1).toLong()))).nextPeriodRange
                note("$seed,${n + 1},${k - 1},$length,${start.until(said.start, ChronoUnit.DAYS)},${start.until(said.end, ChronoUnit.DAYS)},${if (today in said) 1 else 0}")
                store.wipe(); store.save(Saved(d, Prefs(onboarded = true)))
                val label = Flow.entries[flow.first().coerceIn(1, 3)].label
                ActivityScenario.launch(MainActivity::class.java).use {
                    val plus = hasContentDescription("Log a day")
                    ui.waitUntil(8_000) { ui.onAllNodes(plus).fetchSemanticsNodes().isNotEmpty() }
                    if (k == cycles.lastIndex) shot(out, "real-${n + 1}-before")
                    ui.onNode(plus).performClick(); ui.waitUntil(8_000) { ui.onAllNodesWithText("Flow").fetchSemanticsNodes().isNotEmpty() }
                    ui.onAllNodesWithText(label).onLast().performClick(); ui.onNodeWithText("Save").performSemanticsAction(SemanticsActions.OnClick)
                    ui.waitUntil(8_000) { store.load().data.logs[today]?.flow?.label == label }
                    ui.waitForIdle(); if (k == cycles.lastIndex) shot(out, "real-${n + 1}-after")
                }
                d = store.load().data
                val s = checkNotNull(CycleEngine.state(d, today))
                check(s.day == 1 && (s.completedLengths.firstOrNull() == length || s.completedLengths.size < k)) { "Woman ${n + 1}, cycle $k: a real length of $length became ${s.completedLengths.firstOrNull()}, day ${s.day}, seed $seed" }
            }
        }
    }
    private fun shot(out: File?, name: String) {
        if (out == null) return
        Thread.sleep(700); InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()?.let { b -> File(out, "$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    }

    @Test fun wander() {
        val steps = args.getString("steps")?.toIntOrNull() ?: 250
        val out = args.getString("additionalTestOutputDir")?.let(::File)
        val log = StringBuilder("seed $seed, $steps steps\n")
        val r = Random(seed)
        val context: Context = ApplicationProvider.getApplicationContext()
        // Android's own question about notifications would cover the app, and nothing here can answer it. The test copy is removed afterwards.
        if (Build.VERSION.SDK_INT >= 33) InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        Store(context).wipe()
        // One time in five a brand new person at the welcome screen, otherwise someone with a history.
        val person = when (r.nextInt(5)) { 0 -> null; 1, 2 -> real.lastOrNull()?.let { People.real(it, seed, today) } ?: People.madeUp(seed + 9, today); else -> People.madeUp(seed + 9, today) }
        if (person != null) Store(context).save(Saved(person.data, Prefs(onboarded = true)))
        log.append("starting as: ${person?.about ?: "someone new"}\n")
        val app = ActivityScenario.launch(MainActivity::class.java)
        var slowest = 0L
        try {
            repeat(steps) { i ->
                ui.waitForIdle()
                val all = ui.onAllNodes(hasClickAction().and(isEnabled())).fetchSemanticsNodes().filter { n -> safe(name(n)) }
                check(all.isNotEmpty()) { "Nothing to tap: a dead end" }
                val node = all[r.nextInt(all.size)]
                val began = System.nanoTime()
                val target = ui.onNode(SemanticsMatcher("node ${node.id}") { it.id == node.id })
                val result = try {
                    if (node.config.getOrNull(SemanticsActions.OnClick) != null) {
                        if (!bring(target)) log.append("      couldn't be scrolled fully into view\n")
                        target.performClick()
                    }
                    ui.waitForIdle(); "ok"
                } catch (e: AssertionError) { "gone before the tap" }   // A closing panel can take its buttons with it.
                val ms = (System.nanoTime() - began) / 1_000_000
                slowest = maxOf(slowest, ms)
                log.append("%4d  %5d ms  %-22s %s\n".format(i + 1, ms, result, name(node)))
                if (r.nextInt(40) == 0) { app.recreate(); log.append("      closed and reopened by the system\n") }
                if (r.nextInt(30) == 0) { app.moveToState(Lifecycle.State.CREATED); app.moveToState(Lifecycle.State.RESUMED); log.append("      sent to the background and back\n") }
                Store(context).load()   // The record must stay readable after every single step.
            }
            log.append("finished without a crash, slowest step $slowest ms\n")
        } catch (e: Throwable) {
            log.append("FAILED: $e\n"); throw e
        } finally {
            if (out != null) {
                File(out, "interactions-$seed.log").writeText(log.toString())
                InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()?.let { b ->
                    File(out, "interactions-$seed.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
                }
            }
            app.close()
        }
    }

    /**
     * Scrolls something into view, and gives up after a few tries. The test library's own performScrollTo keeps trying forever
     * when something can't be shown completely, which held up a whole night.
     */
    private fun bring(target: SemanticsNodeInteraction): Boolean {
        repeat(12) {
            val node = target.fetchSemanticsNode()
            val list = generateSequence(node.parent) { it.parent }.firstOrNull { it.config.getOrNull(SemanticsActions.ScrollBy) != null } ?: return true
            val view = list.boundsInRoot; val at = Rect(node.positionInRoot, node.size.toSize())
            val x = if (list.config.getOrNull(SemanticsProperties.HorizontalScrollAxisRange) != null) distance(at.left - view.left, at.right - view.right) else 0f
            val y = if (list.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) != null) distance(at.top - view.top, at.bottom - view.bottom) else 0f
            if (x == 0f && y == 0f) return true
            ui.runOnUiThread { list.config.getOrNull(SemanticsActions.ScrollBy)?.action?.invoke(x, y) }
            ui.waitForIdle()
        }
        return false
    }
    /** The shorter way to line up either edge, or none when it already fills the view. */
    private fun distance(a: Float, b: Float): Float = if (a > 0f && b > 0f) minOf(a, b) else if (a < 0f && b < 0f) maxOf(a, b) else 0f

    private fun name(n: SemanticsNode): String {
        val c = n.config
        val text = c.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text } ?: n.children.joinToString(" ") { name(it) }.trim()
        return (text.ifEmpty { c.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ") ?: "" }).ifEmpty { "(no name) at ${n.boundsInRoot}" }.take(80)
    }
}
