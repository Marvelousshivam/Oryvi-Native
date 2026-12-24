package space.oryvi.app

import space.oryvi.core.*
import java.time.LocalDate
import kotlin.math.roundToInt

/** Someone to test with: a different person for every seed, so the phone doesn't always see the same history. */
internal class Person(val about: String, val data: OryviData)

internal object People {
    private enum class Kind(val mean: Double, val between: Double, val within: Double) {
        Steady(28.5, 2.0, 1.2), Ordinary(29.3, 3.7, 2.8), Irregular(33.0, 6.0, 7.0), Pmos(36.0, 7.0, 9.0), Forgetful(29.3, 3.7, 2.8), JustStarted(29.0, 3.0, 3.0), Teenager(31.0, 4.0, 5.0), Pill(28.0, 0.0, .7),
    }

    /** A made-up person. Averages and swings follow the kinds of people in LifeSimulationTest. */
    fun madeUp(seed: Long, today: LocalDate): Person {
        val r = java.util.Random(seed * 31 + 7); r.nextInt()
        val k = Kind.entries[r.nextInt(Kind.entries.size)]
        val mean = (k.mean + r.nextGaussian() * k.between).coerceIn(20.0, 70.0)
        val usual = SYMPTOMS.shuffled(r).take(1 + r.nextInt(4)); val low = MOODS[r.nextInt(MOODS.size)]
        val signs = r.nextInt(3) == 0
        val settings = CycleSettings(
            typicalCycle = if (r.nextBoolean()) mean.roundToInt() else null,
            regularity = when (k) { Kind.Irregular, Kind.Pmos -> listOf(Regularity.Varies, null)[r.nextInt(2)]; Kind.Steady -> Regularity.Regular; else -> null },
            age = if (k == Kind.Teenager) AgeBand.Under18 else (AgeBand.entries - AgeBand.Under18 + null)[r.nextInt(5)],
            goal = if (k == Kind.Teenager) Goal.Timing else (Goal.entries + null)[r.nextInt(5)],
            situation = if (k == Kind.Pill) Situation.HormonalContraception else Situation.None,
            conditions = if (k == Kind.Pmos) setOf(Condition.Pmos) else emptySet(), signs = signs,
        )
        var d = OryviData(settings = settings)
        val cycles = if (k == Kind.JustStarted) 1 + r.nextInt(2) else 3 + r.nextInt(16)
        val lengths = List(cycles) { (mean + r.nextGaussian() * k.within).roundToInt().coerceIn(15, 90) }
        // Anywhere in the current cycle, now and then well past the usual length.
        var start = today.minusDays(r.nextInt((mean * 1.25).toInt()).toLong() + lengths.dropLast(1).sum())
        for ((n, length) in lengths.withIndex()) {
            val forgot = k == Kind.Forgetful && n in 1 until cycles - 1 && r.nextInt(5) == 0
            val bleed = 2 + r.nextInt(6)
            if (!forgot) for (i in 0 until bleed) d = d.withLog(start.plusDays(i.toLong()), DayLog(if (i in 1..2) Flow.Heavy else Flow.entries[1 + r.nextInt(2)], if (i < 2) usual.toSet() else emptySet(), if (r.nextBoolean()) low else null))
            for (i in bleed until length) {
                val day = start.plusDays(i.toLong())
                if (r.nextInt(5) == 0) d = d.withLog(day, DayLog(symptoms = if (length - i < 5) usual.toSet() else setOf(SYMPTOMS[r.nextInt(SYMPTOMS.size)]), mood = MOODS[r.nextInt(MOODS.size)], note = if (r.nextInt(6) == 0) "Slept badly, long day, felt better after a walk." else ""))
                if (signs && r.nextInt(3) != 0) d = d.withLog(day, d.draft(day).copy(temperature = ((36.4 + (if (length - i < 14) .3 else .0) + r.nextInt(3) * .05) * 100).roundToInt() / 100.0))
            }
            start = start.plusDays(length.toLong())
        }
        return Person("made up, $k", d.copy(logs = d.logs.filterKeys { !it.isAfter(today) }))
    }

    /**
     * Real cycles, if this laptop has the study data: see app/build.gradle.kts. Lengths and flow are as recorded.
     * The dates are moved so the last cycle is still going on today.
     */
    fun real(text: String, seed: Long, today: LocalDate): Person {
        val cycles = cycles(text); var d = OryviData(settings = settings(text))
        var start = today.minusDays(java.util.Random(seed).nextInt(cycles.last().first).toLong()).minusDays(cycles.dropLast(1).sumOf { it.first }.toLong())
        for ((length, flow) in cycles) {
            d = bleed(d, start, flow, 0, today)
            start = start.plusDays(length.toLong())
        }
        return Person("real cycles, ${cycles.size} of them", d)
    }
    /** Length and flow of each cycle, oldest first. */
    fun cycles(text: String): List<Pair<Int, List<Int>>> = text.substringAfter("x").split("_").map { it.split(".").let { (l, f) -> l.toInt() to f.map(Char::digitToInt) } }
    fun settings(text: String) = CycleSettings(age = when (text.substringBefore("x").toIntOrNull()) { null -> null; in 0..24 -> AgeBand.From18; in 25..34 -> AgeBand.From25; in 35..44 -> AgeBand.From35; else -> AgeBand.From45 })
    /** Adds the bleeding days of a cycle that began on [start], from day [from] on and never after [last]. */
    fun bleed(to: OryviData, start: LocalDate, flow: List<Int>, from: Int, last: LocalDate = LocalDate.now()): OryviData {
        var d = to
        flow.forEachIndexed { i, f -> val day = start.plusDays(i.toLong()); if (i >= from && !day.isAfter(last)) d = d.withLog(day, DayLog(Flow.entries[f.coerceIn(1, 3)])) }
        return d
    }
}
