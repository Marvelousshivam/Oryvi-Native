package space.oryvi.core

import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest
import java.time.LocalDate
import java.time.temporal.ChronoUnit.DAYS
import java.util.Random
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * The untouched test of version 3, on the mcPHASES dataset. The plan is research/plan-mcphases.md, written before anyone here opened the data.
 * Runs only when ORYVI_OUTSIDE names the folder that holds the dataset. It stops if the frozen code has changed.
 * It writes totals only: no row, no person, and nothing about fewer than [FEW] people.
 */
class OutsideTest {
    /** One finished cycle: whose it was, how many were known before it, and what the app had said on its first day. */
    private class Seen(val person: String, val known: Int, val length: Int, val low: Int, val middle: Int, val high: Int, val before: List<Int>, val holes: Boolean) { val inside get() = length in low..high }
    private class Read(val seen: List<Seen>, val overdue: List<Pair<String, Int>>, val open: Int, val unsure: Int, val people: Int, val stretches: Int)

    @Test fun run() {
        val folder = System.getenv("ORYVI_OUTSIDE"); assumeTrue(folder != null)
        assertEquals("The frozen code has changed, so this would not be the planned test. Run it from the tagged version, or write a new plan.", emptyList<String>(), changed())
        val text = report(File(folder!!), columns())
        File(System.getenv("ORYVI_OUTSIDE_OUT") ?: "mcphases-result.md").appendText(text + "\n"); println("OUTSIDE done")
    }

    /** The whole path, on a made-up dataset with the same layout, where every answer can be checked by hand. */
    @Test fun readsTheLayout() {
        val dir = kotlin.io.path.createTempDirectory("outside").toFile()
        try {
            val rows = StringBuilder("id,study_interval,day_in_study,is_weekend,phase,lh\n")
            fun person(id: Int, interval: Int, from: Int, lengths: List<Int>, lead: Int, tail: Int, skip: IntRange = IntRange.EMPTY) {
                var d = from; fun row(p: String) { if (d !in skip) rows.append("$id,$interval,$d,False,$p,\"1,5\"\n"); d++ }
                repeat(lead) { row("Luteal") }
                for (l in lengths) for (i in 0 until l) row(if (i < 5) "Menstrual" else if (i < 12) "Follicular" else if (i < 17) "Fertility" else "Luteal")
                for (i in 0 until tail) row(if (i < 5) "Menstrual" else "Follicular")
            }
            for (id in 1..6) person(id, 2022, 1, listOf(28, 30), 4, 10)
            person(7, 2022, 1, listOf(29, 31), 0, 60)                    // starts mid-period, so its first start can't be trusted; its last cycle is long overdue
            person(8, 2022, 1, listOf(28, 28), 3, 8, 20..27)             // eight days missing inside the first cycle
            person(1, 2024, 905, listOf(27), 5, 6)                        // back two years later: a history of its own
            File(dir, "hormones_and_selfreport.csv").writeText(rows.toString())
            val r = read(dir, CycleSettings(), null)
            assertEquals(8, r.people); assertEquals(9, r.stretches); assertEquals(1, r.unsure)
            assertEquals(6 * 2 + 1 + 2 + 1, r.seen.size); assertEquals(1, r.seen.count { it.holes }); assertEquals(listOf("7"), r.overdue.map { it.first })
            assertEquals(listOf(28, 30), r.seen.filter { it.person == "3" }.map { it.length }); assertEquals(listOf(0, 1), r.seen.filter { it.person == "3" }.map { it.known })
            // Nothing known: the range everyone starts with.
            val first = CycleEngine.state(OryviData(settings = CycleSettings(knownStarts = setOf(LocalDate.of(2024, 1, 1)))), LocalDate.of(2024, 1, 1))!!
            assertEquals(DAYS.between(LocalDate.of(2024, 1, 1), first.nextPeriodRange.end).toInt(), r.seen.first { it.person == "1" }.high)
            val text = report(dir, emptyMap()); assertTrue(text, "15 finished cycles" in text); assertFalse("A person's id must never appear", Regex("person\\D*\\d").containsMatchIn(text))
        } finally { dir.deleteRecursively() }
    }

