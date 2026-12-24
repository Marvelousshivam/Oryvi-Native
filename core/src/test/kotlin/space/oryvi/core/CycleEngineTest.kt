package space.oryvi.core

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class CycleEngineTest {
    private val jan1 = LocalDate.of(2026, 1, 1)
    private fun known(settings: CycleSettings = CycleSettings(typicalCycle = 28)) = OryviData(settings = settings.copy(knownStarts = setOf(jan1)))
    private fun onDay(n: Int, d: OryviData = known()) = CycleEngine.state(d, jan1.plusDays(n - 1L))!!
    private fun starts(vararg gaps: Int, bleed: Long = 5, settings: CycleSettings = CycleSettings()): OryviData {
        var d = jan1; var data = OryviData(settings = settings)
        for (g in listOf(0) + gaps.toList()) {
            d = d.plusDays(g.toLong())
            for (i in 0 until bleed) data = data.withLog(d.plusDays(i), DayLog(Flow.Medium))
        }
        return data
    }
    private fun after(d: OryviData, days: Long) = CycleEngine.state(d, CycleEngine.periods(d).last().start.plusDays(days))!!

    // The old app turned day 32 of 28 into "day 4, on period".
    @Test fun lateCycleDoesNotWrap() {
        val s = after(starts(28, 28, 28, 28, 28), 39)
        assertEquals(40, s.day); assertEquals(Phase.Late, s.phase); assertEquals(Timing.Late(11), s.timing)
    }
    @Test fun lateOnlyBeginsPastTheShownRange() {
        val d = starts(28, 29, 27, 28)
        var seenDue = false
        for (n in 0L..50L) {
            val s = after(d, n)
            val top = s.cycleStart.plusDays(s.lateAfterDay - 1L)
            val today = s.cycleStart.plusDays(n)
            if (s.timing is Timing.Expected || s.timing is Timing.DueNow) { assertFalse(today.isAfter(top)); assertTrue(!s.nextPeriodRange.start.isBefore(today) || n < s.expectedLength) }
            if (s.timing == Timing.DueNow) seenDue = true
            if (s.timing is Timing.Late) assertTrue(today.isAfter(top))
        }
        assertTrue(seenDue)
    }
    @Test fun rangeNeverIncludesDaysAlreadyPassedWhileWaiting() {
        for (n in 1..60) onDay(n).let { if (it.timing is Timing.Expected || it.timing == Timing.DueNow) assertFalse(it.nextPeriodRange.start.isBefore(jan1.plusDays(n - 1L))) }
    }
    @Test fun rangeIsNeverBackwards() {
        for (t in listOf(null, 21, 28, 45, 80)) for (r in Regularity.entries + null) for (n in 1..130) {
            val s = onDay(n, known(CycleSettings(typicalCycle = t, regularity = r)))
            assertFalse(s.nextPeriodRange.end.isBefore(s.nextPeriodRange.start))
            s.fertileEstimate?.let { assertFalse(it.end.isBefore(it.start)) }
        }
    }
    @Test fun monthsOfSilenceAsksForAnUpdate() {
        val s = onDay(120)
        assertEquals(Timing.NeedsUpdate(119), s.timing)
        assertTrue(CycleEngine.forecast(s, jan1.plusDays(119)).isEmpty())
    }
    @Test fun historyBeatsWhatTheyFirstTold() {
        val d = starts(32, 32, 32, 32, 32, settings = CycleSettings(typicalCycle = 28))
        val s = after(d, 10)
        assertEquals(32, s.expectedLength); assertEquals(Confidence.High, s.confidence)
    }
    @Test fun fertileDaysClearWhenLate() {
        assertNotNull(onDay(12).fertileEstimate); assertNull(onDay(48).fertileEstimate)
    }
    @Test fun fertileDaysOnlyShowWhereTheyMakeSense() {
        fun f(s: CycleSettings) = onDay(8, known(s)).fertileEstimate
        assertNotNull(f(CycleSettings(goal = Goal.Conceive)))
        assertNull(f(CycleSettings(goal = Goal.Avoid)))
        assertNull(f(CycleSettings(age = AgeBand.Under18)))
        assertNull(f(CycleSettings(situation = Situation.HormonalContraception)))
        assertNull(f(CycleSettings(situation = Situation.Pregnant)))
    }
    @Test fun birthControlHasNoPhases() {
        val d = known(CycleSettings(typicalCycle = 28, situation = Situation.HormonalContraception))
        for (n in 6..28) assertEquals(Phase.Between, onDay(n, d).phase)
        for (n in 1..60) assertTrue(CycleEngine.bloom(onDay(n, d), n.toFloat()) <= .56f)
    }
    @Test fun pregnancyPausesEverything() {
        for (n in listOf(5, 40, 200)) {
            val d = known(CycleSettings(situation = Situation.Pregnant)); val s = onDay(n, d)
            assertEquals(Timing.Paused, s.timing)
            assertTrue(CycleEngine.forecast(s, jan1.plusDays(n - 1L)).isEmpty())
            assertNull(CycleEngine.note(d, s, jan1.plusDays(n - 1L)))
        }
    }
    @Test fun phasesCoverEveryDayOnce() {
        for (c in 15..90) for (p in 2..10) for (on in listOf(true, false)) {
            assertEquals("cycle $c period $p", (1..c).toList(), CycleEngine.spans(c, p, on).flatMap { it.startDay..it.endDay })
        }
    }
    @Test fun everyDayHasAPhaseAndBloom() {
        for (sit in Situation.entries) for (c in 15..90 step 5) for (p in 2..10 step 2) for (n in 1..130 step 3) {
            val s = onDay(n, known(CycleSettings(typicalCycle = c, typicalPeriod = p, situation = sit)))
            for (day in 1..maxOf(n, s.expectedLength)) { CycleEngine.phaseOn(s, day); assertTrue(CycleEngine.bloom(s, day.toFloat()) in 0f..1f) }
        }
    }
    @Test fun daylightSavingCannotShiftDates() {
        val a = LocalDate.of(2026, 3, 1); val b = LocalDate.of(2026, 3, 29)
        val d = OryviData().withLog(a, DayLog(Flow.Light)).withLog(b, DayLog(Flow.Light))
        assertEquals(listOf(28), CycleEngine.state(d, b)!!.completedLengths)
    }
    @Test fun missedLogsDoNotPoisonTheAverage() {
        assertEquals(28, after(starts(28, 28, 57, 28, 28), 5).expectedLength)
        assertEquals(28, after(starts(28, 28, 150, 28, 28), 5).expectedLength)
    }
    @Test fun spottingNeverStartsAPeriod() =
        assertEquals(1, CycleEngine.periods(known().withLog(jan1.plusDays(20), DayLog(Flow.Spotting))).size)
    @Test fun midCycleBleedingIsNotANewCycle() =
        assertEquals(listOf(Period(jan1, jan1)), CycleEngine.periods(known().withLog(jan1.plusDays(11), DayLog(Flow.Light))))
    @Test fun bleedingTodayAlwaysReadsAsPeriod() {
        val d = known(CycleSettings(typicalPeriod = 3)).withLog(jan1.plusDays(3), DayLog(Flow.Light)).withLog(jan1.plusDays(6), DayLog(Flow.Light))
        assertEquals(Phase.Menstrual, onDay(7, d).phase)
    }
    @Test fun setupDatesGiveWayToLogs() {
        val d = known().withLog(jan1, DayLog()).withLog(jan1.plusDays(2), DayLog(Flow.Light))
        assertEquals(jan1.plusDays(2), CycleEngine.state(d, jan1.plusDays(4))!!.cycleStart)
    }
    @Test fun severalSetupDatesTeachItStraightAway() {
        val d = OryviData(settings = CycleSettings(knownStarts = setOf(jan1, jan1.plusDays(33), jan1.plusDays(66))))
        assertEquals(listOf(33, 33), CycleEngine.state(d, jan1.plusDays(70))!!.completedLengths)
    }
    @Test fun futureLogsAreIgnored() = assertEquals(10, onDay(10, known().withLog(jan1.plusDays(60), DayLog(Flow.Heavy))).day)
    @Test fun noDataMeansNoGuess() = assertNull(CycleEngine.state(OryviData(), jan1))
    @Test fun lateForecastStartsToday() {
        val d = starts(28, 28, 28, 28); val today = CycleEngine.periods(d).last().start.plusDays(38)
        assertEquals(today, CycleEngine.forecast(CycleEngine.state(d, today)!!, today).first().start)
    }
    @Test fun trackRecordUsesOnlyThePast() {
        val d = starts(28, 28, 28, 28, 28); val t = CycleEngine.trackRecord(d, jan1.plusDays(200))!!
        assertEquals(4, t.predictions); assertEquals(4, t.insideRange); assertTrue(t.averageMiss < 1)
        assertNull(CycleEngine.trackRecord(starts(28, 28), jan1.plusDays(100)))
    }
    private fun note(d: OryviData): Note? { val t = CycleEngine.periods(d).last().start.plusDays(12); return CycleEngine.note(d, CycleEngine.state(d, t)!!, t) }
    @Test fun notesFollowAge() {
        assertEquals(Note.LongCycle(42), note(starts(30, 42)))
        assertNull(note(starts(30, 42, settings = CycleSettings(age = AgeBand.Under18))))
        assertEquals(Note.ShortCycle(22), note(starts(26, 22)))
        assertEquals(Note.WideVariation(25, 37), note(starts(25, 37, 26, 30)))
        assertEquals(Note.LongPeriod(9), note(starts(28, bleed = 9)))
        assertNull(note(starts(28, 29, 28)))
    }
}
