package space.oryvi.core

import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.temporal.ChronoUnit.DAYS

/**
 * Replays the app's real engine over a file of cycles, one prediction at a time, knowing only what came before.
 * Runs only when ORYVI_STUDY names the input. Columns: person, group, age, cycle, length. See research/protocol.md.
 */
class StudyTest {
    private val arms: Map<String, (CycleSettings, String) -> CycleSettings?> = mapOf(
        "nothing" to { _, _ -> CycleSettings() },
        "age" to { s, _ -> s },
        "age+varies" to { s, g -> if (g == "typical") null else s.copy(regularity = Regularity.Varies) },
        "age+pmos" to { s, g -> if (g == "pmos") s.copy(conditions = setOf(Condition.Pmos)) else null },
    )

    private fun band(age: String) = when (age) {
        "<20", "20-24" -> AgeBand.From18
        "25-29", "30-34" -> AgeBand.From25
        "35-39", "40-44" -> AgeBand.From35
        "45-49", "50+" -> AgeBand.From45
        else -> null
    }

    @Test fun replay() {
        val input = System.getenv("ORYVI_STUDY"); assumeTrue(input != null)
        val people = File(input!!).readLines().drop(1).filter { it.isNotBlank() }.map { it.split(",") }.groupBy { it[0] }
        val only = System.getenv("ORYVI_ARMS")?.split(";")
        File(System.getenv("ORYVI_STUDY_OUT") ?: "$input.predictions.csv").bufferedWriter().use { out ->
            out.write("person,group,age,arm,known,actual,middle,low,high,called_missed,fertile_from,fertile_to,top_day,top_chance\n")
            for ((id, rows) in people) {
                val group = rows[0][1]; val age = rows[0][2]; val lengths = rows.sortedBy { it[3].toInt() }.map { it[4].toInt() }
                val starts = lengths.runningFold(LocalDate.of(2024, 1, 1)) { d, n -> d.plusDays(n.toLong()) }
                for ((arm, change) in arms) {
                    if (only != null && arm !in only) continue
                    val s = change(CycleSettings(age = band(age)), group) ?: continue
                    val past = CycleEngine.pastCycles(OryviData(settings = s.copy(knownStarts = starts.toSet())), starts.last()).associateBy { it.start }
                    for (i in lengths.indices) {
                        val st = CycleEngine.state(OryviData(settings = s.copy(knownStarts = starts.take(i + 1).toSet())), starts[i])!!
                        fun len(d: LocalDate) = DAYS.between(starts[i], d)
                        out.write("$id,$group,$age,$arm,$i,${lengths[i]},${len(st.nextPeriod)},${len(st.nextPeriodRange.start)},${len(st.nextPeriodRange.end)},${if (past[starts[i]]?.status == CycleStatus.MissedLog) 1 else 0},${st.fertileEstimate?.let { "${len(it.start) + 1},${len(it.end) + 1}" } ?: ","},${st.odds.maxByOrNull { it.chance }?.let { "${len(it.date)},%.4f".format(it.chance) } ?: ","}\n")
                    }
                }
            }
        }
    }

    /**
     * Lives through real people's bleeding records one day at a time, as if they had logged each day in the app.
     * Checks every day for contradictions, and writes down what the app would have said and when.
     */
    @Test fun realLives() {
        val input = System.getenv("ORYVI_REAL"); assumeTrue(input != null)
        val people = File(input!!).readLines().drop(1).filter { it.isNotBlank() }.map { it.split(",") }.groupBy { it[0] }
        var lived = 0
        File(System.getenv("ORYVI_REAL_OUT") ?: "$input.days.csv").bufferedWriter().use { out ->
            // Days are counted back from the day the period really came: 3 means three days before it.
            out.write("person,known,length,kit_opened,kit_reminders,heads_up_old,heads_up,late_days,asked_missed_days,on_the_day\n")
            for ((id, rows) in people) {
                var data = OryviData(settings = CycleSettings(age = band(rows[0][2]), conditions = if (rows[0][1] == "pmos") setOf(Condition.Pmos) else emptySet(), kit = Kit(setOf("Pads"))))
                var start = LocalDate.of(2024, 1, 1)
                for ((i, r) in rows.sortedBy { it[3].toInt() }.withIndex()) {
                    val length = r[4].toInt(); val next = start.plusDays(length.toLong())
                    val flow = r[8].split(";").mapNotNull { it.trim().toIntOrNull() }.ifEmpty { listOf(2) }.take(length - 6)
                    var opened: Long? = null; val reminded = mutableListOf<Long>(); var headsUp: Long? = null; var headsNew: Long? = null; var late = 0; var missed = 0
                    for (d in 0 until length) {
                        val day = start.plusDays(d.toLong()); val left = DAYS.between(day, next)
                        flow.getOrNull(d)?.let { data = data.withLog(day, DayLog(Flow.entries[it.coerceIn(1, 3)])) }
                        val s = CycleEngine.state(data, day)!!; checkDay(data, s, day, "$id on $day"); lived++
                        CycleEngine.trackRecord(data, day); Patterns.find(data, day)
                        if (opened == null && CycleEngine.kitWindow(s, day) != null) opened = left
                        if (CycleEngine.kitReminderDue(data, day)) reminded += left
                        if (s.timing == Timing.Expected(2)) headsUp = left
                        if (headsNew == null && CycleEngine.headsUpDue(s, day)) headsNew = left
                        if (s.timing is Timing.Late) late++
                        if (s.timing is Timing.NeedsUpdate) missed++
                    }
                    // What the home screen says when the period arrives, before anything is logged that day.
                    val on = CycleEngine.state(data, next)!!.timing::class.simpleName
                    out.write("$id,$i,$length,${opened ?: ""},${reminded.joinToString(";")},${headsUp ?: ""},${headsNew ?: ""},$late,$missed,$on\n"); start = next
                }
            }
        }
        println("REAL $lived days lived by ${people.size} people, no contradictions")
    }

    /** Addendum 4: the same real cycles, looked at on the day after ovulation, with and without a positive test logged. */
    @Test fun realOvulation() {
        val input = System.getenv("ORYVI_OVULATION"); assumeTrue(input != null)
        val people = File(input!!).readLines().drop(1).filter { it.isNotBlank() }.map { it.split(",") }.groupBy { it[0] }
        File(System.getenv("ORYVI_OVULATION_OUT") ?: "$input.ovulation.csv").bufferedWriter().use { out ->
            out.write("person,known,told,actual,ovulation,middle,low,high\n")
            for ((id, rows) in people) {
                var plain = OryviData(settings = CycleSettings(age = band(rows[0][2]))); var tested = plain; var start = LocalDate.of(2024, 1, 1)
                for ((i, r) in rows.sortedBy { it[3].toInt() }.withIndex()) {
                    val length = r[4].toInt(); val o = r[5].trim().toIntOrNull()
                    plain = plain.withLog(start, DayLog(Flow.Medium)); tested = tested.withLog(start, DayLog(Flow.Medium))
                    if (o != null && o in 7 until length) {
                        tested = tested.withLog(start.plusDays(o - 2L), DayLog(ovulationTest = true)); val day = start.plusDays(o.toLong())
                        for ((told, d) in listOf(0 to plain, 1 to tested)) CycleEngine.state(d, day)!!.let { s ->
                            fun len(x: LocalDate) = DAYS.between(start, x)
                            out.write("$id,$i,$told,$length,$o,${len(s.nextPeriod)},${len(s.nextPeriodRange.start)},${len(s.nextPeriodRange.end)}\n")
                        }
                    }
                    start = start.plusDays(length.toLong())
                }
            }
        }
    }
}