    private fun report(folder: File, columns: Map<String, String>): String {
        val out = StringBuilder("## Run on ${LocalDate.now()}\n\nMade by `OutsideTest.kt` from the frozen code, following `plan-mcphases.md`. Totals only.\n\n")
        val main = read(folder, CycleSettings(), null); val clean = main.seen.filter { !it.holes }
        out.append("${main.people} people, ${main.stretches} stretches of tracking, ${main.seen.size} finished cycles. ${main.unsure} stretches began in the middle of a period, so that start was left out. ")
        out.append("${main.seen.size - clean.size} finished cycles had 5 or more days in a row with no record and are left out below. ${main.open} cycles were still unfinished at the end.\n\n**${clean.size} finished cycles are used.**\n\n")
        out.append("| Which cycles | People | Cycles | Inside the range (aim 80%) | Width, days | Average miss, days | RMSE, days | Interval score |\n|---|---|---|---|---|---|---|---|\n")
        out.append(row("**Main result:** all, app told nothing", clean))
        out.append(row("Nothing known yet", clean.filter { it.known == 0 })); out.append(row("At least 1 cycle known", clean.filter { it.known >= 1 }))
        out.append(row("Also those with days missing", main.seen))
        val worst = clean.map { it.person to it.inside } + main.overdue.map { it.first to false }
        out.append("| Also unfinished cycles already past the range, counted as outside | ${worst.map { it.first }.toSet().size} | ${worst.size} | ${share(worst)} | | | | |\n")
        val people = columns["people_file"]?.ifEmpty { null }?.let { File(folder, it) }?.takeIf { it.exists() }?.let { table(it) }
        val born = columns["birth_year"].orEmpty(); val regular = columns["regular"].orEmpty(); val odd = columns["irregular_value"].orEmpty()
        if (people != null && born.isNotEmpty()) out.append(row("App told the age group", read(folder, CycleSettings()) { id, year -> people[id]?.get(born)?.toDoubleOrNull()?.let { band(year - it.toInt()) } }.seen.filter { !it.holes }))
        else out.append("| App told the age group | not run: no birth year column was named | | | | | | |\n")
        if (people != null && regular.isNotEmpty()) {
            val who = people.filterValues { it[regular].equals(odd, ignoreCase = true) }.keys
            out.append(row("Said they are irregular, app not told", clean.filter { it.person in who }))
            out.append(row("Said they are irregular, app told \"varies a lot\"", read(folder, CycleSettings(regularity = Regularity.Varies), null).seen.filter { !it.holes && it.person in who }))
            out.append(row("Said they are regular", clean.filter { it.person !in who }))
        } else out.append("| Said they are irregular, app told or not | not run: no such column was named | | | | | | |\n")
        out.append("\nCompared with simple rules, at least 1 cycle known:\n\n| Rule | Average miss, days | RMSE, days | This method's average miss minus the rule's |\n|---|---|---|---|\n")
        val later = clean.filter { it.known >= 1 }
        for ((name, rule) in listOf<Pair<String, (Seen) -> Double>>("Always 28 days" to { _ -> 28.0 }, "Last cycle" to { s -> s.before.last().toDouble() }, "Average of last 6" to { s -> Math.rint(s.before.takeLast(6).average()) }, "Median of last 6" to { s -> Math.rint(median(s.before.takeLast(6))) }))
            if (enough(later)) out.append("| $name | ${ci(later) { abs(it.length - rule(it)) }} | ${ci(later, ::sqrt) { (it.length - rule(it)).let { e -> e * e } }} | ${ci(later) { abs(it.length - it.middle) - abs(it.length - rule(it)) }} |\n")
        out.append("\n**Verdict, by the rule fixed in the plan:** ${verdict(clean)}\n")
        return out.toString()
    }

