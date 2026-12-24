package space.oryvi.core

import java.time.LocalDate
import java.time.temporal.ChronoUnit.DAYS

/** "Headache, around this time in 4 of 5 cycles." [name] is a symptom, a mood or [Usual.HEAVY]. */
data class Usual(val name: String, val cycles: Int, val outOf: Int) {
    companion object {
        const val HEAVY = "Heavy flow"
        private const val LAST = 6
        private const val MIN = 3

        /** What this person's own logs say about today and the few days after it. */
        class Outlook(val now: List<Usual>, val soon: List<Usual>)

        fun outlook(data: OryviData, today: LocalDate): Outlook {
            val none = Outlook(emptyList(), emptyList())
            val state = CycleEngine.state(data, today) ?: return none
            if (state.timing !is Timing.Expected && state.timing != Timing.DueNow) return none
            val cycles = CycleEngine.pastCycles(data, today).filter { it.status == CycleStatus.Counted }.takeLast(LAST)
            if (cycles.size < MIN) return none
            val now = find(data, state, cycles, today, false).take(3)
            val names = now.map { it.name }.toSet()
            return Outlook(now, find(data, state, cycles, today.plusDays(3), true).filter { it.name !in names }.take(2))
        }

        /**
         * A symptom to be ready for, two days before it usually comes. Only for symptoms that keep coming in the week before a period, see [Patterns]:
         * the looser matching in [outlook] would warn most people about nothing (docs/development-log.md, 24 December). At most one a cycle, because each has its own day.
         */
        fun warning(data: OryviData, today: LocalDate): Usual? {
            val state = CycleEngine.state(data, today)?.takeIf { it.timing is Timing.Expected && it.phase != Phase.Menstrual } ?: return null
            val best = Patterns.find(data, today).firstOrNull { it.moment == Moment.WeekBefore } ?: return null
            val starts = CycleEngine.periods(data, today).map { it.start }.drop(1)
            val before = starts.takeLast(9).mapNotNull { s -> (1L..7L).lastOrNull { best.symptom in data.logs[s.minusDays(it)]?.symptoms.orEmpty() } }.sorted()
            if (before.isEmpty()) return null
            return Usual(best.symptom, best.cycles, best.outOf).takeIf { DAYS.between(today, state.nextPeriod) == before[before.size / 2] + 2 }
        }

        /**
         * Up to ovulation, days are matched by counting from the start of the period. After it, by counting back from the next one,
         * because that stretch stays the same length while the first one varies.
         */
        private fun find(data: OryviData, s: CycleState, cycles: List<PastCycle>, day: LocalDate, ahead: Boolean): List<Usual> {
            val back = DAYS.between(day, s.nextPeriod)
            // A few days ahead can already be the next period. Today can't be: nothing has been logged yet.
            val next = ahead && back <= 0
            val n = if (next) -back else DAYS.between(s.cycleStart, day)
            val fromStart = next || n < s.ovulationDay || !data.settings.situation.hasPhases
            val seen = cycles.mapNotNull { c ->
                val middle = if (fromStart) c.start.plusDays(n) else c.start.plusDays(c.length - maxOf(back, 1L))
                val logs = (-1L..1L).map { middle.plusDays(it) }.filter { !it.isBefore(c.start) && it.isBefore(c.start.plusDays(c.length.toLong())) }.mapNotNull { data.logs[it] }
                logs.flatMap { l -> l.symptoms + listOfNotNull(l.mood, HEAVY.takeIf { l.flow == Flow.Heavy }) }.toSet().takeIf { logs.isNotEmpty() }
            }
            if (seen.size < MIN) return emptyList()
            return seen.flatten().groupingBy { it }.eachCount().filterValues { it >= MIN && it * 10 >= seen.size * 6 }
                .map { (name, k) -> Usual(name, k, seen.size) }.sortedWith(compareByDescending<Usual> { it.cycles }.thenBy { it.name })
        }
    }
}
