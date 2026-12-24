package space.oryvi.core

import kotlinx.serialization.json.*
import java.time.LocalDate
import java.time.temporal.ChronoUnit.DAYS

/**
 * Reads period history from other apps: a list of dates, most spreadsheets, or a JSON file.
 * It works from general clues rather than any one app's format, so what it found is always shown before it's added.
 */
object History {
    class Found(
        val logs: Map<LocalDate, DayLog>,
        /** Rows or dates that made no sense or are in the future. */
        val skipped: Int,
    ) {
        val periods: List<Period> = CycleEngine.periods(OryviData(logs))
    }

    private val MONTHS = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")
    private val DATE = Regex("""(?<![\d.])(?:(\d{4})[-/.](\d{1,2})[-/.](\d{1,2})|(\d{1,2})[-/.](\d{1,2})[-/.](\d{4}|\d{2})|(\d{1,2})(?:st|nd|rd|th)?[ -]([A-Za-z]{3,9})\.?,?[ -](\d{4})|([A-Za-z]{3,9})\.? (\d{1,2})(?:st|nd|rd|th)?,? (\d{4}))(?!\d)""")
    private val BLEEDING = Regex("bleed|flow|period|menstru|menses", RegexOption.IGNORE_CASE)

    /** A file as it came, zipped or not. From a zip, the file with the most periods is used. */
    fun read(bytes: ByteArray, today: LocalDate): Found {
        val inside = OtherApps.unzip(bytes) ?: return read(bytes.toString(Charsets.UTF_8), today)
        return requireNotNull(inside.mapNotNull { runCatching { read(it, today) }.getOrNull() }.maxByOrNull { it.periods.size }) { "No period dates found" }
    }
    /** True when [bytes] is a zip that needs a password first. */
    fun locked(bytes: ByteArray): Boolean = try { OtherApps.unzip(bytes); false } catch (e: OtherApps.Locked) { true } catch (e: Exception) { false }

    /** Throws when nothing in [text] looks like a period. */
    fun read(text: String, today: LocalDate): Found {
        val clean = text.removePrefix("\uFEFF").trim()
        runCatching { Csv.import(clean) }.getOrNull()?.let { return Found(it.logs.filterKeys { d -> !d.isAfter(today) }, it.skipped) }
        // Every date in a JSON file could be anything, so it's never read as a plain list.
        val found = if (clean.startsWith("{") || clean.startsWith("[")) requireNotNull(json(clean, today)) { "No period dates found" }
            else OtherApps.drip(clean, today) ?: table(clean, today) ?: list(clean, today)
        require(found.periods.isNotEmpty()) { "No period dates found" }
        return found
    }

    /** Works out whether 3/4/2026 is 3 April or 4 March from all the dates together. */
    private class Reader(texts: List<String>) {
        private val dayFirst: Boolean
        init {
            val plain = texts.flatMap { DATE.findAll(it) }.filter { it.groupValues[4].isNotEmpty() }.map { it.groupValues }
            dayFirst = when {
                plain.any { it[4].toInt() > 12 } -> true
                plain.any { it[5].toInt() > 12 } -> false
                // Either could be right, so take the one whose gaps look more like cycles. Day first wins a tie.
                else -> sensible(plain.mapNotNull { date(it[6], it[5], it[4]) }) >= sensible(plain.mapNotNull { date(it[6], it[4], it[5]) })
            }
        }
        private fun sensible(d: List<LocalDate>) = d.sorted().zipWithNext().count { (a, b) -> DAYS.between(a, b) in 1..60 }

        fun one(m: MatchResult): LocalDate? {
            val g = m.groupValues
            return when {
                g[1].isNotEmpty() -> date(g[1], g[2], g[3])
                g[4].isNotEmpty() -> if (dayFirst) date(g[6], g[5], g[4]) else date(g[6], g[4], g[5])
                g[7].isNotEmpty() -> date(g[9], month(g[8]), g[7])
                else -> date(g[12], month(g[10]), g[11])
            }
        }
        fun first(s: String): LocalDate? = DATE.find(s)?.let(::one)
        private fun month(s: String) = (MONTHS.indexOf(s.take(3).lowercase()) + 1).toString()
        private fun date(y: String, m: String, d: String) = runCatching { LocalDate.of(y.toInt().let { if (it < 100) 2000 + it else it }, m.toInt(), d.toInt()) }.getOrNull()
    }

    private class Building(val today: LocalDate) {
        val logs = sortedMapOf<LocalDate, DayLog>(); var skipped = 0
        fun add(d: LocalDate?, flow: Flow) { if (d == null || d.isAfter(today) || d.isBefore(today.minusYears(60))) skipped++ else logs[d] = DayLog(listOfNotNull(logs[d]?.flow, flow).max()) }
        fun done() = Found(logs, skipped)
    }

