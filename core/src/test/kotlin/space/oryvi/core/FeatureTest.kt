package space.oryvi.core

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class FeatureTest {
    private val jan1 = LocalDate.of(2026, 1, 1)
    private fun cycles(n: Int, gap: Long = 28, s: CycleSettings = CycleSettings()): OryviData {
        var d = OryviData(settings = s)
        for (c in 0..n) for (i in 0L..3L) d = d.withLog(jan1.plusDays(c * gap + i), DayLog(Flow.Medium))
        return d
    }
    private fun OryviData.symptom(name: String, vararg days: Long) = days.fold(this) { d, x ->
        val at = jan1.plusDays(x); val was = d.logs[at] ?: DayLog(); d.withLog(at, was.copy(symptoms = was.symptoms + name)) }
    private val later = jan1.plusDays(200)

    @Test fun findsASymptomThatComesBefore() {
        val d = cycles(5).symptom("Headache", 25, 53, 82, 108)
        assertEquals(listOf(Pattern("Headache", Moment.WeekBefore, 4, 5)), Patterns.find(d, later))
    }
    @Test fun findsASymptomDuringPeriods() =
        assertEquals(listOf(Pattern("Cramps", Moment.During, 3, 4)), Patterns.find(cycles(4).symptom("Cramps", 0, 28, 57), later))
    @Test fun staysQuietAboutEverydaySymptoms() =
        assertTrue(Patterns.find(cycles(5).symptom("Fatigue", *LongArray(140) { it.toLong() }), later).isEmpty())
    @Test fun staysQuietWithoutEnoughCycles() {
        assertTrue(Patterns.find(cycles(2).symptom("Headache", 25, 53), later).isEmpty())
        assertTrue(Patterns.find(cycles(5).symptom("Headache", 25, 53), later).isEmpty())
    }
    @Test fun randomNoiseRarelyLooksLikeAPattern() {
        var found = 0
        for (seed in 1L..2000) {
            val r = java.util.Random(seed)
            val days = (0L until 168).filter { r.nextInt(18) == 0 }.toLongArray()
            found += Patterns.find(cycles(6).symptom("Nausea", *days), later).size
        }
        println("PATTERN false alarms on random logging: ${found / 20.0}%"); assertTrue("$found", found < 200)
    }
    @Test fun excludedCycleIsNotCounted() {
        fun d(s: CycleSettings): OryviData { var x = OryviData(settings = s); for (g in listOf(0L, 28, 56, 91, 119)) x = x.withLog(jan1.plusDays(g), DayLog(Flow.Light)); return x }
        assertEquals(listOf(28, 35, 28, 28), CycleEngine.state(d(CycleSettings()), jan1.plusDays(120))!!.completedLengths)
        assertEquals(listOf(28, 28, 28), CycleEngine.state(d(CycleSettings(excluded = setOf(jan1.plusDays(56)))), jan1.plusDays(120))!!.completedLengths)
    }
    @Test fun customSymptomsJoinTheList() {
        val s = CycleSettings(customSymptoms = setOf("Dizziness", "Cramps"))
        assertEquals(SYMPTOMS + "Dizziness", s.allSymptoms)
    }
    @Test fun spreadsheetRoundTrip() {
        val logs = mapOf(jan1 to DayLog(Flow.Heavy, setOf("Cramps", "Back pain"), "Tired", "said \"ow\", twice\nनोट"), jan1.plusDays(3) to DayLog(mood = "Calm"))
        val r = Csv.import(Csv.export(OryviData(logs)))
        assertEquals(logs, r.logs); assertEquals(0, r.skipped)
    }
    @Test fun badRowsAreCountedNotGuessed() {
        val r = Csv.import("date,flow,mood,symptoms,note\n2026-01-01,Light,,,\nyesterday,Light,,,\n2026-01-02,Loads,,,\n2026-01-03\n")
        assertEquals(setOf(jan1), r.logs.keys); assertEquals(3, r.skipped)
    }
    @Test fun otherFilesAreRefused() { assertThrows(IllegalArgumentException::class.java) { Csv.import("name,age\nx,3") } }
    @Test fun pastCyclesSayWhyTheyDoNotCount() {
        var d = OryviData(settings = CycleSettings(excluded = setOf(jan1.plusDays(28))))
        for (g in listOf(0L, 28, 63, 91, 148, 176)) d = d.withLog(jan1.plusDays(g), DayLog(Flow.Light))
        assertEquals(listOf(CycleStatus.Counted, CycleStatus.LeftOut, CycleStatus.Counted, CycleStatus.MissedLog, CycleStatus.Counted), CycleEngine.pastCycles(d, later).map { it.status })
        assertEquals(listOf(28, 28, 28), CycleEngine.state(d, later)!!.completedLengths)
    }
    @Test fun summaryHasFactsButNoPrivateNotes() {
        val d = cycles(5).symptom("Headache", 25, 53, 82, 108).withLog(jan1.plusDays(40), DayLog(mood = "Sad", note = "argued with Riya"))
        val text = Summary.build(d, later).joinToString("\n") { it.title + "\n" + it.lines.joinToString("\n") }
        for (want in listOf("Average cycle: 28 days, from 5 recorded", "Headache: 4 days", "Headache: in the week before a period, in 4 of the last 5 cycles", "bleeding for 4 days")) assertTrue(want + "\n" + text, want in text)
        for (no in listOf("Riya", "Sad")) assertFalse(no in text)
    }
    @Test fun summaryOfNothingStillWorks() = assertEquals("No periods logged yet", Summary.build(OryviData(), jan1).single().lines.single())

    private val pmos = CycleSettings(age = AgeBand.From25, conditions = setOf(Condition.Pmos))
    @Test fun pmosIsSlowerToCallSomeoneLate() {
        fun lateAfter(s: CycleSettings) = CycleEngine.state(OryviData(settings = s.copy(knownStarts = setOf(jan1))), jan1)!!.lateAfterDay
        assertTrue(lateAfter(pmos) >= lateAfter(CycleSettings(age = AgeBand.From25)) + 5)
    }
    @Test fun everythingNewSurvivesSavingAndLoading() {
        val s = pmos.copy(medicines = listOf(Medicine("Iron", 540), Medicine("Pill", 1290)), kit = Kit(setOf("Pads", "Tampons"), setOf("Pads"), jan1))
        val d = OryviData(settings = s).withLog(jan1, DayLog(pain = 0, taken = setOf("Iron")))
        assertEquals(d, Codec.decode(Codec.encode(d)))
        assertEquals(mapOf(jan1 to DayLog(pain = 0, taken = setOf("Iron"))), Csv.import(Csv.export(d)).logs)
    }
    @Test fun recordsFromBeforeTheseFeaturesStillOpen() {
        val old = kotlinx.serialization.json.Json.parseToJsonElement("""{"version":1,"settings":{"situation":"None"},"logs":{"2026-01-01":{"flow":"Light"}}}""") as kotlinx.serialization.json.JsonObject
        assertEquals(OryviData(mapOf(jan1 to DayLog(Flow.Light))), Codec.decode(old))
    }
    @Test fun painOutsideTheScaleIsSkipped() =
        assertEquals(1, Csv.import("date,flow,mood,symptoms,note,pain,medicines\n2026-01-01,Light,,,,11,\n").skipped)
    @Test fun kitReminderComesBeforeTheEarlyEdgeAndStopsOnceItStarts() {
        val d = cycles(6); val start = CycleEngine.state(d, later.minusDays(32))!!.cycleStart // 168 days in
        assertEquals(jan1.plusDays(168), start)
        fun window(day: Long) = CycleEngine.kitWindow(CycleEngine.state(d, start.plusDays(day))!!, start.plusDays(day))
        assertNull(window(2)); assertNull(window(10))
        val opens = (10L..28L).first { window(it) != null }; val early = CycleEngine.state(d, start.plusDays(10))!!.nextPeriodRange.start
        assertEquals(early.minusDays(5), start.plusDays(opens))
        assertNotNull(window(28)); assertNotNull(window(34))
    }
    @Test fun tickedSuppliesStartFreshEachCycle() {
        val k = Kit(setOf("Pads", "Tampons")).toggle("Pads", jan1)
        assertEquals(setOf("Tampons"), k.missing(jan1)); assertEquals(setOf("Pads", "Tampons"), k.missing(jan1.plusDays(28)))
        assertEquals(setOf("Pads", "Tampons"), k.toggle("Pads", jan1).missing(jan1))
        assertEquals(setOf("Pads"), k.toggle("Tampons", jan1.plusDays(28)).missing(jan1.plusDays(28)))
    }
    @Test fun fewPeriodsNeedsAWholeYear() {
        fun note(vararg days: Long, s: CycleSettings = pmos): Note? { var d = OryviData(settings = s); for (x in days) for (i in 0L..3L) d = d.withLog(jan1.plusDays(x + i), DayLog(Flow.Medium)); val t = jan1.plusDays(days.last() + 20); return CycleEngine.note(d, CycleEngine.state(d, t)!!, t) }
        assertEquals(Note.FewPeriods(3), note(0, 60, 250, 330, 410)); assertFalse(note(0, 85) is Note.FewPeriods)
        // Six in a year: worth saying to an adult, already known with PMOS, and common in the teens.
        val six = longArrayOf(0, 60, 120, 180, 240, 300, 360, 420)
        assertEquals(Note.FewPeriods(6), note(*six, s = CycleSettings(age = AgeBand.From25))); assertFalse(note(*six) is Note.FewPeriods); assertFalse(note(*six, s = CycleSettings(age = AgeBand.Under18)) is Note.FewPeriods)
    }
    @Test fun strongPainIsOnlyRaisedWhenItRepeats() {
        fun withPain(vararg days: Long) = days.fold(cycles(4)) { d, x -> val at = jan1.plusDays(x); d.withLog(at, d.draft(at).copy(pain = 8)) }
        val t = jan1.plusDays(125)
        fun note(d: OryviData) = CycleEngine.note(d, CycleEngine.state(d, t)!!, t)
        assertEquals(Note.StrongPain(2, 3), note(withPain(84, 113))); assertNull(note(withPain(113)))
    }
    @Test fun everyPageHasSourcesAndAReasonToSeeADoctor() {
        assertEquals(Learn.articles.size, Learn.articles.map { it.id }.toSet().size)
        for (a in Learn.articles) { assertTrue(a.id, a.sources.isNotEmpty() && a.doctor.isNotEmpty() && a.sources.all { it.url.startsWith("https://") }) }
        for (c in Condition.entries) assertNotNull(Learn.suggest(CycleSettings(conditions = setOf(c)), null, null))
        assertEquals("pmos", Learn.ordered(pmos).first().id); assertEquals(Learn.articles.size, Learn.ordered(pmos).size)
    }

    @Test fun headsUpComesOnceForSteadyPeopleAndTwiceForWideRanges() {
        fun days(d: OryviData): List<Int> { val start = CycleEngine.state(d, later)!!.cycleStart; return (0..60).filter { CycleEngine.headsUpDue(CycleEngine.state(d, start.plusDays(it.toLong()))!!, start.plusDays(it.toLong())) } }
        val steady = cycles(6); val one = days(steady); assertEquals(1, one.size); assertTrue(one.toString(), one[0] in 20..26)
        assertEquals(2, days(cycles(1, 34, pmos)).size)
    }
    @Test fun whoseCyclesVary() {
        for (s in listOf(CycleSettings(regularity = Regularity.Varies), CycleSettings(age = AgeBand.Under18), CycleSettings(situation = Situation.Perimenopause), pmos)) assertTrue(s.varies)
        assertFalse(CycleSettings().varies); assertFalse(CycleSettings(regularity = Regularity.Some, age = AgeBand.From45).varies)
    }
    @Test fun thingsToShowOnTheCalendar() {
        var d = OryviData(settings = CycleSettings(logSex = true))
        for (i in 0L..3L) d = d.withLog(jan1.plusDays(i), DayLog(Flow.Medium, setOf("Cramps"), mood = if (i < 2) "Tired" else null, pain = if (i < 3) 4 else 0, sex = if (i > 1) Sex.entries[0] else null))
        d = d.withLog(jan1.plusDays(9), DayLog(symptoms = setOf("Headache"), taken = setOf("Iron")))
        assertEquals(listOf("Cramps", "Pain", "Sex", "Tired"), Thing.logged(d).map { it.name })
        // Never offered once it's switched off, and one lone day isn't something to follow.
        assertEquals(listOf("Cramps", "Pain", "Tired"), Thing.logged(d.copy(settings = CycleSettings())).map { it.name })
        assertTrue(Thing(Thing.Kind.Medicine, "Iron").on(d.logs[jan1.plusDays(9)])); assertFalse(Thing(Thing.Kind.Pain, "Pain").on(d.logs[jan1.plusDays(3)])); assertFalse(Thing(Thing.Kind.Mood, "Tired").on(null))
    }
}
