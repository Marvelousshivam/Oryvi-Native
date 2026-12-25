package space.oryvi.app

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.DarkMode
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import space.oryvi.app.ui.OryviApp
import space.oryvi.app.ui.long
import space.oryvi.core.*
import java.io.File
import java.time.LocalDate

/** Walks through the real app on a real phone and saves a picture of every state in docs/design.md. */
@RunWith(AndroidJUnit4::class)
class AppTest {
    @get:Rule val ui = createEmptyComposeRule()
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val today: LocalDate = LocalDate.now()
    private var scenario: ActivityScenario<MainActivity>? = null

    @Before fun clean() = Store(context).wipe()
    @After fun close() { scenario?.close() }

    private fun open(data: OryviData? = null, prefs: Prefs = Prefs(onboarded = true)) {
        if (data != null) Store(context).save(Saved(data, prefs))
        scenario = ActivityScenario.launch(MainActivity::class.java)
        ui.waitForIdle()
    }
    private fun see(text: String) {
        ui.waitUntil(8_000) { ui.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }
    }
    private fun tap(text: String) {
        see(text)
        val node = ui.onAllNodesWithText(text).onFirst()
        try { node.performScrollTo() } catch (_: AssertionError) { /* Not inside a scrolling area, so already in view. */ }
        press(node)
    }
    /** Presses the thing itself, not a spot on the screen: after a scroll, that spot can be under the floating pill. */
    private fun press(node: SemanticsNodeInteraction) { node.performSemanticsAction(SemanticsActions.OnClick); ui.waitForIdle() }
    private fun plus(l: Language = Language.English) { ui.onNode(hasContentDescription("Log a day").or(hasContentDescription(l.words["Log a day"] ?: "Log a day"))).performClick(); ui.waitForIdle() }
    /** Tabs that aren't open show only an icon, named for screen readers. */
    private fun tab(name: String) {
        ui.onNode(hasContentDescription(name).or(hasText(name)).and(isSelectable())).performClick(); ui.waitForIdle()
    }
    /** Settings is a pond with a pad for each topic. */
    private fun pad(topic: String) { tab("Settings"); tap(topic); ui.waitUntil(5_000) { ui.onAllNodes(hasContentDescription("Back")).fetchSemanticsNodes().isNotEmpty() } }
    private fun back() { press(ui.onNode(hasContentDescription("Back"))) }
    private fun picture(name: String) {
        ui.waitForIdle(); Thread.sleep(700)
        val dir = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir") ?: return
        val shot = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        File(dir, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
    /** Six steady months, ending [daysAgo] days after the last period began. */
    private fun history(daysAgo: Long, settings: CycleSettings = CycleSettings(), gaps: List<Int> = listOf(28, 29, 27, 28, 28)): OryviData {
        var d = OryviData(settings = settings); var start = today.minusDays(daysAgo)
        for (g in listOf(0) + gaps) {
            start = start.minusDays(g.toLong())
            for (i in 0L..4L) if (!start.plusDays(i).isAfter(today)) d = d.withLog(start.plusDays(i), DayLog(if (i == 1L) Flow.Heavy else Flow.Medium, setOf("Cramps")))
        }
        return d
    }

    @Test fun setupFromStartToFinish() {
        open()
        see("Your cycle, kept on this phone"); picture("setup-1-welcome"); tap("Get started")
        val day = maxOf(today.withDayOfMonth(1), today.minusDays(9))
        ui.onNode(hasContentDescription(day.long(), substring = true)).performScrollTo().performClick()
        picture("setup-2-dates"); tap("Next")
        picture("setup-3-usual")
        ui.onNodeWithText("Varies a bit").performScrollTo().performClick(); tap("Next")
        tap("Hormonal birth control"); picture("setup-4-right-now"); tap("None of these"); tap("Next")
        tap("25 to 34"); picture("setup-5-age"); tap("Next")
        tap("PMOS (also called PCOS)"); picture("setup-5b-conditions"); tap("PMOS (also called PCOS)"); tap("Skip")
        tap("Avoid pregnancy"); picture("setup-6-goal"); tap("Know when my period is coming"); tap("Next")
        tap("Cramps"); tap("Fatigue"); picture("setup-7-track"); tap("Next")
        picture("setup-8-private"); tap("Next")
        see("Here's what we know so far"); ui.onNode(hasSetTextAction()).performScrollTo().performTextInput("Asha"); picture("setup-9-ready"); tap("Open Oryvi"); see(", Asha")
        see("Day ${day.until(today).days + 1}"); picture("home-first")
        assertEquals(setOf(day), Store(context).load().data.settings.knownStarts)
    }
    @Test fun setupCanBeSkippedEntirely() {
        open(); tap("Get started")
        repeat(8) { if (ui.onAllNodesWithText("Skip").fetchSemanticsNodes().isNotEmpty()) tap("Skip") else tap("Next") }
        tap("Open Oryvi"); see("Ready when you are"); picture("home-empty")
    }
    @Test fun under18NeverSeesPregnancyGoals() {
        open(); tap("Get started"); tap("Skip"); tap("Skip"); tap("Next"); tap("Under 18"); tap("Next"); tap("Skip")
        see("Understand my patterns")
        assertTrue(ui.onAllNodesWithText("Get pregnant").fetchSemanticsNodes().isEmpty())
        assertTrue(ui.onAllNodesWithText("Avoid pregnancy").fetchSemanticsNodes().isEmpty())
    }
    @Test fun homeDuringPeriod() { open(history(2)); see("Day 3"); see("Period"); picture("home-period") }
    @Test fun homeAroundOvulation() { open(history(14)); see("Next period likely"); see("Possible fertile days"); picture("home-ovulation") }
    @Test fun homeAnyDay() { open(history(28)); see("could start any day"); see("My period started"); picture("home-any-day") }
    @Test fun homeLate() { open(history(38)); see("later than usual"); see("can all delay a period"); picture("home-late") }
    @Test fun homeLongSilence() { open(history(100)); see("Have you had a period since"); picture("home-silence") }
    @Test fun homeOnBirthControl() {
        open(history(14, CycleSettings(situation = Situation.HormonalContraception))); see("Between bleeds"); see("Next bleed likely")
        assertTrue(ui.onAllNodesWithText("fertile", substring = true).fetchSemanticsNodes().isEmpty()); picture("home-birth-control")
    }
    @Test fun homePausedAndResumed() {
        open(history(14, CycleSettings(situation = Situation.Pregnant))); see("Predictions are paused"); picture("home-paused")
        tap("Turn predictions back on"); see("Next period likely")
    }
    @Test fun homeIrregular() {
        open(history(10, CycleSettings(regularity = Regularity.Varies), listOf(24, 41, 30, 47, 27))); see("wide range"); picture("home-irregular")
    }
    @Test fun homePlain() { open(history(14), Prefs(onboarded = true, plainHome = true)); see("Day 15"); picture("home-plain") }

    @Test fun homeWithPmosAndKit() {
        val s = CycleSettings(age = AgeBand.From25, conditions = setOf(Condition.Pmos), kit = Kit(setOf("Pads", "Tampons", "Pain relief")), medicines = listOf(Medicine("Iron", 540)))
        open(history(27, s, listOf(38, 52, 31, 44, 36))); see("Ready for your period?"); picture("home-pmos")
        press(ui.onNodeWithText("Pads").performScrollTo()); press(ui.onNodeWithText("Iron").performScrollTo())
        ui.waitUntil(5_000) { Store(context).load().data.let { "Pads" in it.settings.kit.ready && it.logs[today]?.taken == setOf("Iron") } }
        ui.onNode(hasText("PMOS, also called PCOS")).performScrollTo(); picture("home-pmos-end"); tap("PMOS, also called PCOS"); see("What it is"); picture("learn-pmos")
        ui.onNode(hasText("Talk to a doctor if")).performScrollTo(); picture("learn-pmos-end")
    }
    /** A test read positive the day before ovulation. The range should count from it and say so. */
    @Test fun homeAfterAnOvulationTest() {
        open(history(18, CycleSettings(signs = true)).withLog(today.minusDays(6), DayLog(ovulationTest = true)))
        see("Your ovulation test puts ovulation around"); picture("home-ovulation-test")
    }
    @Test fun temperatureAndTestInTheLog() {
        open(history(12, CycleSettings(signs = true))); plus(); see("Flow")
        val field = ui.onNode(hasSetTextAction().and(hasText("Waking temperature", substring = true))); field.performScrollTo().performTextInput("365"); see("Enter a body temperature")
        ui.onNodeWithText("Save").assertIsNotEnabled(); picture("log-signs-wrong")
        field.performTextReplacement("97.7"); ui.onNodeWithText("Positive").performScrollTo().performClick(); picture("log-signs"); tap("Save"); see("Positive ovulation test")
        ui.waitUntil(5_000) { Store(context).load().data.logs[today] == DayLog(temperature = 36.5, ovulationTest = true) }
    }
    @Test fun signsAndHealthData() {
        var d = history(18, CycleSettings(signs = true, conditions = setOf(Condition.Pmos)))
        val from = today.minusDays(158); val r = java.util.Random(5)
        d = d.copy(body = (0L..157L).associate { i -> from.plusDays(i).let { day -> day to Body(7000 + r.nextInt(3000), 400 + r.nextInt(80), 58 + (if (i % 28 in 14..27) 3 else 0) + r.nextInt(3), (if (i % 28 in 14..27) .25 else -.1) + r.nextInt(5) / 100.0) } })
        open(d); tab("Patterns"); ui.onNode(hasText("Your body through the cycle")).performScrollTo(); see("Resting heart rate"); picture("patterns-body")
        pad("Body signs"); ui.onNode(hasText("Find past periods in Health Connect").or(hasText("Health Connect isn't", substring = true))).performScrollTo(); picture("settings-health")
        if (ui.onAllNodesWithText("Read from Health Connect").fetchSemanticsNodes().isNotEmpty()) { tap("Read from Health Connect"); see("Android asks next"); picture("settings-health-why"); tap("Cancel") }
    }
    @Test fun markAWholePeriodInOneTap() {
        open(history(12)); tab("Calendar"); tap("Mark period days"); picture("calendar-marking")
        // Far enough back to be on its own, whatever month is showing.
        ui.onNode(hasContentDescription("Previous month")).performClick(); ui.waitForIdle(); ui.onNode(hasContentDescription("Previous month")).performClick(); ui.waitForIdle()
        val before = Store(context).load().data.let { PeriodDays.marked(it) }
        val first = today.minusMonths(2).withDayOfMonth(1); val free = (0L..27L).map { first.plusDays(it) }.first { d -> (-6L..6L).none { d.plusDays(it) in before } }
        ui.onNode(hasContentDescription(free.long(), substring = true)).performScrollTo().performClick(); picture("calendar-marked"); tap("Save")
        ui.waitUntil(5_000) { PeriodDays.marked(Store(context).load().data) == before + (0L..4L).map { free.plusDays(it) } }
    }
    /** A year of steady logging: everything the home screen can say from someone's own numbers. */
    @Test fun homeKnowsYou() {
        var d = history(25, gaps = listOf(28, 29, 27, 28, 30, 28, 27, 28)); val starts = CycleEngine.pastCycles(d, today).map { it.start.plusDays(it.length.toLong()) }
        for (s in starts) for (b in 2L..4L) d = d.withLog(s.minusDays(b), DayLog(symptoms = setOf("Headache"), mood = "Tired"))
        open(d, Prefs(onboarded = true, name = "Asha", dayChances = true)); see(", Asha"); see("in 100"); picture("home-numbers")
        tap("Tired"); see("came around this time"); picture("home-reply"); ui.onNodeWithText("Around now, for you").performScrollTo(); picture("home-usual")
        tab("Patterns"); see("days in a usual cycle"); picture("patterns-numbers"); ui.onNodeWithText("How Oryvi has done").performScrollTo(); picture("patterns-guesses")
        plus(); see("Flow"); picture("log-faces")
    }
    @Test fun dischargeSexAndDrive() {
        open(history(12, CycleSettings(logDischarge = true, logSex = true))); plus(); see("Flow")
        ui.onNodeWithText("Clear and stretchy").performScrollTo().performClick(); ui.onNodeWithText("Protected").performScrollTo().performClick(); ui.onNodeWithText("High").performScrollTo().performClick(); picture("log-more"); tap("Save"); see("Discharge added")
        ui.waitUntil(5_000) { Store(context).load().data.logs[today] == DayLog(discharge = Discharge.Stretchy, sex = Sex.Protected, drive = Drive.High) }
        // Under 18, the questions about sex are never there, even if an old setting says so.
        scenario?.close(); open(history(12, CycleSettings(age = AgeBand.Under18, logSex = true))); plus(); see("Flow"); assertTrue(ui.onAllNodesWithText("Sex drive").fetchSemanticsNodes().isEmpty())
    }
    @Test fun moodsAndBirthControl() {
        var d = history(20, CycleSettings(birthControl = BirthControl(Method.Ring, today.minusDays(21))))
        for (i in 0L..150L) d = today.minusDays(i).let { day -> d.withLog(day, d.draft(day).copy(mood = listOf("Calm", "Happy", "Tired", "Irritable")[((i / 7) % 4).toInt()])) }
        open(d); see("Today: take the ring out"); picture("home-ring"); tab("Patterns"); ui.onNode(hasText("From your last 6 cycles", substring = true)).performScrollTo(); ui.onNode(hasText("Learn more")).performScrollTo(); picture("patterns-moods")
        pad("Medicine and kit"); tap("Patch, ring or other birth control"); see("3 weeks on"); picture("settings-birth-control"); tap("Injection"); tap("Choose a date"); picture("settings-date")
    }
    @Test fun whyHealthData() {
        ActivityScenario.launch(HealthWhyActivity::class.java).use { see("Why Oryvi asks for health data"); picture("health-why") }
    }
    @Test fun healthPagesOpenAndClose() {
        open(history(12)); tab("Patterns"); tap("Open health pages"); see("so nobody can tell what you read"); picture("learn-list")
        for (a in Learn.articles) { tap(a.title); see("Talk to a doctor if"); if (a.id in setOf("pmdd", "products")) picture("learn-${a.id}"); ui.onNode(hasContentDescription("Back")).performClick(); ui.waitForIdle() }
        ui.onNode(hasContentDescription("Back")).performClick(); see("Your patterns")
    }
    @Test fun hindi() {
        open(); tap("हिन्दी"); see("आपका चक्र"); picture("hindi-welcome"); scenario?.close()
        val s = CycleSettings(age = AgeBand.From25, conditions = setOf(Condition.Pmos), kit = Kit(setOf("Pads")), medicines = listOf(Medicine("Iron", 540)), tracked = setOf("Headache", "Fatigue"))
        open(history(27, s, listOf(38, 52, 31, 44, 36)), Prefs(onboarded = true, language = Language.Hindi))
        for (name in listOf("आज", "कैलेंडर", "पैटर्न", "सेटिंग्स")) { tab(name); picture("hindi-${tabs(name)}") }
        tap(Language.Hindi.words.getValue("Body signs"))
        ui.onNode(hasText("Health Connect में पुराने पीरियड खोजें").or(hasText("इस फ़ोन पर Health Connect", substring = true))).performScrollTo(); picture("hindi-health")
        plus(Language.Hindi); see("बहाव"); picture("hindi-log"); tap("सेव करें"); tab("पैटर्न"); tap("सेहत के पेज खोलें"); picture("hindi-learn"); tap("PMOS, जिसे PCOS भी कहते हैं"); see("यह क्या है"); picture("hindi-pmos")
    }
    /** The other languages: every tab, the log sheet, a health page and the leaflet made from it. */
    @Test fun moreLanguages() {
        for (l in Language.entries - Language.English - Language.Hindi) {
            fun w(en: String) = l.words.getValue(en)
            open(history(25, CycleSettings(tracked = setOf("Headache")), listOf(28, 29, 41, 28, 28)), Prefs(onboarded = true, language = l))
            for (name in listOf("Today", "Calendar", "Patterns", "Settings")) { tab(w(name)); picture("${l.code}-${name.lowercase()}") }
            plus(l); see(w("Flow")); picture("${l.code}-log"); tap(w("Save")); tab(w("Patterns")); tap(w("Open health pages")); picture("${l.code}-pages"); tap(w("Easing period cramps")); see(w("Why it hurts")); picture("${l.code}-cramps")
            scenario?.close()
        }
    }
    @Test fun leafletInEveryLanguage() {
        val dir = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")
        val pages = StringBuilder()
        for (l in Language.entries) {
            Words.use(Prefs(language = l)); val pdf = File(context.cacheDir, "leaflet.pdf")
            for (a in Learn.articles) {
                pdf.outputStream().use { Pdf.leaflet(context, a, it) }
                android.graphics.pdf.PdfRenderer(android.os.ParcelFileDescriptor.open(pdf, android.os.ParcelFileDescriptor.MODE_READ_ONLY)).use { r -> pages.append("${l.code} ${a.id} ${r.pageCount}\n"); assertTrue("${l.code} ${a.id}", r.pageCount <= 2) }
            }
            pdf.outputStream().use { Pdf.leaflet(context, Learn["cramps"]!!, it) }
            android.graphics.pdf.PdfRenderer(android.os.ParcelFileDescriptor.open(pdf, android.os.ParcelFileDescriptor.MODE_READ_ONLY)).use { r -> r.openPage(0).use { p ->
                val b = Bitmap.createBitmap(p.width * 2, p.height * 2, Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.WHITE) }
                p.render(b, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY); if (dir != null) File(dir, "leaflet-${l.code}.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
            } }
        }
        Words.use(Prefs()); if (dir != null) File(dir, "leaflet-pages.txt").writeText(pages.toString())
    }
    @Test fun hindiInBigText() {
        open(history(38), Prefs(onboarded = true, language = Language.Hindi))
        for (name in listOf("आज", "कैलेंडर", "पैटर्न", "सेटिंग्स")) {
            scenario?.onActivity { a ->
                val model = ViewModelProvider(a)[OryviModel::class.java]
                a.setContent { DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(2f)) { OryviApp(model, true, {}, { false }) } }
            }
            tab(name); picture("hindi-big-${tabs(name)}")
        }
    }
    private fun tabs(name: String) = mapOf("आज" to "today", "कैलेंडर" to "calendar", "पैटर्न" to "patterns", "सेटिंग्स" to "settings").getValue(name)
    @Test fun historyFromAnotherApp() {
        open(OryviData()); pad("Privacy and backup"); tap("Bring your history from Clue, Flo or drip")
        ui.onNode(hasSetTextAction().and(hasText("Dates"))).performTextInput(listOf(12L, 40L, 69L, 97L).joinToString("\n") { today.minusDays(it).toString() }); picture("import-paste")
        tap("Check dates"); see("Found 4 periods"); picture("import-check"); tap("Add them")
        ui.waitUntil(5_000) { Store(context).load().data.logs.size == 4 }; tab("Today"); see("Day 13")
    }
    @Test fun careSettings() {
        open(history(26, CycleSettings(medicines = listOf(Medicine("Iron", 540))))); pad("Medicine and kit"); picture("settings-care")
        tap("Add a medicine"); picture("settings-medicine"); tap("Cancel"); tap("Period kit"); tap("Pads"); picture("settings-kit"); tap("Done")
        ui.waitUntil(5_000) { Store(context).load().data.settings.kit.items == setOf("Pads") }
    }
    @Test fun aLoggedDaySurvivesARestart() {
        open(history(12, CycleSettings(tracked = setOf("Headache")))); plus(); see("Flow")
        ui.onAllNodesWithText("Headache").onLast().performScrollTo().performClick(); ui.onAllNodesWithText("Calm").onLast().performScrollTo().performClick()
        picture("log-sheet"); tap("Save"); see("Edit")
        ui.waitUntil(5_000) { Store(context).load().data.logs[today] == DayLog(symptoms = setOf("Headache"), mood = "Calm") }
        scenario?.close(); open(); see("Edit")
        val raw = File(context.noBackupFilesDir, "oryvi.bin").readBytes().toString(Charsets.ISO_8859_1)
        for (word in listOf("Headache", "Calm", "settings")) assertFalse("$word is readable on disk", word in raw)
    }
    @Test fun calendarOpensADay() {
        open(history(12)); tab("Calendar"); picture("calendar")
        ui.onNode(hasContentDescription(today.long(), substring = true)).performScrollTo().performClick()
        see("Log this day"); picture("calendar-day")
    }
    @Test fun patternsAndLeavingACycleOut() {
        open(history(12, gaps = listOf(28, 29, 41, 28, 28))); tab("Patterns"); see("Your year"); see("Cramps"); picture("patterns")
        ui.onNode(hasContentDescription("41 days", substring = true)).performScrollTo(); picture("patterns-year"); press(ui.onNode(hasContentDescription("41 days", substring = true))); picture("patterns-cycle-open")
        tap("Don't count this cycle"); see("Not counted")
        ui.waitUntil(5_000) { Store(context).load().data.settings.excluded.size == 1 }
    }
    /** Saves every widget as the phone draws it, with and without words, by day and by night. */
    @Test fun widgetsDrawAndKeepQuiet() {
        val d = history(12).let { it.withLog(today, it.draft(today).copy(mood = "Calm")) }
        val dir = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")
        for ((name, prefs) in listOf("open" to Prefs(widgetWords = true), "quiet" to Prefs(), "locked" to Prefs(widgetWords = true, lock = true))) for (kind in Kind.entries) {
            val s = Widgets.sight(Saved(d, prefs), today, kind)
            assertEquals(name == "open", s.open); if (name != "open") { assertEquals("", s.line); assertEquals("", s.title); assertNull(s.mood) }
            for (night in listOf(false, true)) {
                val b = Widgets.picture(context, kind, if (kind == Kind.Ring) 150f else if (kind == Kind.Log) 72f else 320f, if (kind == Kind.Pond || kind == Kind.Ring) 155f else if (kind == Kind.Log) 72f else 100f, s, night)
                assertTrue(b.width > 50); if (dir != null) File(dir, "widget-${kind.name.lowercase()}-$name-${if (night) "night" else "day"}.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
        // Nobody logged anything: still a picture, never a crash.
        for (kind in Kind.entries) Widgets.picture(context, kind, 200f, 100f, Widgets.sight(Saved(OryviData(), Prefs(widgetWords = true)), today, kind), false)
    }
    @Test fun aFaceOnTheWidgetOpensTheLog() {
        Store(context).save(Saved(history(12), Prefs(onboarded = true)))
        scenario = ActivityScenario.launch(android.content.Intent(context, MainActivity::class.java).setAction(LogAsk.LOG).putExtra(LogAsk.MOOD, "Tired"))
        see("Flow"); picture("widget-to-log")
        // Nothing is saved until the person says so.
        assertNull(Store(context).load().data.logs[today]?.mood); tap("Save")
        ui.waitUntil(5_000) { Store(context).load().data.logs[today]?.mood == "Tired" }
    }
    @Test fun widgetShelf() { open(history(12)); pad("Look and language"); tap("Home screen widgets"); see("made-up days"); picture("settings-widgets"); see("Show more on widgets") }
    /** A forgotten period makes one cycle look 111 days long. The others must still be readable next to it. */
    @Test fun patternsWithAGap() {
        open(history(14, gaps = listOf(28, 111, 29, 28, 30))); tab("Patterns"); see("Not counted: a period in between"); picture("patterns-gap"); scenario?.close()
        open(history(70, CycleSettings(conditions = setOf(Condition.Pmos)), listOf(64, 48, 82, 55, 71))); tab("Patterns"); see("Your year"); picture("patterns-long")
    }
    @Test fun patternsEmpty() { open(OryviData()); tab("Patterns"); see("Your first full cycle"); picture("patterns-empty") }
    @Test fun oneTapLoggingAndOwnSymptom() {
        open(history(12, CycleSettings(tracked = setOf("Headache", "Fatigue")))); tap("Headache"); see("Edit")
        ui.waitUntil(5_000) { Store(context).load().data.logs[today]?.symptoms == setOf("Headache") }
        picture("home-quick-log"); plus(); tap("Add your own")
        ui.onNode(hasSetTextAction().and(hasText("Name"))).performTextInput("dizzy spells"); tap("Add"); tap("Save")
        ui.waitUntil(5_000) { Store(context).load().data.let { it.logs[today]?.symptoms == setOf("Headache", "Dizzy spells") && "Dizzy spells" in it.settings.customSymptoms } }
    }
    @Test fun spreadsheetAndSummaryFiles() {
        val data = history(12); open(data); lateinit var model: OryviModel
        scenario?.onActivity { model = ViewModelProvider(it)[OryviModel::class.java] }
        val csv = File(context.cacheDir, "logs.csv"); val pdf = File(context.cacheDir, "summary.pdf")
        scenario?.onActivity { model.saveCsv(Uri.fromFile(csv)) }; ui.waitUntil(8_000) { csv.length() > 0 && !model.working.value }
        scenario?.onActivity { model.savePdf(Uri.fromFile(pdf), today) }; ui.waitUntil(8_000) { pdf.length() > 0 && !model.working.value }
        android.graphics.pdf.PdfRenderer(android.os.ParcelFileDescriptor.open(pdf, android.os.ParcelFileDescriptor.MODE_READ_ONLY)).use { r ->
            r.openPage(0).use { p ->
                val b = Bitmap.createBitmap(p.width * 2, p.height * 2, Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.WHITE) }
                p.render(b, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")?.let { d -> File(d, "summary-pdf.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
            }
        }
        scenario?.close(); open(OryviData()); scenario?.onActivity { model = ViewModelProvider(it)[OryviModel::class.java]; model.readHistory(Uri.fromFile(csv), today) }
        ui.waitUntil(8_000) { model.found.value != null }; scenario?.onActivity { model.addHistory() }
        ui.waitUntil(8_000) { Store(context).load().data.logs == data.logs }
    }
    @Test fun settingsScreens() {
        open(history(12, CycleSettings(typicalCycle = 28, typicalPeriod = 5, regularity = Regularity.Regular, age = AgeBand.From25)), Prefs(onboarded = true, periodReminder = true, dailyReminder = true)); tab("Settings"); picture("settings-top"); tap("Your cycle"); picture("settings-cycle")
        tap("Right now"); see("Does any of this apply"); picture("settings-right-now"); tap("Done")
        back(); pad("Privacy and backup"); picture("settings-safe"); ui.onNode(hasText("Delete everything")).performScrollTo(); picture("settings-bottom")
        back(); pad("Look and language"); picture("settings-look"); tap("What Oryvi calls you"); picture("settings-name"); tap("Done"); back()
        for (topic in listOf("Reminders", "Medicine and kit", "Body signs")) { pad(topic); back(); see("Privacy and backup") }
    }
    @Test fun bigText() {
        open(history(38))
        for ((name, tabName) in listOf("big-home" to "Today", "big-calendar" to "Calendar", "big-patterns" to "Patterns", "big-settings" to "Settings")) {
            scenario?.onActivity { a ->
                val model = ViewModelProvider(a)[OryviModel::class.java]
                a.setContent { DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(2f)) { OryviApp(model, true, {}, { false }) } }
            }
            tab(tabName); picture(name)
        }
    }
    @Test fun darkMode() {
        val gaps = listOf(28, 29, 41, 28, 28)
        open(history(13, CycleSettings(tracked = setOf("Headache", "Fatigue"), goal = Goal.Conceive), gaps))
        scenario?.onActivity { a ->
            val model = ViewModelProvider(a)[OryviModel::class.java]
            a.setContent { DeviceConfigurationOverride(DeviceConfigurationOverride.DarkMode(true)) { OryviApp(model, true, {}, { false }) } }
        }
        for (name in listOf("Today", "Calendar", "Patterns", "Settings")) { tab(name); picture("dark-${name.lowercase()}") }
        plus(); see("Flow"); picture("dark-log")
    }
    @Test fun onItsSide() {
        open(history(13, CycleSettings(tracked = setOf("Headache", "Fatigue")), listOf(28, 29, 41, 28, 28)))
        scenario?.onActivity { it.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
        ui.waitUntil(8_000) { var w = false; scenario?.onActivity { a -> w = a.resources.configuration.screenWidthDp > a.resources.configuration.screenHeightDp }; w }
        for (name in listOf("Today", "Calendar", "Patterns", "Settings")) { tab(name); picture("side-${name.lowercase()}") }
        plus(); see("Flow"); picture("side-log")
        scenario?.onActivity { it.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
    }
    /** Two messy years: every kind of log, notes, custom symptoms, a missed period and a cycle left out. */
    private fun twoYears(): OryviData {
        val r = java.util.Random(4); var d = OryviData(settings = CycleSettings(age = AgeBand.From25, tracked = setOf("Cramps", "Headache", "Dizzy spells"), customSymptoms = setOf("Dizzy spells"), goal = Goal.Patterns))
        var start = today.minusDays(740)
        while (!start.isAfter(today)) {
            val length = (29 + r.nextGaussian() * 2.5).toInt()
            if (r.nextInt(14) != 0) for (i in 0L..(3L + r.nextInt(3))) d = d.withLog(start.plusDays(i), DayLog(if (i in 1L..2L) Flow.Heavy else Flow.Light, if (i < 2) setOf("Cramps", "Fatigue") else emptySet(), "Tired"))
            for (i in 6L until length) if (r.nextInt(3) == 0) d = d.withLog(start.plusDays(i), DayLog(symptoms = if (length - i < 5) setOf("Headache") else setOf(SYMPTOMS[r.nextInt(14)]), mood = MOODS[r.nextInt(8)], note = if (r.nextInt(4) == 0) "A longer note about how the day went, with some detail in it." else ""))
            start = start.plusDays(length.toLong())
        }
        return d.copy(logs = d.logs.filterKeys { !it.isAfter(today) })
    }
    /** Everything that will be sent is on the screen first. Stops before the share sheet and the browser. */
    @Test fun sendFeedback() {
        fun shown(t: String) = ui.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty()
        open(history(12)); tab("Settings"); ui.onNodeWithText("Check for updates").performScrollTo(); picture("settings-help"); press(ui.onNode(hasText("Send feedback").and(hasClickAction())).performScrollTo())
        see("Sent with your message: Oryvi ${BuildConfig.VERSION_NAME}"); assertFalse(shown(android.os.Build.MODEL)); ui.onNodeWithText("Send").assertIsNotEnabled()
        ui.onNode(hasSetTextAction()).performTextInput("The chart is blank"); ui.onNodeWithText("Send").assertIsEnabled(); Thread.sleep(1500); picture("help-typing")
        press(ui.onNode(hasText("Add my phone model")).performScrollTo()); see(android.os.Build.MODEL); picture("help-phone"); tap("Cancel")
        see("Check for updates")
    }
    /** Someone moving from another app shouldn't have to find the import by themselves. */
    @Test fun historyDuringSetup() {
        open(); tap("Get started"); ui.onNode(hasText("Bring your history from Clue, Flo or drip")).performScrollTo(); picture("setup-bring"); tap("Bring your history from Clue, Flo or drip")
        ui.onNode(hasSetTextAction().and(hasText("Dates"))).performTextInput(listOf(12L, 40L, 69L, 97L).joinToString("\n") { today.minusDays(it).toString() })
        tap("Check dates"); see("Found 4 periods"); tap("Add them"); ui.waitUntil(5_000) { Store(context).load().data.logs.size == 4 }; picture("setup-brought")
        repeat(8) { if (ui.onAllNodesWithText("Skip").fetchSemanticsNodes().isNotEmpty()) tap("Skip") else tap("Next") }
        see("Here's what we know so far"); tap("Open Oryvi"); see("Day 13"); assertEquals(4, Store(context).load().data.logs.size)
    }
    @Test fun chooseHowLongBefore() {
        open(history(12), Prefs(onboarded = true, periodReminder = true)); pad("Reminders"); see("The day before it could start")
        press(ui.onNode(hasContentDescription("3 days")))
        see("3 days before it could start"); ui.waitUntil(5_000) { Store(context).load().prefs.periodAhead == 3 }; picture("settings-ahead")
    }
    /** The answer comes first. The chart opens with one tap, and is still open next time. */
    @Test fun chancesAreOneTapDeeper() {
        fun shown(t: String) = ui.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty()
        open(history(12)); see("See the chance for each day"); assertFalse(shown("in 100 chance")); picture("home-closed")
        tap("See the chance for each day"); see("in 100 chance"); picture("home-chances"); ui.waitUntil(5_000) { Store(context).load().prefs.dayChances }
        scenario?.close(); open(history(12), Prefs(onboarded = true, dayChances = true)); see("in 100 chance")
        tap("Hide the chance for each day"); ui.waitUntil(5_000) { !shown("in 100 chance") && !Store(context).load().prefs.dayChances }
    }
    /** Nobody whose cycles vary should read that they're late. */
    @Test fun neverCalledLateWhenCyclesVary() {
        val said = listOf("later than usual", "Expected around", "Your usual range ended")
        fun shown(t: String) = ui.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty()
        open(history(50, CycleSettings(conditions = setOf(Condition.Pmos)), listOf(38, 45, 33, 41, 36))); see("a longer cycle this time"); see("past your usual range"); for (t in said) assertFalse(t, shown(t)); picture("home-varies")
        scenario?.close(); open(history(40)); see("later than usual")
    }
    @Test fun oneThingAcrossTheCalendar() {
        open(twoYears()); tab("Calendar"); ui.onNode(hasText("Show on the calendar")).performScrollTo()
        ui.onNode(hasText("Cramps").and(hasClickAction())).performScrollTo().performClick(); see("Logged on"); picture("calendar-thing-panel")
        ui.onNode(hasContentDescription("Previous month")).performScrollTo().performClick(); ui.waitForIdle(); picture("calendar-thing")
        assertTrue(ui.onAllNodes(hasContentDescription("Cramps", substring = true)).fetchSemanticsNodes().isNotEmpty())
        ui.onNode(hasText("Cramps").and(hasClickAction())).performScrollTo().performClick(); see("Pick one to see")
    }
    /** Stops before the phone's own share sheet, where a tap could reach a real person. */
    @Test fun tellSomeone() {
        open(history(12)); tab("Calendar"); tap("Tell someone"); see("My next period is likely"); picture("calendar-tell")
        ui.onNode(hasSetTextAction()).performTextReplacement(""); ui.onNodeWithText("Share").assertIsNotEnabled(); tap("Cancel")
        scenario?.close(); open(history(29)); tab("Calendar"); tap("Tell someone"); see("could start any day now"); tap("Cancel")
    }
    /** The switch only shows, because turning it on brings up Android's own question. What it says is checked in UsualTest. */
    @Test fun usualSymptomReminder() {
        open(history(12), Prefs(onboarded = true, usualReminder = true)); pad("Reminders"); ui.onNode(hasText("Remind me before my usual symptoms", substring = true)).performScrollTo().assertIsOn(); picture("settings-usual")
        tap("Remind me before my usual symptoms"); ui.waitUntil(5_000) { !Store(context).load().prefs.usualReminder }
    }
    @Test fun askedHowRegularOnlyAtTheStart() {
        open(history(9, gaps = listOf(29))); ui.onNode(hasText("How regular are you?")).performScrollTo(); picture("home-regular")
        tap("Varies a lot"); ui.waitUntil(5_000) { Store(context).load().data.settings.regularity == Regularity.Varies }
        ui.waitUntil(5_000) { ui.onAllNodesWithText("How regular are you?").fetchSemanticsNodes().isEmpty() }
        scenario?.close(); open(history(9)); see("Day 10"); assertTrue(ui.onAllNodesWithText("How regular are you?").fetchSemanticsNodes().isEmpty())
    }
    @Test fun twoYearsOfData() {
        val d = twoYears(); open(d)
        for (name in listOf("Today", "Calendar", "Patterns")) { tab(name); picture("years-${name.lowercase()}") }
        ui.onNode(hasText("Seeing a doctor?")).performScrollTo(); picture("years-patterns-end")
        val state = CycleEngine.state(d, today)!!; val began = System.nanoTime()
        repeat(20) { CycleEngine.state(d, today); CycleEngine.trackRecord(d, today); Patterns.find(d, today) }
        save("timing.txt", "all the maths for ${d.logs.size} logged days: ${(System.nanoTime() - began) / 20_000_000.0} ms, ${state.completedLengths.size} cycles\n")
    }
    private fun save(name: String, text: String) { InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")?.let { File(it, name).appendText(text) } }

    @Test fun turningThePond() {
        open(history(12)); ui.onNode(hasContentDescription("Swipe to look at other days", substring = true)).performTouchInput { swipeLeft(durationMillis = 300) }
        see("Back to today"); picture("home-turned"); tap("Back to today"); see("Day 13")
    }
    @Test fun backupComesBack() {
        val data = history(12); open(data)
        val file = File(context.cacheDir, "test.oryvi"); lateinit var model: OryviModel
        scenario?.onActivity { model = ViewModelProvider(it)[OryviModel::class.java] }
        var made: NewBackup? = null
        scenario?.onActivity { model.createKeys("four random words here") { b -> made = b } }
        ui.waitUntil(60_000) { made != null }
        scenario?.onActivity { model.startBackup(Uri.fromFile(file), made!!.keys) }
        ui.waitUntil(15_000) { file.length() > 0 && !model.working.value }
        scenario?.onActivity { model.log(today, DayLog(note = "changed later")) }
        var done = false
        scenario?.onActivity { model.restore(Uri.fromFile(file), made!!.recoveryKey) { done = true } }
        ui.waitUntil(60_000) { done }
        ui.waitUntil(5_000) { Store(context).load().data == data }
    }
    @Test fun noInternet() {
        val asked = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty()
        assertFalse(asked.any { it.endsWith(".INTERNET") || it.endsWith(".ACCESS_NETWORK_STATE") })
        assertFalse("Oryvi must never write to Health Connect", asked.any { ".health.WRITE" in it })
    }
}
