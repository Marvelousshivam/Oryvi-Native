package space.oryvi.core

import kotlinx.serialization.json.*
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.temporal.ChronoUnit.DAYS
import java.util.zip.ZipInputStream

/**
 * Files made by Clue, Flo and drip. The layouts were checked against Mensinator's importers (MIT, github.com/EmmaTellblom/Mensinator)
 * and drip's export. Anything not understood is left out, never guessed.
 */
internal object OtherApps {
    /** What their names mean here. Only words with one clear match. */
    private val SAME = mapOf(
        "cramps" to "Cramps", "period_cramps" to "Cramps", "headache" to "Headache", "breast_tenderness" to "Breast tenderness", "tender_breasts" to "Breast tenderness", "tenderbreasts" to "Breast tenderness",
        "lower_back" to "Back pain", "backache" to "Back pain", "nausea" to "Nausea", "nauseous" to "Nausea", "bloating" to "Bloating", "bloated" to "Bloating", "acne" to "Acne",
        "fatigue" to "Fatigue", "exhausted" to "Fatigue", "cravings" to "Cravings", "insomnia" to "Insomnia", "brain_fog" to "Brain fog", "mood_swings" to "Mood swings",
    )
    private val MOOD = mapOf(
        "happy" to "Happy", "calm" to "Calm", "balanced" to "Calm", "energetic" to "Energetic", "fully_energized" to "Energetic", "sad" to "Sad", "anxious" to "Anxious",
        "irritable" to "Irritable", "irritated" to "Irritable", "tired" to "Tired", "neutral" to "Neutral", "fine" to "Neutral",
    )
    private fun key(s: String) = s.trim().replace(Regex("(?<=[a-z])(?=[A-Z])"), "_").replace(Regex("[ -]"), "_").lowercase()

    private class Days(val today: LocalDate) {
        val logs = sortedMapOf<LocalDate, DayLog>(); var skipped = 0
        fun day(text: String?): LocalDate? = text?.take(10)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        fun on(d: LocalDate?, change: (DayLog) -> DayLog) {
            if (d == null || d.isAfter(today) || d.isBefore(today.minusYears(60))) { skipped++; return }
            val next = change(logs[d] ?: DayLog()); if (!next.isEmpty) logs[d] = next
        }
        fun flow(d: LocalDate?, f: Flow) = on(d) { it.copy(flow = listOfNotNull(it.flow, f).max()) }
        fun word(d: LocalDate?, w: String) { val k = key(w); SAME[k]?.let { s -> on(d) { it.copy(symptoms = it.symptoms + s) } } ?: MOOD[k]?.let { m -> on(d) { it.copy(mood = it.mood ?: m) } } }
        fun test(d: LocalDate?, positive: Boolean) = on(d) { it.copy(ovulationTest = positive || it.ovulationTest == true) }
        fun done() = History.Found(logs, skipped)
    }
    private fun JsonObject.text(k: String) = (this[k] as? JsonPrimitive)?.contentOrNull
    private fun options(e: JsonElement?): List<String> = when (e) {
        is JsonPrimitive -> listOfNotNull(e.contentOrNull); is JsonArray -> e.flatMap(::options)
        is JsonObject -> listOfNotNull(e.text("option")).ifEmpty { e.values.flatMap(::options) }; else -> emptyList()
    }
    private fun level(words: List<String>): Flow {
        val w = words.joinToString(" ").lowercase()
        return if ("spot" in w) Flow.Spotting else if ("heavy" in w) Flow.Heavy else if ("light" in w) Flow.Light else Flow.Medium
    }

    /** Null when the file isn't from Clue or Flo, so the general reader can try. */
    fun json(root: JsonElement, today: LocalDate): History.Found? = clue(root, today) ?: flo(root, today)

    /** One entry for each thing logged: {"date", "type", "value"}. */
    private fun clue(root: JsonElement, today: LocalDate): History.Found? {
        val all = (root as? JsonArray)?.map { it as? JsonObject ?: return null } ?: return null
        if (all.none { it.text("type") == "period" && it.text("date") != null && "value" in it }) return null
        val out = Days(today)
        for (e in all) {
            val d = out.day(e.text("date")); val said = options(e["value"])
            when (e.text("type")) {
                "period" -> out.flow(d, level(said))
                "spotting" -> out.flow(d, Flow.Spotting)
                "tests" -> for (o in said) if (o == "ovulation_positive") out.test(d, true) else if (o == "ovulation_negative") out.test(d, false)
                else -> said.forEach { out.word(d, it) }
            }
        }
        return out.done()
    }

