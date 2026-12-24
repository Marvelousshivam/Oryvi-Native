package space.oryvi.core

import java.time.LocalDate
import java.time.temporal.ChronoUnit.DAYS
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

enum class Phase(val label: String) {
    Menstrual("Period"),
    Follicular("After your period"),
    Ovulation("Around ovulation"),
    EarlyLuteal("After ovulation"),
    LateLuteal("Days before your period"),
    Late("Past the range"),
    /** For hormonal birth control, where the usual phases don't apply. */
    Between("Between bleeds"),
}

enum class Confidence { Low, Medium, High }

data class Period(val start: LocalDate, val lastDay: LocalDate) {
    val days: Int get() = (DAYS.between(start, lastDay) + 1).toInt()
}

data class PhaseSpan(val phase: Phase, val startDay: Int, val endDay: Int)

data class DateRange(val start: LocalDate, val end: LocalDate) {
    operator fun contains(d: LocalDate) = !d.isBefore(start) && !d.isAfter(end)
    val days: Int get() = (DAYS.between(start, end) + 1).toInt()
}

sealed interface Timing {
    /** Next period is still ahead. [inDays] counts to the most likely date. */
    data class Expected(val inDays: Int) : Timing
    /** Past the most likely date, but still inside this person's usual range. */
    data object DueNow : Timing
    /** Past the range. [days] counts from the most likely date. */
    data class Late(val days: Int) : Timing
    /** So long since the last logged period that a log was probably missed. */
    data class NeedsUpdate(val daysSinceStart: Int) : Timing
    /** Pregnant or postpartum: no predictions until the person says so. */
    data object Paused : Timing
}

data class DayOdds(val date: LocalDate, val chance: Double)

data class CycleState(
    val cycleStart: LocalDate,
    /** Day of the current cycle. Never wraps: day 32 of a 28-day cycle is day 32. */
    val day: Int,
    val expectedLength: Int,
    val periodLength: Int,
    val phase: Phase,
    val timing: Timing,
    val nextPeriod: LocalDate,
    /** Should hold the real date about 8 times in 10. Days already passed are left out. */
    val nextPeriodRange: DateRange,
    /** Where the range began before any of it had passed. */
    val earliestLikely: LocalDate,
    /** Last day before a cycle counts as late. */
    val lateAfterDay: Int,
    /** Possible fertile days. A calendar estimate, and wide on purpose. */
    val fertileEstimate: DateRange?,
    val confidence: Confidence,
    /** Real cycle lengths, newest first, with likely missed logs left out. */
    val completedLengths: List<Int>,
    val spans: List<PhaseSpan>,
    /** Known from a test or temperatures this cycle. */
    val ovulation: Ovulation? = null,
    /** Chance that the period starts on each day from today on, given that it hasn't yet. Empty when late or paused. */
    val odds: List<DayOdds> = emptyList(),
) {
    /** Cycle day of ovulation: seen if possible, otherwise the average for this length. */
    val ovulationDay: Int get() = ovulation?.let { (DAYS.between(cycleStart, it.date) + 1).toInt() } ?: LengthModel.ovulationDay(expectedLength)
}

enum class CycleStatus { Counted, /** The person said not to count it. */ LeftOut, /** Probably two cycles with a forgotten period between. */ MissedLog }

data class PastCycle(val start: LocalDate, val length: Int, val bleedDays: Int, val status: CycleStatus)

/** How past predictions turned out for this person. */
data class TrackRecord(val predictions: Int, val insideRange: Int, val averageMiss: Double, val guesses: List<PastGuess> = emptyList())

/** One past prediction next to the day the period really started. */
data class PastGuess(val from: LocalDate, val middle: LocalDate, val to: LocalDate, val actual: LocalDate) {
    val inside: Boolean get() = !actual.isBefore(from) && !actual.isAfter(to)
    /** Days after the middle, or before it when negative. */
    val off: Int get() = DAYS.between(middle, actual).toInt()
}

sealed interface Note {
    data class LongCycle(val days: Int) : Note
    data class ShortCycle(val days: Int) : Note
    data class WideVariation(val shortest: Int, val longest: Int) : Note
    data class LongPeriod(val days: Int) : Note
    /** Too few periods in the last year: under 8 for most adults (international PCOS guideline 2023), under 4 for teens, perimenopause and known PMOS. */
    data class FewPeriods(val count: Int) : Note
    /** Pain of 7 or more out of 10 in most recent periods. */
    data class StrongPain(val periods: Int, val outOf: Int) : Note
}

object CycleEngine {
    private const val SAME_PERIOD_GAP = 5L
    private const val HISTORY = 12
    private const val KIT_LEAD = 5L