    private fun verdict(s: List<Seen>): String { val (_, a, b) = boot(s, { it }) { if (it.inside) 100.0 else 0.0 }; return when { b < 80 -> "the range is too narrow here, because the whole interval is under 80%."; a > 80 -> "the range is too wide here, because the whole interval is over 80%."; else -> "the result agrees with the 80% promise, as far as this many cycles can tell." } }
    private fun enough(s: List<Seen>) = s.map { it.person }.toSet().size >= FEW
    private fun row(name: String, s: List<Seen>) = if (!enough(s)) "| $name | under $FEW people, so not shown | | | | | | |\n" else
        "| $name | ${s.map { it.person }.toSet().size} | ${s.size} | ${share(s.map { it.person to it.inside })} | ${ci(s) { it.high - it.low + 1.0 }} | ${ci(s) { abs(it.length - it.middle).toDouble() }} | " +
            "${ci(s, ::sqrt) { (it.length - it.middle).toDouble().let { e -> e * e } }} | ${ci(s) { it.high - it.low + 10.0 * maxOf(it.low - it.length, it.length - it.high, 0) }} |\n"
    private fun share(s: List<Pair<String, Boolean>>) = ci(s.map { Seen(it.first, 0, if (it.second) 1 else 0, 1, 1, 1, emptyList(), false) }, digits = 0) { if (it.inside) 100.0 else 0.0 }.replace(" (", "% (")
    private fun ci(s: List<Seen>, then: (Double) -> Double = { it }, digits: Int = 2, value: (Seen) -> Double) = boot(s, then, value).let { (m, a, b) -> "%.${digits}f (%.${digits}f to %.${digits}f)".format(m, a, b) }

    /** An average with its 95% interval from drawing people, not cycles, 2,000 times. */
    private fun boot(s: List<Seen>, then: (Double) -> Double, value: (Seen) -> Double): Triple<Double, Double, Double> {
        val people = s.groupBy { it.person }.values.map { p -> p.sumOf(value) to p.size }; val r = Random(3)
        val draws = DoubleArray(2000) { var sum = 0.0; var n = 0; repeat(people.size) { val p = people[r.nextInt(people.size)]; sum += p.first; n += p.second }; then(sum / n) }.also { it.sort() }
        return Triple(then(people.sumOf { it.first } / people.sumOf { it.second }), draws[50], draws[1949])
    }
    private fun median(x: List<Int>): Double { val s = x.sorted(); val i = s.size / 2; return if (s.size % 2 == 1) s[i].toDouble() else (s[i - 1] + s[i]) / 2.0 }
    private fun band(age: Int) = when { age < 18 -> AgeBand.Under18; age < 25 -> AgeBand.From18; age < 35 -> AgeBand.From25; age < 45 -> AgeBand.From35; else -> AgeBand.From45 }

