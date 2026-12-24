package space.oryvi.core

import java.time.LocalDate

/** Plain spreadsheet export and import. Not encrypted: the app must say so before saving one. */
object Csv {
    private const val HEADER = "date,flow,mood,symptoms,note,pain,medicines,temperature,ovulation test,discharge,sex,sex drive"
    /** Files saved before the last columns were added. */
    private val OLD_HEADERS = setOf("date,flow,mood,symptoms,note", "date,flow,mood,symptoms,note,pain,medicines", "date,flow,mood,symptoms,note,pain,medicines,temperature,ovulation test")

    fun export(data: OryviData): String = buildString {
        append(HEADER).append("\r\n")
        for ((date, log) in data.logs.toSortedMap())
            append(listOf(date.toString(), log.flow?.label.orEmpty(), log.mood.orEmpty(), log.symptoms.sorted().joinToString("; "), log.note, log.pain?.toString().orEmpty(), log.taken.sorted().joinToString("; "), log.temperature?.toString().orEmpty(), log.ovulationTest?.let { if (it) "positive" else "negative" }.orEmpty(), log.discharge?.label.orEmpty(), log.sex?.label.orEmpty(), log.drive?.label.orEmpty()).joinToString(",", transform = ::quote)).append("\r\n")
    }

    class Result(val logs: Map<LocalDate, DayLog>, val skipped: Int)

    /** Reads files made by [export]. Rows it can't understand are counted, never guessed. */
    fun import(text: String): Result {
        val rows = parse(text.removePrefix("\uFEFF")).filter { r -> r.any { it.isNotBlank() } }
        val header = rows.firstOrNull()?.joinToString(",")?.trim()?.lowercase()
        require(header == HEADER || header in OLD_HEADERS) { "This isn't an Oryvi spreadsheet" }
        val columns = rows[0].size
        val out = sortedMapOf<LocalDate, DayLog>(); var skipped = 0
        for (r in rows.drop(1)) {
            val date = runCatching { LocalDate.parse(r[0].trim()) }.getOrNull()
            val flow = Flow.entries.firstOrNull { it.label.equals(r.getOrElse(1) { "" }.trim(), true) }
            val painText = r.getOrElse(5) { "" }.trim(); val pain = painText.toIntOrNull()?.takeIf { it in 0..10 }
            if (date == null || r.size != columns || flow == null && r[1].isNotBlank() || pain == null && painText.isNotEmpty()) { skipped++; continue }
            val log = DayLog(flow, names(r[3]), r[2].trim().ifEmpty { null }, r[4], pain, names(r.getOrElse(6) { "" }), r.getOrElse(7) { "" }.trim().toDoubleOrNull()?.takeIf { it in 34.0..42.0 }, when (r.getOrElse(8) { "" }.trim().lowercase()) { "positive" -> true; "negative" -> false; else -> null },
                Discharge.entries.firstOrNull { it.label.equals(r.getOrElse(9) { "" }.trim(), true) }, Sex.entries.firstOrNull { it.label.equals(r.getOrElse(10) { "" }.trim(), true) }, Drive.entries.firstOrNull { it.label.equals(r.getOrElse(11) { "" }.trim(), true) })
            if (!log.isEmpty) out[date] = log
        }
        return Result(out, skipped)
    }

    private fun names(s: String) = s.split(";").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    private fun quote(s: String) = if (s.any { it in ",\"\r\n" }) "\"" + s.replace("\"", "\"\"") + "\"" else s

    internal fun parse(text: String, mark: Char = ','): List<List<String>> {
        val rows = mutableListOf<List<String>>(); var row = mutableListOf<String>(); val cell = StringBuilder(); var quoted = false; var i = 0
        fun endCell() { row += cell.toString(); cell.clear() }
        fun endRow() { endCell(); rows += row; row = mutableListOf() }
        while (i < text.length) {
            val c = text[i]
            when {
                quoted && c == '"' && text.getOrNull(i + 1) == '"' -> { cell.append('"'); i++ }
                c == '"' -> quoted = !quoted
                quoted -> cell.append(c)
                c == mark -> endCell()
                c == '\n' -> endRow()
                c == '\r' -> Unit
                else -> cell.append(c)
            }
            i++
        }
        if (cell.isNotEmpty() || row.isNotEmpty()) endRow()
        return rows
    }
}
