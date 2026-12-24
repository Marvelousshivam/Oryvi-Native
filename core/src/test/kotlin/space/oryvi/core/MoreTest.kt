package space.oryvi.core

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class MoreTest {
    private val jan1 = LocalDate.of(2026, 1, 1)
    private fun d(n: Int) = jan1.plusDays(n.toLong())
    private val far = d(400)

    @Test fun oneTapMarksAUsualPeriod() {
        val one = PeriodDays.tap(emptySet(), d(10), far, 5); assertEquals((10..14).map(::d).toSet(), one)
        assertEquals((10..15).map(::d).toSet(), PeriodDays.tap(one, d(15), far, 5)); assertEquals((10..13).map(::d).toSet(), PeriodDays.tap(one, d(14), far, 5))
        // Another month is a new period again.
        assertEquals(10, PeriodDays.tap(one, d(38), far, 5).size)
    }
    @Test fun markingNeverReachesTheFuture() {
        assertEquals(setOf(d(20), d(21)), PeriodDays.tap(emptySet(), d(20), d(21), 5)); assertTrue(PeriodDays.tap(emptySet(), d(22), d(21), 5).isEmpty())
    }
    @Test fun markingKeepsWhatWasLogged() {
        val before = OryviData(settings = CycleSettings(knownStarts = setOf(d(0)))).withLog(d(30), DayLog(Flow.Heavy, setOf("Cramps"), note = "a")).withLog(d(31), DayLog(Flow.Light, mood = "Calm"))
        assertEquals(setOf(d(0), d(30), d(31)), PeriodDays.marked(before)); assertEquals(before, PeriodDays.save(before, PeriodDays.marked(before)))
        val after = PeriodDays.save(before, setOf(d(0), d(1), d(30)))
        assertEquals(DayLog(Flow.Heavy, setOf("Cramps"), note = "a"), after.logs[d(30)]); assertEquals(DayLog(mood = "Calm"), after.logs[d(31)]); assertEquals(DayLog(Flow.Medium), after.logs[d(1)])
        assertEquals(setOf(d(0)), after.settings.knownStarts); assertEquals(setOf(d(0), d(1), d(30)), PeriodDays.marked(after))
        assertTrue(PeriodDays.marked(PeriodDays.save(before, emptySet())).isEmpty())
    }
    @Test fun ringAndPatchDays() {
        val ring = BirthControl(Method.Ring, d(0))
        assertEquals(d(0) to Step.NewRing, ring.next(d(0))); assertEquals(d(21) to Step.RingOut, ring.next(d(1))); assertEquals(d(28) to Step.NewRing, ring.next(d(22))); assertEquals(d(49) to Step.RingOut, ring.next(d(29)))
        val patch = BirthControl(Method.Patch, d(0)); val got = (0..55).map { patch.next(d(it))!! }.distinct()
        assertEquals(listOf(0, 7, 14, 21, 28, 35, 42, 49, 56).map(::d), got.map { it.first }); assertEquals(Step.PatchOff, got[3].second); assertEquals(Step.NewPatch, got[4].second)
        // A pack that starts next week is next week's job.
        assertEquals(d(7) to Step.NewRing, BirthControl(Method.Ring, d(7)).next(d(0)))
    }
    @Test fun renewalsAskTwice() {
        val i = BirthControl(Method.Injection, d(60))
        assertEquals(d(46) to Step.Book, i.next(d(0))); assertEquals(d(60) to Step.Visit, i.next(d(47))); assertEquals(d(60) to Step.Visit, i.next(d(60))); assertNull(i.next(d(61)))
    }
    @Test fun moodsByPartOfTheCycle() {
        var x = OryviData(); for (c in 0..4) { for (i in 0..4) x = x.withLog(d(c * 28 + i), DayLog(Flow.Medium, mood = if (i < 3) "Tired" else null)); for (i in 18..23) x = x.withLog(d(c * 28 + i), DayLog(mood = if (i < 22) "Irritable" else "Calm")) }
        val m = BodyPatterns.moods(x, d(4 * 28 + 5)); assertEquals(3, m.size)
        assertEquals("Tired", m[0]!!.top.first().first); assertNull(m[1]); assertEquals("Irritable", m[2]!!.top.first().first); assertTrue(m[2]!!.days >= 20)
        assertTrue(BodyPatterns.moods(OryviData(), d(0)).isEmpty())
    }
    @Test fun newAnswersSurviveSaving() {
        val x = OryviData(settings = CycleSettings(logDischarge = true, logSex = true, birthControl = BirthControl(Method.Coil, d(900)))).withLog(d(3), DayLog(discharge = Discharge.Stretchy, sex = Sex.Protected, drive = Drive.High))
        assertEquals(x, Codec.decode(Codec.encode(x))); assertEquals(x.logs, Csv.import(Csv.export(x)).logs)
        assertEquals(1, Csv.import("date,flow,mood,symptoms,note,pain,medicines,temperature,ovulation test\n2026-01-01,Light,,,,3,,,\n").logs.size)
    }
    @Test fun theDoctorsPageHoldsWhatWasChosen() {
        val x = OryviData(settings = CycleSettings(medicines = listOf(Medicine("Iron", 540)))).withLog(d(0), DayLog(Flow.Medium, setOf("Cramps"), "Sad", "hello", 8, sex = Sex.Unprotected))
        fun page(vararg p: Summary.Part) = Summary.build(x, d(5), p.toSet()).flatMap { listOf(it.title) + it.lines }.joinToString("\n")
        val none = page(); for (w in listOf("Cramps", "Iron", "Sad", "hello", "Pain", "Unprotected")) assertFalse(w, w in none)
        val all = page(*Summary.Part.entries.toTypedArray()); for (w in listOf("Cramps: 1 day", "Iron", "Sad: 1 day", "1 Jan 2026: hello", "highest 8", "Unprotected: logged on 1 day")) assertTrue(w, w in all)
    }
    /** A doctor's page must never surprise the person handing it over. */
    @Test fun sexStaysOutOfTheDoctorsPage() {
        val x = OryviData().withLog(d(0), DayLog(Flow.Medium, sex = Sex.Unprotected, drive = Drive.High, discharge = Discharge.Unusual))
        val text = Summary.build(x, d(5)).flatMap { it.lines }.joinToString("\n"); assertFalse("rotected" in text || "rive" in text); assertTrue("Unusual discharge in the last year: 1 day" in text)
    }
    /** Symptoms that come at random should seldom look like a pattern once there's a longer history. */
    @Test fun luckSeldomLooksLikeAPattern() {
        val r = java.util.Random(12); var shown = 0
        repeat(400) {
            var d = OryviData(); var start = LocalDate.of(2025, 1, 1)
            repeat(11) {
                val length = 26 + r.nextInt(7)
                for (i in 0 until length) { val day = start.plusDays(i.toLong()); val s = if (r.nextInt(12) == 0) setOf("Headache") else emptySet(); if (i < 5 || s.isNotEmpty()) d = d.withLog(day, DayLog(if (i < 5) Flow.Medium else null, s)) }
                start = start.plusDays(length.toLong())
            }
            if (Patterns.find(d, start).isNotEmpty()) shown++
        }
        assertTrue("$shown of 400", shown < 40)
    }
}
