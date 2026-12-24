package space.oryvi.core

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/** One page of plain facts to take to a doctor. Notes, moods and sex go in only if the person adds them. */
object Summary {
    class Section(val title: String, val lines: List<String>)

    /** What can be put in or left out. Dates and cycle lengths are always there. */
    enum class Part(val label: String) { Symptoms("Symptoms"), Pain("Pain"), Medicines("Medicines"), Signs("Ovulation"), Discharge("Discharge"), Moods("Moods"), Sex("Sex"), Notes("Notes") }
    val usual = setOf(Part.Symptoms, Part.Pain, Part.Medicines, Part.Signs, Part.Discharge)

    private val date = DateTimeFormatter.ofPattern("d MMM yyyy")
    private fun days(n: Int) = if (n == 1) "1 day" else "$n days"

    fun build(data: OryviData, today: LocalDate, parts: Set<Part> = usual): List<Section> {
        val year = data.logs.filterKeys { !it.isBefore(today.minusYears(1)) && !it.isAfter(today) }.toSortedMap()
        val s = data.settings
        val past = CycleEngine.pastCycles(data, today).takeLast(12)
        val counted = past.filter { it.status == CycleStatus.Counted }
        val periods = CycleEngine.periods(data, today)
        val overview = buildList {
            periods.lastOrNull()?.let { add("Last period started: ${it.start.format(date)}") }
            if (counted.isNotEmpty()) {
                add("Average cycle: ${days(counted.map { it.length }.average().roundToInt())}, from ${counted.size} recorded")
                add("Shortest and longest: ${counted.minOf { it.length }} and ${days(counted.maxOf { it.length })}")
            }
            if (past.isNotEmpty()) add("Average bleeding: ${days(past.map { it.bleedDays }.average().roundToInt())}")
            s.age?.let { add("Age: ${it.label.lowercase()}") }
            if (s.conditions.isNotEmpty()) add("Diagnosed with: ${s.conditions.sorted().joinToString { it.label }}")
            if (s.medicines.isNotEmpty() && Part.Medicines in parts) add("Medicines: ${s.medicines.map { it.name }.distinct().joinToString()}")
            val pain = data.logs.filterKeys { !it.isBefore(today.minusYears(1)) && !it.isAfter(today) }.values.mapNotNull { it.pain }
            if (pain.isNotEmpty() && Part.Pain in parts) add("Pain in the last year: scored on ${days(pain.size)}, highest ${pain.max()} out of 10, 7 or more on ${days(pain.count { it >= 7 })}")
            data.logs.filterKeys { !it.isBefore(today.minusYears(1)) && !it.isAfter(today) }.values.count { it.discharge == Discharge.Unusual }.let { if (it > 0 && Part.Discharge in parts) add("Unusual discharge in the last year: ${days(it)}") }
            s.birthControl?.let { add("Birth control: ${it.method.label.lowercase()}") }
            if (s.situation != Situation.None) add("Right now: ${s.situation.label.lowercase()}")
        }
        val cycles = past.reversed().map { c ->
            val logs = (0L until c.bleedDays).mapNotNull { data.logs[c.start.plusDays(it)]?.flow }
            val heavy = logs.count { it == Flow.Heavy }
            "${c.start.format(date)}: ${days(c.length)}, bleeding for ${days(c.bleedDays)}" + (if (heavy > 0) ", ${days(heavy)} heavy" else "") + (Signs.ovulation(data.logs.takeIf { Part.Signs in parts }.orEmpty(), c.start, c.start.plusDays(c.length - 1L))?.let { ", ovulation around day ${it.date.toEpochDay() - c.start.toEpochDay() + 1} by ${if (it.sign == Sign.Test) "test" else "temperature"}" } ?: "") + when (c.status) {
                CycleStatus.Counted -> ""
                CycleStatus.LeftOut -> " (left out of the average by me)"
                CycleStatus.MissedLog -> " (a period may not have been logged)"
            }
        }
        val from = past.firstOrNull()?.start ?: today.minusMonths(6)
        val symptoms = data.logs.filterKeys { !it.isBefore(from) && !it.isAfter(today) }.values.flatMap { it.symptoms }
            .groupingBy { it }.eachCount().entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key }).take(10)
            .map { (name, n) -> "$name: ${days(n)}" }
        val patterns = Patterns.find(data, today).map {
            "${it.symptom}: ${if (it.moment == Moment.During) "during the period" else "in the week before a period"}, in ${it.cycles} of the last ${it.outOf} cycles"
        }
        return listOf(
            Section("Overview", overview.ifEmpty { listOf("No periods logged yet") }),
            Section("Past cycles", cycles), 
            Section("Symptoms logged since ${from.format(date)}", if (Part.Symptoms in parts) symptoms else emptyList()), Section("Symptoms that repeat", if (Part.Symptoms in parts) patterns else emptyList()),
            Section("Moods in the last year", if (Part.Moods !in parts) emptyList() else year.values.mapNotNull { it.mood }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { "${it.key}: ${days(it.value)}" }),
            Section("Sex in the last year", if (Part.Sex !in parts) emptyList() else Sex.entries.mapNotNull { x -> year.values.count { it.sex == x }.takeIf { it > 0 }?.let { "${x.label}: logged on ${days(it)}" } }),
            Section("My notes, newest first", if (Part.Notes !in parts) emptyList() else year.entries.reversed().filter { it.value.note.isNotBlank() }.take(20).map { (d, l) -> "${d.format(date)}: ${l.note.trim()}" }),
        ).filter { it.lines.isNotEmpty() }
    }
}