    /** Groups bleeding days into periods. Oldest first. */
    fun periods(data: OryviData, upTo: LocalDate = LocalDate.MAX): List<Period> {
        val days = (data.logs.filterValues { it.flow?.isPeriod == true }.keys + data.settings.knownStarts)
            .filter { !it.isAfter(upTo) }.toSortedSet()
        val out = mutableListOf<Period>()
        for (d in days) {
            val last = out.lastOrNull()
            when {
                last == null -> out += Period(d, d)
                DAYS.between(last.lastDay, d) <= SAME_PERIOD_GAP -> out[out.lastIndex] = last.copy(lastDay = d)
                // Bleeding this soon after a period started is not counted as a new cycle.
                DAYS.between(last.start, d) < LengthModel.MIN -> Unit
                else -> out += Period(d, d)
            }
        }
        return out
    }

    /** Every finished cycle, oldest first, and whether it counts towards predictions. */
    fun pastCycles(data: OryviData, today: LocalDate): List<PastCycle> = learn(data, today).past

    private class Learned(val settings: CycleSettings, val periods: List<Period>, val past: List<PastCycle>, /** What was believed before each counted cycle, then what is believed now. */ val models: List<LengthModel>) {
        val lengths = past.filter { it.status == CycleStatus.Counted }.map { it.length }
    }
    /** One screen asks for the same history several times, and it only changes when something is logged. */
    @Volatile private var latest: Learned? = null

    /** Goes through the finished cycles in order, learning from the ones that count. */
    private fun learn(data: OryviData, today: LocalDate): Learned {
        val periods = periods(data, today)
        latest?.let { if (it.settings == data.settings && it.periods == periods) return it }
        val learner = Learner(data.settings); val models = mutableListOf<LengthModel>()
        val past = periods.zipWithNext { a, b ->
            val length = DAYS.between(a.start, b.start).toInt()
            val status = when {
                a.start in data.settings.excluded -> CycleStatus.LeftOut
                length > LengthModel.MAX || learner.model.looksLikeMissedLog(length) -> CycleStatus.MissedLog
                else -> CycleStatus.Counted.also { models += learner.model; learner.add(length) }
            }
            PastCycle(a.start, length, a.days, status)
        }
        return Learned(data.settings, periods, past, models + learner.model).also { latest = it }
    }

    /** Null until at least one period start is known. */
    fun state(data: OryviData, today: LocalDate): CycleState? {
        val s = data.settings
        val learned = learn(data, today)
        val periods = learned.periods
        val current = periods.lastOrNull() ?: return null
        val lengths = learned.lengths
        val ovulation = if (s.situation.hasPhases) Signs.ovulation(data.logs, current.start, today) else null
        val model = learned.models.last().let { m ->
            if (ovulation == null) m else m.knowing(LengthModel.Seen((DAYS.between(current.start, ovulation.date) + 1).toInt(), ovulation.error, lutealLonger(data, learned.past), ovulation.doubt(data.settings.hasPmos)))
        }

        val expected = model.quantile(.5)
        val waited = DAYS.between(current.start, today).toInt()
        val day = waited + 1
        val top = model.quantile(.9)

        val finished = periods.filter { DAYS.between(it.lastDay, today) > 1 && it.days > 1 }.takeLast(6)
        val periodLength = (if (finished.isEmpty()) s.typicalPeriod ?: 5 else finished.map { it.days }.average().roundToInt())
            .coerceIn(2, 10)

        val timing = when {
            s.situation.pausesPredictions -> Timing.Paused
            waited > LengthModel.MAX || waited > top && model.looksLikeMissedLog(waited) -> Timing.NeedsUpdate(waited)
            waited > top -> Timing.Late(waited - expected)
            waited >= expected -> Timing.DueNow
            else -> Timing.Expected(expected - waited)
        }
        // Once some days have passed without a period, only the remaining days can hold it.
        val from = if (waited > top) LengthModel.MIN else waited
        val range = DateRange(
            current.start.plusDays(model.quantile(.1, from).toLong()),
            current.start.plusDays(maxOf(top, model.quantile(.9, from)).toLong()),
        )

        val spans = spans(expected, periodLength, s.situation.hasPhases, ovulation?.let { (DAYS.between(current.start, it.date) + 1).toInt() })
        val phase = when {
            !current.lastDay.isBefore(today) -> Phase.Menstrual
            timing is Timing.Late || timing is Timing.NeedsUpdate -> Phase.Late
            day > expected -> spans.last().phase
            else -> spans.first { day in it.startDay..it.endDay }.phase
        }
        val fertile = if (!s.showsFertileDays || !(timing is Timing.Expected || timing is Timing.DueNow)) null else {
            val ov = model.ovulationDays(.8)
            // Once ovulation has been seen, the five days before it are what's left to say.
            if (ovulation != null) { val slack = if (ovulation.sign == Sign.Test) 0L else 2L; DateRange(ovulation.date.minusDays(5 + slack), ovulation.date.plusDays(slack)) } else DateRange(current.start.plusDays(maxOf(0, ov.first - 6).toLong()), current.start.plusDays(ov.last - 1L))
        }
        val spread = top - model.quantile(.1) + 1
        return CycleState(
            current.start, day, expected, periodLength, phase, timing, current.start.plusDays(expected.toLong()), range,
            current.start.plusDays(model.quantile(.1).toLong()), top + 1, fertile,
            if (spread <= 7) Confidence.High else if (spread <= 12) Confidence.Medium else Confidence.Low,
            lengths.reversed(), spans, ovulation,
            if (timing is Timing.Expected || timing == Timing.DueNow) odds(model, current.start, waited) else emptyList(),
        )
    }