    /** Whole periods with a start and an end, then single events. */
    private fun flo(root: JsonElement, today: LocalDate): History.Found? {
        val data = (root as? JsonObject)?.get("operationalData") as? JsonObject ?: return null
        val out = Days(today)
        for (c in data["cycles"] as? JsonArray ?: return null) {
            c as? JsonObject ?: continue
            val a = out.day(c.text("period_start_date")) ?: run { out.skipped++; null } ?: continue
            // An open or impossible end still leaves a first day worth keeping.
            val b = out.day(c.text("period_end_date"))?.takeIf { DAYS.between(a, it) in 0..14 } ?: a
            var d = a; while (!d.isAfter(b)) { if (!d.isAfter(today)) out.flow(d, Flow.Medium) else if (d == a) out.skipped++; d = d.plusDays(1) }
        }
        for (e in data["point_events_manual_v2"] as? JsonArray ?: JsonArray(emptyList())) {
            e as? JsonObject ?: continue
            val d = out.day(e.text("date")); val sub = e.text("subcategory").orEmpty()
            when (e.text("category")) {
                "OvulationTest" -> if (sub == "Positive") out.test(d, true) else if (sub == "Negative") out.test(d, false)
                else -> if (d != null) out.word(d, sub)
            }
        }
        return out.done()
    }

    /** One row a day with columns such as "bleeding.value" and "pain.cramps". */
    fun drip(text: String, today: LocalDate): History.Found? {
        val rows = Csv.parse(text); val names = rows.firstOrNull()?.map { it.trim() } ?: return null
        if ("date" !in names || "bleeding.value" !in names) return null
        val out = Days(today)
        for (row in rows.drop(1)) {
            if (row.all { it.isBlank() }) continue
            fun cell(n: String) = names.indexOf(n).let { if (it < 0) "" else row.getOrElse(it) { "" }.trim() }
            fun yes(n: String) = cell(n).equals("true", true)
            val d = out.day(cell("date")); if (d == null) { out.skipped++; continue }
            // drip counts from 0, spotting, to 3, heavy.
            if (!yes("bleeding.exclude")) cell("bleeding.value").toDoubleOrNull()?.toInt()?.let { Flow.entries.getOrNull(it) }?.let { out.flow(d, it) }
            if (!yes("temperature.exclude")) Signs.celsius(cell("temperature.value"))?.let { t -> out.on(d) { it.copy(temperature = t) } }
            for (n in names) if ((n.startsWith("pain.") || n.startsWith("mood.")) && yes(n)) out.word(d, n.substringAfter('.'))
            cell("note.value").takeIf { it.isNotEmpty() }?.let { t -> out.on(d) { it.copy(note = t) } }
        }
        return out.done()
    }

    class Locked : IllegalArgumentException("This zip has a password")

    /** The texts inside a zip file, or null when it isn't one. Stops before a tiny file can unpack into a huge one. */
    fun unzip(bytes: ByteArray, most: Int = 24 * 1024 * 1024): List<String>? {
        if (bytes.size < 30 || bytes[0] != 'P'.code.toByte() || bytes[1] != 'K'.code.toByte() || bytes[2] != 3.toByte()) return null
        // The first bit of the file's flags says it's encrypted.
        if (bytes[6].toInt() and 1 == 1) throw Locked()
        val out = mutableListOf<String>(); var total = 0
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val e = try { zip.nextEntry } catch (x: java.util.zip.ZipException) { throw Locked() } ?: break
                val wanted = !e.isDirectory && e.name.lowercase().let { it.endsWith(".json") || it.endsWith(".csv") || it.endsWith(".txt") }
                val part = ByteArray(32 * 1024); val text = ByteArrayOutputStream()
                while (true) { val n = zip.read(part); if (n < 0) break; total += n; require(total <= most) { "Too big" }; if (wanted) text.write(part, 0, n) }
                if (wanted) out += text.toString("UTF-8")
            }
        }
        return out
    }
}
