package space.oryvi.core

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class SignsTest {
    private val jan1 = LocalDate.of(2026, 1, 1)
    private fun day(n: Int) = jan1.plusDays(n - 1L)
    private fun temps(vararg t: Pair<Int, Double>) = t.associate { (d, x) -> day(d) to DayLog(temperature = x) }
    private fun chart(riseOn: Int, from: Int = 5, to: Int = 24) = (from..to).associate { day(it) to DayLog(temperature = if (it < riseOn) 36.4 + (it % 3) * .04 else 36.75 + (it % 2) * .03) }
    private fun see(logs: Map<LocalDate, DayLog>) = Signs.ovulation(logs, jan1, day(40))

    @Test fun temperatureRiseIsFoundLookingBack() = assertEquals(Ovulation(day(14), Sign.Temperature), see(chart(16)))
    @Test fun flatOrShortChartsSayNothing() { assertNull(see(chart(99))); assertNull(see(chart(16, from = 12))); assertNull(see(chart(16, to = 17))) }
    @Test fun oneHotNightIsNotARise() = assertNull(see(chart(99) + (day(14) to DayLog(temperature = 37.9))))
    @Test fun fewMissedMorningsAreFine() = assertEquals(day(14), see(chart(16) - day(11) - day(13))!!.date)
    @Test fun longGapsAreNot() = assertNull(see(temps(2 to 36.4, 3 to 36.4, 4 to 36.4, 5 to 36.4, 6 to 36.4, 7 to 36.4, 20 to 36.8, 21 to 36.8, 22 to 36.8)))
    @Test fun positiveTestMeansTheNextDay() {
        val tests = (10..13).associate { day(it) to DayLog(ovulationTest = it >= 13) } + (day(14) to DayLog(ovulationTest = true))
        assertEquals(Ovulation(day(14), Sign.Test), see(tests))
    }
    @Test fun falseSurgeIsReplacedByTheLaterOne() =
        assertEquals(day(24), see(mapOf(day(12) to DayLog(ovulationTest = true), day(23) to DayLog(ovulationTest = true)))!!.date)
    @Test fun testIsDoubtedWhenTemperatureNeverRises() = assertNull(see(chart(99) + (day(14) to DayLog(ovulationTest = true, temperature = 36.45))))
    @Test fun testDuringThePeriodIsIgnored() = assertNull(see(mapOf(day(3) to DayLog(ovulationTest = true))))

    private fun history(vararg gaps: Int): OryviData { var at = jan1; var d = OryviData(settings = CycleSettings(goal = Goal.Conceive)); for (g in listOf(0) + gaps.toList()) { at = at.plusDays(g.toLong()); for (i in 0L..3L) d = d.withLog(at.plusDays(i), DayLog(Flow.Medium)) }; return d }
    @Test fun lateOvulationMovesTheNextPeriod() {
        val d = history(28, 29, 28, 28); val start = jan1.plusDays(113); val today = start.plusDays(24)
        val before = CycleEngine.state(d, today)!!; val after = CycleEngine.state(d.withLog(start.plusDays(20), DayLog(ovulationTest = true)), today)!!
        assertEquals(start, before.cycleStart); assertNull(before.ovulation)
        assertTrue("${before.expectedLength} ${after.expectedLength}", after.expectedLength >= before.expectedLength + 3)
        assertEquals(22, after.ovulationDay); assertEquals(DateRange(start.plusDays(16), start.plusDays(21)), after.fertileEstimate)
        assertEquals(Phase.EarlyLuteal, CycleEngine.phaseOn(after, 25))
    }
    @Test fun knowingOvulationNarrowsTheRange() {
        val d = history(26, 33, 28, 35); val start = jan1.plusDays(122); val today = start.plusDays(17)
        fun width(x: OryviData) = CycleEngine.state(x, today)!!.nextPeriodRange.days
        assertTrue(width(d.withLog(start.plusDays(14), DayLog(ovulationTest = true))) <= width(d) - 4)
    }
    @Test fun impossibleSignIsIgnored() {
        val d = history(28, 28, 28, 28); val start = jan1.plusDays(112)
        val s = CycleEngine.state(d.withLog(start.plusDays(80), DayLog(ovulationTest = true)), start.plusDays(85))!!
        assertTrue(s.expectedLength in 15..90)
    }
    /** A wrong sign must not pin someone to a wrong date: once the period hasn't come, plain dates take over again. */
    @Test fun aWrongSignFadesAway() {
        val plain = LengthModel.of(CycleSettings(conditions = setOf(Condition.Pmos)), listOf(44, 52, 39, 61, 47))
        for ((error, doubt) in listOf(.5 to .004, .5 to .02, 2.0 to .03)) {
            val told = plain.knowing(LengthModel.Seen(14, error, 0.0, doubt))
            assertTrue(told.quantile(.5) in 24..34)
            assertEquals(plain.quantile(.5, 42).toDouble(), told.quantile(.5, 42).toDouble(), 3.0)
        }
    }
    @Test fun birthControlIgnoresSigns() {
        val d = history(28, 28).let { it.copy(settings = CycleSettings(situation = Situation.HormonalContraception)) }.withLog(jan1.plusDays(70), DayLog(ovulationTest = true))
        assertNull(CycleEngine.state(d, jan1.plusDays(73))!!.ovulation)
    }

    @Test fun bodyAveragesFollowTheCycle() {
        val d = history(28, 28, 28); var body = mapOf<LocalDate, Body>()
        for (i in 0L until 84L) { val x = (i % 28).toInt(); body = body + (jan1.plusDays(i) to Body(steps = 8000, sleep = if (x < 4) 400 else 440, heart = if (x > 16) 66 else 62)) }
        val rows = BodyPatterns.find(d.copy(body = body), jan1.plusDays(85)).associateBy { it.measure }
        assertEquals(setOf(Measure.Heart, Measure.Sleep, Measure.Steps), rows.keys)
        assertEquals(62.0, rows.getValue(Measure.Heart).before!!, .3); assertEquals(66.0, rows.getValue(Measure.Heart).after!!, .5); assertEquals(400.0, rows.getValue(Measure.Sleep).period!!, .1)
        assertTrue(BodyPatterns.find(d.copy(body = body.filterKeys { it.isBefore(jan1.plusDays(5)) }), jan1.plusDays(85)).isEmpty())
    }
    @Test fun signsAndBodySurviveSaving() {
        val d = OryviData(settings = CycleSettings(signs = true), body = mapOf(jan1 to Body(5000, 430, 61, -.2), day(2) to Body(steps = 12))).withLog(jan1, DayLog(temperature = 36.55, ovulationTest = false))
        assertEquals(d, Codec.decode(Codec.encode(d))); assertEquals(d.logs, Csv.import(Csv.export(d)).logs)
        assertEquals(1, Csv.import("date,flow,mood,symptoms,note,pain,medicines\n2026-01-01,Light,,,,3,\n").logs.size)
    }
}
