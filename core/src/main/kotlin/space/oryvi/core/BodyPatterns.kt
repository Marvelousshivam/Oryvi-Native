package space.oryvi.core

import java.time.LocalDate

enum class Measure(val label: String) { Heart("Resting heart rate"), Skin("Skin temperature"), Waking("Waking temperature"), Sleep("Sleep"), Steps("Steps") }

/** This person's own averages in three parts of the cycle. Describes what was measured and predicts nothing. */
data class BodyRow(val measure: Measure, val period: Double?, val before: Double?, val after: Double?)

/** [top] holds up to three moods and how many of the [days] had each. */
data class MoodPart(val days: Int, val top: List<Pair<String, Int>>)

object BodyPatterns {
    private const val LAST = 6
    /** Fewer days than this says more about one bad night than about the cycle. */
    private const val ENOUGH = 6

    /** Days of the last 6 counted cycles and the current one: period, after it until ovulation, and after ovulation. */
    internal fun parts(data: OryviData, today: LocalDate): List<List<LocalDate>>? {
        if (!data.settings.situation.hasPhases) return null
        val cycles = CycleEngine.pastCycles(data, today).filter { it.status == CycleStatus.Counted }.takeLast(LAST)
        val now = CycleEngine.state(data, today)
        val parts = List(3) { mutableListOf<LocalDate>() }
        fun sort(start: LocalDate, bleed: Int, ovulation: Int, length: Int) { for (i in 1..length) parts[if (i <= bleed) 0 else if (i <= ovulation) 1 else 2] += start.plusDays(i - 1L) }
        for (c in cycles) {
            val seen = Signs.ovulation(data.logs, c.start, c.start.plusDays(c.length - 1L))
            sort(c.start, c.bleedDays, seen?.let { (it.date.toEpochDay() - c.start.toEpochDay() + 1).toInt() } ?: LengthModel.ovulationDay(c.length), c.length)
        }
        if (now != null && now.timing is Timing.Expected) sort(now.cycleStart, now.periodLength, now.ovulationDay, now.day)
        return parts
    }

    /** Which moods come up most in each part. Null for a part with too few moods logged to say. */
    fun moods(data: OryviData, today: LocalDate): List<MoodPart?> {
        val all = parts(data, today).orEmpty().map { days -> days.mapNotNull { data.logs[it]?.mood } }
        return all.map { m -> if (m.size < ENOUGH) null else MoodPart(m.size, m.groupingBy { it }.eachCount().entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key }).take(3).map { it.key to it.value }) }
            .let { if (it.count { p -> p != null } >= 2) it else emptyList() }
    }

    fun find(data: OryviData, today: LocalDate): List<BodyRow> {
        val parts = parts(data, today) ?: return emptyList()
        return Measure.entries.mapNotNull { m ->
            fun mean(days: List<LocalDate>) = days.mapNotNull { d ->
                when (m) {
                    Measure.Heart -> data.body[d]?.heart?.toDouble(); Measure.Skin -> data.body[d]?.skin; Measure.Waking -> data.logs[d]?.temperature
                    Measure.Sleep -> data.body[d]?.sleep?.toDouble(); Measure.Steps -> data.body[d]?.steps?.toDouble()
                }
            }.takeIf { it.size >= ENOUGH }?.average()
            BodyRow(m, mean(parts[0]), mean(parts[1]), mean(parts[2])).takeIf { listOfNotNull(it.period, it.before, it.after).size >= 2 }
        }
    }
}