    /** Leaves out the far tails, which together hold about 4 in 100. */
    private fun odds(m: LengthModel, start: LocalDate, waited: Int): List<DayOdds> {
        val from = waited.coerceAtLeast(LengthModel.MIN); val left = (from..LengthModel.MAX).sumOf { m.chances[it - LengthModel.MIN] }
        return (m.quantile(.02, from)..m.quantile(.98, from)).map { DayOdds(start.plusDays(it.toLong()), m.chances[it - LengthModel.MIN] / left) }
    }

    /** How many days longer than average this person's luteal phase runs, from cycles where ovulation was seen. Pulled towards 0 until there are several. */
    private fun lutealLonger(data: OryviData, past: List<PastCycle>): Double {
        val off = past.filter { it.status == CycleStatus.Counted }.takeLast(HISTORY).mapNotNull { c ->
            Signs.ovulation(data.logs, c.start, c.start.plusDays(c.length - 1L))?.let { c.length - (DAYS.between(c.start, it.date) + 1) - LengthModel.lutealMean(c.length) }
        }
        return off.sum() / (off.size + 2)
    }

    /** Replays past predictions, using only what was known at the time. */
    fun trackRecord(data: OryviData, today: LocalDate, last: Int = 6): TrackRecord? {
        val learned = learn(data, today)
        val lengths = learned.lengths
        val starts = learned.past.filter { it.status == CycleStatus.Counted }.map { it.start }
        val scored = lengths.indices.toList().drop(1).takeLast(last).map { i ->
            val m = learned.models[i]; fun day(q: Double) = starts[i].plusDays(m.quantile(q).toLong())
            PastGuess(day(.1), day(.5), day(.9), starts[i].plusDays(lengths[i].toLong()))
        }
        if (scored.size < 3) return null
        return TrackRecord(scored.size, scored.count { it.inside }, scored.map { abs(it.off) }.average(), scored)
    }

    /** Phase boundaries that never overlap or run backwards. Phases with no room are left out. */
    fun spans(cycle: Int, period: Int, phases: Boolean = true, seen: Int? = null): List<PhaseSpan> {
        val ov = seen ?: LengthModel.ovulationDay(cycle)
        val ends = if (!phases) listOf(Phase.Menstrual to period, Phase.Between to cycle) else listOf(
            Phase.Menstrual to period,
            Phase.Follicular to ov - 3,
            Phase.Ovulation to ov + 1,
            Phase.EarlyLuteal to ov + 7,
            Phase.LateLuteal to cycle,
        )
        val out = mutableListOf<PhaseSpan>()
        var from = 1
        for ((phase, rawEnd) in ends) {
            val end = min(rawEnd, cycle)
            if (end >= from) { out += PhaseSpan(phase, from, end); from = end + 1 }
        }
        return out
    }

    /** Upcoming periods. The first follows the current prediction; later ones step on by the usual length. */
    fun forecast(state: CycleState, today: LocalDate, count: Int = 3): List<DateRange> {
        if (state.timing is Timing.NeedsUpdate || state.timing is Timing.Paused) return emptyList()
        // When a period is late, the honest guess for it is "from today".
        val first = maxOf(state.nextPeriod, today)
        return (0 until count).map { i ->
            val start = first.plusDays(i.toLong() * state.expectedLength)
            DateRange(start, start.plusDays(state.periodLength - 1L))
        }
    }