    /** Turns the days labelled as period days into logs, lets the app itself decide where periods begin, and asks it for a prediction on each first day. */
    private fun read(folder: File, settings: CycleSettings, age: ((String, Int) -> AgeBand?)?): Read {
        val rows = csv(File(folder, "hormones_and_selfreport.csv")); val head = rows.first().map { it.trim().trimStart('\uFEFF') }
        fun at(name: String) = head.indexOf(name).also { check(it >= 0) { "The column $name is missing" } }
        val id = at("id"); val interval = at("study_interval"); val day = at("day_in_study"); val phase = at("phase"); val zero = LocalDate.of(2024, 1, 1)
        val seen = mutableListOf<Seen>(); val overdue = mutableListOf<Pair<String, Int>>(); var open = 0; var unsure = 0; var stretches = 0; val people = mutableSetOf<String>()
        for ((key, own) in rows.drop(1).filter { it.size > phase }.groupBy { it[id].trim() to it[interval].trim() }) {
            val labels = own.mapNotNull { r -> r[day].trim().toDoubleOrNull()?.toInt()?.let { d -> r[phase].trim().takeIf { it.isNotEmpty() && !it.equals("nan", true) }?.let { d to it } } }.toMap().toSortedMap()
            if (labels.isEmpty()) continue
            people += key.first; stretches++
            val from = labels.firstKey(); fun date(d: Int) = zero.plusDays((d - from).toLong())
            val logs = labels.filterValues { it.equals("Menstrual", true) }.keys.associate { date(it) to DayLog(Flow.Medium) }
            var starts = CycleEngine.periods(OryviData(logs = logs)).map { DAYS.between(zero, it.start).toInt() + from }
            // A start counts only if one of the three days before it was recorded as something else. Otherwise the period may have begun earlier.
            starts.firstOrNull()?.let { s -> if ((1..3).none { labels[s - it] != null }) { starts = starts.drop(1); unsure++ } }
            val s0 = settings.copy(age = age?.invoke(key.first, key.second.toDoubleOrNull()?.toInt() ?: 0) ?: settings.age); val before = mutableListOf<Int>()
            for ((i, s) in starts.withIndex()) {
                val now = CycleEngine.state(OryviData(settings = s0.copy(knownStarts = starts.take(i + 1).map(::date).toSet())), date(s))!!
                fun len(d: LocalDate) = DAYS.between(date(s), d).toInt()
                val low = len(now.nextPeriodRange.start); val high = len(now.nextPeriodRange.end); val next = starts.getOrNull(i + 1)
                if (next == null) { open++; if (labels.lastKey() - s > high) overdue += key.first to i; continue }
                var run = 0; var holes = false; for (d in s until next) { run = if (labels[d] == null) run + 1 else 0; if (run >= 5) holes = true }
                seen += Seen(key.first, i, next - s, low, len(now.nextPeriod), high, before.toList(), holes); before += next - s
            }
        }
        return Read(seen, overdue, open, unsure, people.size, stretches)
    }

    private fun table(f: File): Map<String, Map<String, String>> { val r = csv(f); val h = r.first().map { it.trim().trimStart('\uFEFF') }; return r.drop(1).filter { it.size >= h.size }.associate { x -> x[h.indexOf("id")].trim() to h.indices.associate { h[it] to x[it].trim() } } }
    private fun csv(f: File): List<List<String>> = f.useLines { lines -> lines.filter { it.isNotBlank() }.map { l ->
        val out = mutableListOf<String>(); val b = StringBuilder(); var q = false
        for (c in l) when { c == '"' -> q = !q; c == ',' && !q -> { out += b.toString(); b.clear() }; else -> b.append(c) }
        out += b.toString(); out
    }.toList() }

    private fun research(): File? = listOf(File("research"), File("../research")).firstOrNull { it.isDirectory }
    private fun columns(): Map<String, String> = research()?.let { File(it, "outside-columns.txt") }?.takeIf { it.exists() }?.readLines().orEmpty().filter { '=' in it && !it.startsWith("#") }.associate { it.substringBefore('=').trim() to it.substringAfter('=').trim() }
    /** Files whose contents no longer match research/frozen-v3.txt. Line endings don't count. */
    private fun changed(): List<String> {
        val base = research() ?: return listOf("the research folder is missing"); val list = File(base, "frozen-v3.txt").takeIf { it.exists() } ?: return listOf("frozen-v3.txt is missing")
        return list.readLines().filter { it.length > 66 && !it.startsWith("#") }.mapNotNull { l ->
            val f = File(base.absoluteFile.parentFile, l.substring(66)); val text = if (f.exists()) f.readText().replace("\r", "") else ""
            l.substring(66).takeIf { MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { b -> "%02x".format(b) } != l.substring(0, 64) }
        }
    }
    private companion object { const val FEW = 5 }
}
