package space.oryvi.core

import kotlinx.serialization.json.*
import java.time.LocalDate

/** Plain JSON for the health record. Always encrypted before it touches storage. */
object Codec {
    private const val VERSION = 1

    fun encode(d: OryviData): JsonObject = buildJsonObject {
        put("version", VERSION)
        putJsonObject("settings") {
            d.settings.typicalCycle?.let { put("typicalCycle", it) }
            d.settings.typicalPeriod?.let { put("typicalPeriod", it) }
            if (d.settings.knownStarts.isNotEmpty()) putJsonArray("knownStarts") { d.settings.knownStarts.sorted().forEach { add(it.toString()) } }
            d.settings.regularity?.let { put("regularity", it.name) }
            put("situation", d.settings.situation.name)
            d.settings.age?.let { put("age", it.name) }
            d.settings.goal?.let { put("goal", it.name) }
            if (d.settings.customSymptoms.isNotEmpty()) putJsonArray("customSymptoms") { d.settings.customSymptoms.sorted().forEach { add(it) } }
            if (d.settings.excluded.isNotEmpty()) putJsonArray("excluded") { d.settings.excluded.sorted().forEach { add(it.toString()) } }
            if (d.settings.signs) put("signs", true)
            if (d.settings.logDischarge) put("logDischarge", true)
            if (d.settings.logSex) put("logSex", true)
            d.settings.birthControl?.let { b -> putJsonObject("birthControl") { put("method", b.method.name); put("date", b.date.toString()) } }
            if (d.settings.conditions.isNotEmpty()) putJsonArray("conditions") { d.settings.conditions.sorted().forEach { add(it.name) } }
            if (d.settings.medicines.isNotEmpty()) putJsonArray("medicines") { d.settings.medicines.forEach { m -> addJsonObject { put("name", m.name); put("at", m.at) } } }
            if (d.settings.kit != Kit()) putJsonObject("kit") {
                putJsonArray("items") { d.settings.kit.items.sorted().forEach { add(it) } }
                putJsonArray("ready") { d.settings.kit.ready.sorted().forEach { add(it) } }
                d.settings.kit.readyFor?.let { put("readyFor", it.toString()) }
            }
            if (d.settings.tracked.isNotEmpty()) putJsonArray("tracked") { d.settings.tracked.sorted().forEach { add(it) } }
        }
        putJsonObject("logs") {
            for ((date, log) in d.logs.toSortedMap()) putJsonObject(date.toString()) {
                log.flow?.let { put("flow", it.name) }
                if (log.symptoms.isNotEmpty()) putJsonArray("symptoms") { log.symptoms.sorted().forEach { add(it) } }
                log.mood?.let { put("mood", it) }
                if (log.note.isNotBlank()) put("note", log.note)
                log.pain?.let { put("pain", it) }
                log.temperature?.let { put("temperature", it) }
                log.ovulationTest?.let { put("ovulationTest", it) }
                log.discharge?.let { put("discharge", it.name) }
                log.sex?.let { put("sex", it.name) }
                log.drive?.let { put("drive", it.name) }
                if (log.taken.isNotEmpty()) putJsonArray("taken") { log.taken.sorted().forEach { add(it) } }
            }
        }
        if (d.body.isNotEmpty()) putJsonObject("body") {
            for ((date, b) in d.body.toSortedMap()) putJsonObject(date.toString()) {
                b.steps?.let { put("steps", it) }; b.sleep?.let { put("sleep", it) }; b.heart?.let { put("heart", it) }; b.skin?.let { put("skin", it) }
            }
        }
    }

    fun decode(o: JsonObject): OryviData {
        val version = o["version"]?.jsonPrimitive?.int ?: throw IllegalArgumentException("Not an Oryvi record")
        require(version <= VERSION) { "Made by a newer version of Oryvi" }
        val s = o.getValue("settings").jsonObject
        return OryviData(
            logs = o.getValue("logs").jsonObject.entries.associate { (k, v) ->
                val l = v.jsonObject
                LocalDate.parse(k) to DayLog(
                    flow = l.text("flow")?.let(Flow::valueOf),
                    symptoms = l.list("symptoms").toSet(),
                    mood = l.text("mood"),
                    note = l.text("note") ?: "",
                    pain = l["pain"]?.jsonPrimitive?.int,
                    taken = l.list("taken").toSet(),
                    temperature = l["temperature"]?.jsonPrimitive?.double,
                    ovulationTest = l["ovulationTest"]?.jsonPrimitive?.boolean,
                    discharge = l.text("discharge")?.let(Discharge::valueOf),
                    sex = l.text("sex")?.let(Sex::valueOf),
                    drive = l.text("drive")?.let(Drive::valueOf),
                )
            },
            body = o["body"]?.jsonObject.orEmpty().entries.associate { (k, v) ->
                val b = v.jsonObject
                LocalDate.parse(k) to Body(b["steps"]?.jsonPrimitive?.int, b["sleep"]?.jsonPrimitive?.int, b["heart"]?.jsonPrimitive?.int, b["skin"]?.jsonPrimitive?.double)
            },
            settings = CycleSettings(
                typicalCycle = s["typicalCycle"]?.jsonPrimitive?.int,
                typicalPeriod = s["typicalPeriod"]?.jsonPrimitive?.int,
                knownStarts = s.list("knownStarts").map(LocalDate::parse).toSet(),
                regularity = s.text("regularity")?.let(Regularity::valueOf),
                situation = s.text("situation")?.let(Situation::valueOf) ?: Situation.None,
                age = s.text("age")?.let(AgeBand::valueOf),
                goal = s.text("goal")?.let(Goal::valueOf),
                tracked = s.list("tracked").toSet(),
                customSymptoms = s.list("customSymptoms").toSet(),
                excluded = s.list("excluded").map(LocalDate::parse).toSet(),
                signs = s["signs"]?.jsonPrimitive?.boolean ?: false,
                logDischarge = s["logDischarge"]?.jsonPrimitive?.boolean ?: false,
                logSex = s["logSex"]?.jsonPrimitive?.boolean ?: false,
                birthControl = s["birthControl"]?.jsonObject?.let { b -> BirthControl(Method.valueOf(b.getValue("method").jsonPrimitive.content), LocalDate.parse(b.getValue("date").jsonPrimitive.content)) },
                conditions = s.list("conditions").map(Condition::valueOf).toSet(),
                medicines = s["medicines"]?.jsonArray.orEmpty().map { it.jsonObject.let { m -> Medicine(m.getValue("name").jsonPrimitive.content, m.getValue("at").jsonPrimitive.int) } },
                kit = s["kit"]?.jsonObject?.let { k -> Kit(k.list("items").toSet(), k.list("ready").toSet(), k.text("readyFor")?.let(LocalDate::parse)) } ?: Kit(),
            ),
        )
    }

    private fun JsonObject.list(key: String) = this[key]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty()
    private fun JsonObject.text(key: String) = this[key]?.jsonPrimitive?.contentOrNull
}
