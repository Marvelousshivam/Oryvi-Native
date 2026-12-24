package space.oryvi.core

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Random
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * Lives through years of messy, made-up logging one day at a time, checking on every single day
 * that the app never crashes or contradicts itself. For long runs set ORYVI_LIVES
 * (how many), ORYVI_SEED (which ones) and ORYVI_LOG (a CSV that gets one line per kind of person).
 */
class LifeSimulationTest {
    private val lives = System.getenv("ORYVI_LIVES")?.toInt() ?: 40
    private val firstSeed = System.getenv("ORYVI_SEED")?.toLong() ?: 1L

    /** Kinds of people and kinds of logging habits. Each run lives through all of them. */
    private enum class World(val forget: Int, val skipDay: Int, val floor: Int) {
        /** One period in 20 never logged, one bleeding day in 8 missed. */
        Ordinary(20, 8, 74),
        /** One period in 5 never logged. */
        Forgetful(5, 3, 60),
        /** The usual length slides by up to a day every cycle, as in perimenopause. */
        Drifting(20, 8, 65),
        /** One cycle in 8 runs one to four weeks over. */
        Disrupted(20, 8, 65),
        /** Swings of 5 to 10 days, and they told us so. */
        Irregular(20, 8, 70),
        /** Same, but setup was skipped. */
        IrregularUntold(20, 8, 50),
        /** Withdrawal bleeds, nearly clockwork. */
        BirthControl(20, 8, 85),
    }
    private class Score { var made = 0; var inside = 0; var miss = 0.0; var late = 0; var starts = 0; var days = 0L; var width = 0L }

    @Test fun everyDayOfEveryLifeMakesSense() {
        val failures = mutableListOf<String>()
        for (w in World.entries) {
            val score = Score()
            for (seed in firstSeed until firstSeed + (lives + 6) / 7) live(w, seed, score)
            val share = 100.0 * score.inside / score.made
            val line = "%s,%s,%d,%d,%d,%d,%.1f,%.2f,%.1f,%.1f".format(
                LocalDateTime.now().withNano(0), w, firstSeed, (lives + 6) / 7, score.days, score.made, share,
                score.miss / score.made, score.width.toDouble() / score.made, 100.0 * score.late / score.starts,
            )
            println("LIFE $line")
            System.getenv("ORYVI_LOG")?.let {
                val f = File(it)
                if (!f.exists()) f.writeText("time,kind,first seed,lives,days lived,predictions,% inside range,average miss,range width,% called late\n")
                f.appendText(line + "\n")
            }
            if (share < w.floor) failures += "$w held only ${"%.1f".format(share)}%"
        }
        assertTrue(failures.joinToString(), failures.isEmpty())
    }

