package space.oryvi.core

import java.time.LocalDate
import java.time.temporal.ChronoUnit.DAYS

enum class Moment { WeekBefore, During }

/** "Headache came in the week before your period in 4 of your last 5 cycles." */
data class Pattern(val symptom: String, val moment: Moment, val cycles: Int, val outOf: Int)

/**
 * Finds symptoms that keep coming at the same time, using only this person's logs.
 * It stays quiet unless the pattern is repeated, and clearly denser then than at other times.
 */
object Patterns {
    /** Nine rather than six: fewer patterns that are only luck, and more of the real ones. Compared in docs/development-log.md. */
    private const val LAST = 9
    private const val MIN_CYCLES = 3

    fun find(data: OryviData, today: LocalDate): List<Pattern> {
        val periods = CycleEngine.periods(data, today)
        val cycles = periods.zipWithNext().filter { (a, b) -> a.start !in data.settings.excluded && DAYS.between(a.start, b.start) <= LengthModel.MAX }.takeLast(LAST)
        if (cycles.size < MIN_CYCLES) return emptyList()
        val first = cycles.first().first.start; val end = cycles.last().second.start
        val logs = data.logs.filterKeys { !it.isBefore(first) && it.isBefore(end) }

        fun window(m: Moment, c: Pair<Period, Period>): ClosedRange<LocalDate> = when (m) {
            Moment.During -> c.first.start..c.first.lastDay
            Moment.WeekBefore -> maxOf(c.first.lastDay.plusDays(1), c.second.start.minusDays(7))..c.second.start.minusDays(1)
        }
        val out = mutableListOf<Pattern>()
        for (symptom in logs.values.flatMap { it.symptoms }.toSet()) {
            val on = logs.filterValues { symptom in it.symptoms }.keys
            val best = Moment.entries.mapNotNull { m ->
                val windows = cycles.map { window(m, it) }
                val hit = windows.count { w -> on.any { it in w } }
                val inside = on.count { d -> windows.any { d in it } }
                val daysIn = windows.sumOf { (DAYS.between(it.start, it.endInclusive) + 1).coerceAtLeast(0) }
                val daysOut = DAYS.between(first, end) - daysIn
                val rateIn = inside.toDouble() / daysIn.coerceAtLeast(1); val rateOut = (on.size - inside).toDouble() / daysOut.coerceAtLeast(1)
                if (hit >= MIN_CYCLES && hit * 10 >= cycles.size * 6 && rateIn >= 2 * rateOut) Pattern(symptom, m, hit, cycles.size) to rateIn else null
            }.maxByOrNull { it.second } ?: continue
            out += best.first
        }
        return out.sortedWith(compareByDescending<Pattern> { it.cycles }.thenBy { it.symptom })
    }
}
