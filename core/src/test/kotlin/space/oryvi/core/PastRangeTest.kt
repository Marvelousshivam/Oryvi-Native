package space.oryvi.core

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class PastRangeTest {
    private val today = LocalDate.of(2026, 12, 24)
    private fun varied(day: Int, gaps: List<Int>): OryviData {
        var d = OryviData(settings = CycleSettings(conditions = setOf(Condition.Pmos))); var start = today.minusDays(day - 1L)
        for (gap in listOf(0) + gaps) { start = start.minusDays(gap.toLong()); for (i in 0L..4L) if (!start.plusDays(i).isAfter(today)) d = d.withLog(start.plusDays(i), DayLog(Flow.Medium)) }
        return d
    }
    /** Walks one long cycle a day at a time: nothing inside the range, then 1, 2, 3 and so on from the day after it ended. */
    @Test fun countsFromTheEndOfTheRange() {
        for (gaps in listOf(emptyList(), listOf(38), listOf(38, 45, 33, 41, 36), listOf(24, 60, 31, 45))) {
            var before = 0; var seen = 0
            for (day in 6..110) {
                val s = CycleEngine.state(varied(day, gaps), today)!!; val past = s.daysPastRange
                if (s.timing is Timing.Late) { assertEquals("$gaps day $day", before + 1, past); assertEquals(today, s.nextPeriodRange.end.plusDays(past.toLong())); before = past; seen++ } else assertEquals("$gaps day $day", 0, past)
            }
            assertTrue("$gaps never ran past", seen > 0)
        }
    }
}
