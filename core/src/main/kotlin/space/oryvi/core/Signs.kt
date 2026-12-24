package space.oryvi.core

import java.time.LocalDate
import java.time.temporal.ChronoUnit.DAYS

enum class Sign { Test, Temperature }

/** The likely day of ovulation, and how many days either way it could be off (one standard deviation). */
data class Ovulation(val date: LocalDate, val sign: Sign) {
    val error: Double get() = if (sign == Sign.Test) .5 else 2.0
    /**
     * How likely a false sign is on any one day, next to a true one at its best.
     * Temperature: fooled in about 5% of cycles, so .05/30 a day, against a rise seen in 45% and spread over about 7 days (.063).
     * Tests: 2% false, or 15% with PMOS, against 90% spread over about 5 days (.17). See research/ovulation.md.
     */
    fun doubt(pmos: Boolean): Double = if (sign == Sign.Temperature) .03 else if (pmos) .02 else .004
}

/** Works out from tests and temperatures when ovulation happened. It can only look back, never ahead. */
object Signs {
    /** The rise has to clear the earlier six by this much, the usual rule for charting. */
    private const val RISE = 0.2

    /** Reads what someone typed, in °C or °F, and gives °C. Null when it can't be a waking temperature. */
    fun celsius(text: String): Double? {
        val x = text.trim().replace(',', '.').toDoubleOrNull() ?: return null
        val c = if (x > 90) (x - 32) / 1.8 else x
        return (Math.round(c * 100) / 100.0).takeIf { it in 34.0..42.0 }
    }

    /** [start] is the first day of a cycle and [end] the last day to look at. */
    fun ovulation(logs: Map<LocalDate, DayLog>, start: LocalDate, end: LocalDate): Ovulation? {
        val days = logs.filterKeys { !it.isBefore(start) && !it.isAfter(end) }.toSortedMap()
        val rise = rise(days.mapNotNull { (d, l) -> l.temperature?.let { d to it } })
        // A surge can show for a few days, so count from the first positive of the latest run.
        val positives = days.filterValues { it.ovulationTest == true }.keys.filter { DAYS.between(start, it) >= 5 }
        var test = positives.lastOrNull()
        while (test != null && positives.any { it.isBefore(test) && DAYS.between(it, test) <= 2 }) test = positives.last { it.isBefore(test) }
        if (test != null) {
            // With PMOS a test can turn positive without ovulation. A week of temperatures that never rise says so.
            val after = days.count { (d, l) -> l.temperature != null && DAYS.between(test, d) in 1..7 }
            if (rise != null || after < 5) return Ovulation(test.plusDays(1), Sign.Test)
        }
        // In one study the rise showed 2.7 days after ovulation on average (Zhu 2021), rounded down to stay cautious.
        return rise?.let { Ovulation(it.minusDays(2), Sign.Temperature) }
    }

    /** Three over six: the first of three readings that are all above the six before them. */
    private fun rise(t: List<Pair<LocalDate, Double>>): LocalDate? {
        for (i in 6..t.size - 3) {
            val before = t.subList(i - 6, i); val high = t.subList(i, i + 3)
            // Readings spread over too many days don't show a rise, only a gap.
            if (DAYS.between(before.first().first, high.last().first) > 11) continue
            val line = before.maxOf { it.second }
            if (high.all { it.second > line } && high.last().second >= line + RISE - 1e-9) return high.first().first
        }
        return null
    }
}