    /** The first day worth having supplies ready, and whether that time has come. Null when there's nothing to predict. */
    fun kitWindow(state: CycleState, today: LocalDate, lead: Long = KIT_LEAD): DateRange? {
        if (state.timing is Timing.Paused || state.timing is Timing.NeedsUpdate || state.phase == Phase.Menstrual) return null
        // The early edge of the range, not the middle: supplies are no use the day after.
        val from = state.nextPeriodRange.start.minusDays(lead)
        return DateRange(minOf(from, today), maxOf(state.nextPeriodRange.end, today)).takeIf { !today.isBefore(from) }
    }

    /**
     * True on the day to say a period may be near: the day before the range begins. When the range is long,
     * once more two days before the middle. Waiting for the middle alone missed a quarter of real periods.
     */
    fun headsUpDue(state: CycleState, today: LocalDate): Boolean {
        if (state.timing !is Timing.Expected || state.phase == Phase.Menstrual) return false
        return today.plusDays(1) == state.earliestLikely || today.plusDays(2) == state.nextPeriod && DAYS.between(state.earliestLikely, state.nextPeriod) >= 7
    }

    /** True on the day a restock reminder should go out: when the window opens, and once more four days later if something is still missing. */
    fun kitReminderDue(data: OryviData, today: LocalDate): Boolean {
        fun open(d: LocalDate) = state(data, d)?.let { kitWindow(it, d) } != null
        val now = state(data, today) ?: return false
        if (data.settings.kit.missing(now.cycleStart).isEmpty() || !open(today)) return false
        return !open(today.minusDays(1)) || open(today.minusDays(4)) && !open(today.minusDays(5))
    }

    /** At most one thing worth mentioning, most useful first. Typical ranges are FIGO's for adults and ACOG's for teens. */
    fun note(data: OryviData, state: CycleState, today: LocalDate): Note? {
        if (!data.settings.situation.hasPhases || state.timing is Timing.Paused) return null
        val normal = if (data.settings.age == AgeBand.Under18) 21..45 else 24..38
        val lastPeriod = periods(data, today).lastOrNull { DAYS.between(it.lastDay, today) > 1 }
        val year = state.completedLengths.take(HISTORY)
        val newest = year.firstOrNull()
        val periods = periods(data, today)
        val few = if (data.settings.hasPmos || data.settings.age == AgeBand.Under18 || data.settings.age == AgeBand.From45 || data.settings.situation == Situation.Perimenopause) 4 else 8
        val inYear = periods.count { it.start.isAfter(today.minusYears(1)) }
        val recent = periods.takeLast(3)
        val painful = recent.count { p -> data.logs.any { (d, l) -> !d.isBefore(p.start.minusDays(1)) && !d.isAfter(p.lastDay) && (l.pain ?: 0) >= 7 } }
        return when {
            painful >= 2 -> Note.StrongPain(painful, recent.size)
            // Only once a whole year has been logged, so a new user is never told this.
            periods.first().start.isBefore(today.minusYears(1)) && inYear < few -> Note.FewPeriods(inYear)
            lastPeriod != null && lastPeriod.days > 8 -> Note.LongPeriod(lastPeriod.days)
            newest != null && newest > normal.last -> Note.LongCycle(newest)
            newest != null && newest < normal.first -> Note.ShortCycle(newest)
            // Teens and perimenopause vary this much as a rule, so it isn't news.
            year.size >= 4 && year.max() - year.min() > 9 && data.settings.age != AgeBand.Under18 && !data.settings.hasPmos &&
                data.settings.situation != Situation.Perimenopause -> Note.WideVariation(year.min(), year.max())
            else -> null
        }
    }

    /** The phase shown for any day of the current cycle, past or still to come. */
    fun phaseOn(state: CycleState, day: Int): Phase = when {
        day == state.day -> state.phase
        day > state.lateAfterDay -> Phase.Late
        day > state.expectedLength -> state.spans.last().phase
        else -> state.spans.first { day in it.startDay..it.endDay }.phase
    }

    /** 0 is a closed bud, 1 is fully open. Drives the lotus. */
    fun bloom(state: CycleState, day: Float): Float {
        val length = state.expectedLength.toFloat()
        if (state.spans.any { it.phase == Phase.Between })
            return .1f + .45f * sin(PI.toFloat() * ((day - 1) / (length - 1)).coerceIn(0f, 1f))
        val ov = state.ovulationDay.coerceAtLeast(state.periodLength + 1).toFloat()
        fun ease(t: Float): Float { val x = t.coerceIn(0f, 1f); return x * x * (3 - 2 * x) }
        return if (day <= ov) 0.06f + 0.94f * ease((day - 1) / (ov - 1).coerceAtLeast(1f))
        else 1f - 0.86f * ease((day - ov) / (length - ov).coerceAtLeast(1f))
    }
}
