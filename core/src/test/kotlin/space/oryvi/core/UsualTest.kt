package space.oryvi.core

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class UsualTest {
    private val jan1 = LocalDate.of(2026, 1, 1)
    /** Cycles of different lengths. Cramps on day 1, heavy on day 2, a headache 3 days before each next period. */
    private fun history(vararg gaps: Int): Pair<OryviData, LocalDate> {
        var d = OryviData(); var start = jan1
        fun bleed() { d = d.withLog(start, DayLog(Flow.Medium, setOf("Cramps"))).withLog(start.plusDays(1), DayLog(Flow.Heavy)).withLog(start.plusDays(2), DayLog(Flow.Light)) }
        for (g in gaps) { bleed(); start = start.plusDays(g.toLong()); d = d.withLog(start.minusDays(3), DayLog(symptoms = setOf("Headache"), mood = "Tired")) }
        bleed(); return d to start
    }
    private fun names(l: List<Usual>) = l.map { it.name }

    @Test fun saysWhatUsuallyHappensNow() {
        val (d, start) = history(27, 31, 28, 33, 29)
        assertEquals(listOf(Usual("Cramps", 5, 5), Usual(Usual.HEAVY, 5, 5)), Usual.outlook(d, start).now)
        // The headache comes on different cycle days, but always 3 days before the next period.
        val next = CycleEngine.state(d, start.plusDays(16))!!.nextPeriod
        assertEquals(listOf("Headache", "Tired"), names(Usual.outlook(d, next.minusDays(3)).now)); assertTrue(Usual.outlook(d, start.plusDays(12)).now.isEmpty())
    }
    @Test fun looksAFewDaysAhead() {
        val (d, start) = history(28, 28, 28, 28); val next = start.plusDays(28)
        assertEquals(listOf("Headache", "Tired"), names(Usual.outlook(d, next.minusDays(6)).soon)); assertEquals(listOf("Cramps", Usual.HEAVY), names(Usual.outlook(d, next.minusDays(3)).soon))
    }
    @Test fun warnsOnceACycleBeforeTheUsualHeadache() {
        for (gaps in listOf(intArrayOf(28, 28, 28, 28), intArrayOf(27, 31, 28, 33, 29))) {
            val (d, start) = history(*gaps); val days = (0L..40L).map { start.plusDays(it) }.filter { Usual.warning(d, it) != null }
            assertEquals(1, days.size); assertEquals("Headache", Usual.warning(d, days[0])!!.name)
            // The headache comes 3 days before the period, so the warning belongs 5 days before it.
            val left = java.time.temporal.ChronoUnit.DAYS.between(days[0], CycleEngine.state(d, days[0])!!.nextPeriod); assertEquals(5L, left)
        }
        assertTrue((0L..40L).all { Usual.warning(history(28, 28).first, jan1.plusDays(56 + it)) == null })
    }
    @Test fun staysQuietWithoutEnough() {
        val (d, start) = history(28, 28); assertTrue(Usual.outlook(d, start).now.isEmpty())
        var x = history(28, 28, 28, 28).first; x = x.withLog(jan1, DayLog(Flow.Medium)).withLog(jan1.plusDays(28), DayLog(Flow.Medium)).withLog(jan1.plusDays(56), DayLog(Flow.Medium))
        assertFalse("Cramps" in names(Usual.outlook(x, jan1.plusDays(112)).now))
        assertTrue(Usual.outlook(OryviData(), jan1).now.isEmpty())
    }
    @Test fun oddsAddUpAndNeverLookBack() {
        val (d, start) = history(27, 31, 28, 33, 29)
        for (n in listOf(0L, 10L, 25L, 29L, 31L)) {
            val s = CycleEngine.state(d, start.plusDays(n))!!; if (s.odds.isEmpty()) { assertTrue(s.timing is Timing.Late); continue }
            val sum = s.odds.sumOf { it.chance }; assertTrue("$n $sum", sum in .94..1.0001); assertTrue(s.odds.all { it.chance >= 0 && !it.date.isBefore(start.plusDays(n)) })
            assertTrue(s.nextPeriodRange.start in s.odds.map { it.date } && s.nextPeriodRange.end in s.odds.map { it.date })
            val inside = s.odds.filter { it.date in s.nextPeriodRange }.sumOf { it.chance }; assertTrue("$n $inside", inside >= .79)
        }
    }
    @Test fun pastGuessesMatchTheScore() {
        val (d, start) = history(28, 29, 28, 40, 28, 28); val r = CycleEngine.trackRecord(d, start.plusDays(5))!!
        assertEquals(r.predictions, r.guesses.size); assertEquals(r.insideRange, r.guesses.count { it.inside }); assertEquals(start, r.guesses.last().actual)
        val long = r.guesses.single { it.off > 5 }; assertFalse(long.inside)
    }
}