    /** A plain list. Each date is a bleeding day, usually the first one. */
    private fun list(text: String, today: LocalDate): Found {
        val r = Reader(listOf(text)); val out = Building(today)
        DATE.findAll(text).forEach { out.add(r.one(it), Flow.Medium) }
        return out.done()
    }

    private fun flow(s: String): Flow? {
        val t = s.trim().lowercase()
        return when {
            t.isEmpty() || t in setOf("0", "0.0", "false", "no", "none", "null", "-") || "no flow" in t || "not " in t || "none" in t -> null
            "spot" in t -> Flow.Spotting
            "heavy" in t || "strong" in t -> Flow.Heavy
            "light" in t || "low" in t && "flow" !in t -> Flow.Light
            t.toDoubleOrNull() != null -> t.toDouble().let { if (it < 1.5) Flow.Light else if (it < 2.5) Flow.Medium else Flow.Heavy }
            else -> Flow.Medium
        }
    }

    private fun table(text: String, today: LocalDate): Found? {
        val head = text.lineSequence().first()
        val mark = listOf(',', ';', '\t').maxBy { c -> head.count { it == c } }
        if (head.none { it == mark } || DATE.containsMatchIn(head)) return null
        val rows = Csv.parse(text, mark).filter { r -> r.any { it.isNotBlank() } }
        val names = rows[0].map { it.trim().lowercase() }
        fun column(vararg words: String) = names.indexOfFirst { n -> words.any { it in n } }.takeIf { it >= 0 }
        val start = column("start"); val end = column("end"); val day = column("date", "day") ?: start ?: return null
        val bleed = names.indices.firstOrNull { it != day && it != start && it != end && BLEEDING.containsMatchIn(names[it]) && "length" !in names[it] && "exclude" !in names[it] }
        val r = Reader(rows.drop(1).map { it.getOrElse(start ?: day) { "" } }); val out = Building(today)
        for (row in rows.drop(1)) {
            fun cell(i: Int) = row.getOrElse(i) { "" }
            if (start != null && end != null) {
                val a = r.first(cell(start)); val b = r.first(cell(end)) ?: a
                // Longer than two weeks is a whole cycle, not a period, so only its first day is safe to use.
                if (a == null || b!!.isBefore(a)) { out.skipped++; continue }
                val last = if (DAYS.between(a, b) > 14) a else b
                var d: LocalDate = a; while (!d.isAfter(last)) { out.add(d, Flow.Medium); d = d.plusDays(1) }
            } else {
                val f = if (bleed == null) Flow.Medium else flow(cell(bleed)) ?: continue
                out.add(r.first(cell(start ?: day)), f)
            }
        }
        return out.done()
    }

    private fun json(text: String, today: LocalDate): Found? {
        val root = runCatching { Json.parseToJsonElement(text) }.getOrNull() ?: return null
        OtherApps.json(root, today)?.let { return it }
        val hits = mutableListOf<Pair<String, Flow>>()
        /** Looks for objects that hold a date and mention bleeding, whatever the app calls them. */
        fun walk(e: JsonElement, about: String) {
            when (e) {
                is JsonArray -> e.forEach { walk(it, about) }
                is JsonObject -> {
                    val simple = e.entries.mapNotNull { (k, v) -> (v as? JsonPrimitive)?.contentOrNull?.let { k to it } }
                    val date = simple.firstOrNull { (k, v) -> !k.contains("creat", true) && !k.contains("updat", true) && DATE.containsMatchIn(v) }?.second
                    val word = simple.firstOrNull { (k, v) -> !DATE.containsMatchIn(v) && (BLEEDING.containsMatchIn(k) || BLEEDING.containsMatchIn(v)) }
                    val inside = e.entries.filter { it.value !is JsonPrimitive }.flatMap { words(it.value) }
                    if (date != null && (word != null || BLEEDING.containsMatchIn(about) || e.keys.any(BLEEDING::containsMatchIn))) {
                        val level = simple.map { it.second }.plus(inside).filterNot(DATE::containsMatchIn).firstOrNull { Regex("spot|light|medium|heavy", RegexOption.IGNORE_CASE).containsMatchIn(it) }
                        val value = level ?: word?.let { (k, v) -> if (BLEEDING.containsMatchIn(k)) v else "medium" } ?: "medium"
                        flow(value)?.let { hits += date to it }
                    } else for ((k, v) in e) walk(v, if (BLEEDING.containsMatchIn(k)) k else about)
                }
                else -> Unit
            }
        }
        walk(root, "")
        if (hits.isEmpty()) return null
        val r = Reader(hits.map { it.first }); val out = Building(today)
        hits.forEach { (d, f) -> out.add(r.first(d), f) }
        return out.done()
    }
    private fun words(e: JsonElement): List<String> = when (e) { is JsonPrimitive -> listOfNotNull(e.contentOrNull); is JsonArray -> e.flatMap(::words); is JsonObject -> e.values.flatMap(::words) }
}