    private fun live(w: World, seed: Long, score: Score) {
        val r = Random(seed * 31 + w.ordinal)
        val wild = w == World.Irregular || w == World.IrregularUntold
        var mean = if (w == World.BirthControl) 28.0 else (29.3 + r.nextGaussian() * if (wild) 6.0 else 3.7).coerceIn(20.0, 60.0)
        val sd = when { wild -> 5 + r.nextDouble() * 5; w == World.BirthControl -> .7; else -> exp(.63 + r.nextGaussian() * .8).coerceIn(.5, 8.0) }
        val drift = if (w == World.Drifting) r.nextDouble() * 2 - 1 else 0.0
        val home = if (w == World.BirthControl) Situation.HormonalContraception else Situation.None
        var data = OryviData(settings = CycleSettings(
            typicalCycle = if (r.nextBoolean()) (mean + r.nextGaussian() * 3).roundToInt().coerceIn(15, 90) else null,
            regularity = when (w) { World.Irregular -> Regularity.Varies; World.IrregularUntold -> null; else -> listOf(Regularity.Regular, Regularity.Some, null)[r.nextInt(3)] },
            age = (AgeBand.entries.toList() + null)[r.nextInt(6)], goal = (Goal.entries.toList() + null)[r.nextInt(5)], situation = home,
        ))
        var day = LocalDate.of(2024, 1, 1).plusDays(r.nextInt(400).toLong())
        var next = day.plusDays(r.nextInt(20).toLong()); var bleedLeft = 0; var forget = false
        var promised: CycleState? = null
        val end = day.plusDays(700)
        while (day.isBefore(end)) {
            if (day == next) {
                forget = r.nextInt(w.forget) == 0
                val p = promised
                if (!forget && p != null) {
                    score.made++; if (day in p.nextPeriodRange) score.inside++
                    score.miss += kotlin.math.abs(java.time.temporal.ChronoUnit.DAYS.between(p.nextPeriod, day)); score.width += p.nextPeriodRange.days
                    score.starts++; if (CycleEngine.state(data, day)?.timing is Timing.Late) score.late++
                }
                promised = null
                bleedLeft = 2 + r.nextInt(6)
                mean = (mean + drift).coerceIn(18.0, 80.0)
                val extra = if (w == World.Disrupted && r.nextInt(8) == 0) 7 + r.nextInt(21) else 0
                next = day.plusDays((mean + r.nextGaussian() * sd + extra).roundToInt().coerceIn(15, 90).toLong())
            }
            if (bleedLeft > 0) { if (!forget && r.nextInt(w.skipDay) != 0) data = data.withLog(day, DayLog(Flow.entries[1 + r.nextInt(3)])); bleedLeft-- }
            // Some people test and take their temperature properly, with a few wrong results. A few log pure nonsense.
            if (seed % 4 == 2L && r.nextInt(3) != 0) { val left = java.time.temporal.ChronoUnit.DAYS.between(day, next).toInt(); val rise = left <= 12
                data = data.withLog(day, data.draft(day).copy(temperature = ((36.4 + (if (rise) .3 else 0.0) + r.nextGaussian() * .08) * 100).roundToInt() / 100.0, ovulationTest = if (left in 8..20) (if (left in 13..14) r.nextInt(10) != 0 else r.nextInt(50) == 0) else null)) }
            else if (seed % 8 == 0L && r.nextInt(3) != 0) data = data.withLog(day, data.draft(day).copy(temperature = 36.3 + r.nextInt(8) * .1, ovulationTest = if (r.nextInt(9) == 0) r.nextInt(3) == 0 else null))
            else if (r.nextInt(25) == 0) data = data.withLog(day, DayLog(if (r.nextBoolean()) Flow.Spotting else null, setOf(SYMPTOMS[r.nextInt(14)])))
            if (r.nextInt(500) == 0) data = data.copy(settings = data.settings.copy(situation = Situation.entries[r.nextInt(5)]))
            else if (r.nextInt(60) == 0) data = data.copy(settings = data.settings.copy(situation = home))

            CycleEngine.state(data, day)?.let { s -> check(data, s, day, "$w seed $seed on $day"); if (s.day == 8 && s.timing is Timing.Expected) promised = s }
            CycleEngine.trackRecord(data, day)
            score.days++; day = day.plusDays(1)
        }
        assertEquals(data, Codec.decode(Codec.encode(data)))
    }

    private fun check(data: OryviData, s: CycleState, today: LocalDate, at: String) = checkDay(data, s, today, at)
}

/** What must be true on every single day, whoever the person is. */
internal fun checkDay(data: OryviData, s: CycleState, today: LocalDate, at: String) {
    assertTrue(at, s.day >= 1)
    assertFalse(at, s.nextPeriodRange.end.isBefore(s.nextPeriodRange.start))
    when (val t = s.timing) {
        is Timing.Expected -> { assertTrue(at, t.inDays > 0); assertFalse(at, s.nextPeriodRange.start.isBefore(today)) }
        Timing.DueNow -> assertFalse(at, s.nextPeriodRange.start.isBefore(today))
        is Timing.Late -> { assertTrue(at, t.days > 0); assertTrue(at, today.isAfter(s.nextPeriodRange.end)); assertNull(at, s.fertileEstimate) }
        else -> Unit
    }
    if (data.logs[today]?.flow?.isPeriod == true && s.cycleStart == today) assertEquals(at, Phase.Menstrual, s.phase)
    assertFalse(at, s.fertileEstimate != null && !data.settings.showsFertileDays)
    for (d in 1..maxOf(s.day, s.expectedLength)) { CycleEngine.phaseOn(s, d); assertTrue(at, CycleEngine.bloom(s, d.toFloat()) in 0f..1f) }
    val f = CycleEngine.forecast(s, today, 6)
    f.zipWithNext { a, b -> assertTrue(at, a.end.isBefore(b.start)) }
    assertTrue(at, f.none { it.start.isBefore(today) })
    CycleEngine.note(data, s, today)
}
