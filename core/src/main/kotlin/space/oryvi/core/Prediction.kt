package space.oryvi.core

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * The maths in plan.md, section 3. A person's next cycle length is a spread of chances, not a number.
 * It starts from published averages and moves towards the person's own cycles as they log.
 */
/** A kind of person: how common, how far their usual length sits from average ([tau]), and how much their own cycles vary ([s0], believed as if from [nu0] cycles).
 * Each cycle counts [keep] times as much as the one after it: near 1 for someone whose usual length stays put, lower for someone whose length is changing. */
internal class Kind(val share: Double, val tau: Double, val nu0: Double, val s0: Double, val keep: Double = .85)

/** One kind of person's prediction: a Student-t curve after learning from [lengths], each believed as much as its share of [trust] (1 when left out). */
internal class Fit(kind: Kind, m0: Double, told: Int?, lengths: List<Int>, trust: List<Double>? = null) {
    val centre: Double
    val width: Double
    val freedom: Double

    init {
        val tau = kind.tau; val nu0 = kind.nu0; val s0 = kind.s0
        val precision = 1 / (tau * tau) + if (told == null) 0.0 else 1 / (TOLD_ERROR * TOLD_ERROR)
        val v = 1 / precision
        val m = v * (m0 / (tau * tau) + if (told == null) 0.0 else told / (TOLD_ERROR * TOLD_ERROR))
        val n = lengths.size
        if (n == 0) {
            centre = m; width = sqrt(s0 * s0 + v); freedom = nu0
        } else {
            val h = lengths.map { it.toDouble() }
            val used = if (n < 3) h else {
                val med = h.median()
                val mad = 1.4826 * h.map { abs(it - med) }.median()
                val limit = 2.5 * sqrt((nu0 * s0 * s0 + n * mad * mad) / (nu0 + n))
                h.map { it.coerceIn(med - limit, med + limit) }
            }
            // Older cycles fade a little, so the prediction follows a length that slowly changes.
            val w = List(n) { kind.keep.pow(n - 1 - it) * (trust?.get(it) ?: 1.0) }
            val count = w.sum()
            val mean = used.zip(w).sumOf { (x, k) -> x * k } / count
            freedom = nu0 + maxOf(count, 1.0) - 1
            val s2 = (nu0 * s0 * s0 + if (n > 1) h.zip(w).sumOf { (x, k) -> k * (x - mean) * (x - mean) } else 0.0) / freedom
            val post = 1 / (1 / v + count / s2)
            centre = post * (m / v + count * mean / s2)
            width = sqrt(s2 + post)
        }
    }

    private fun density(x: Double) = (1 + ((x - centre) / width).pow(2) / freedom).pow(-(freedom + 1) / 2)
    private val total by lazy(LazyThreadSafetyMode.NONE) { (LengthModel.MIN..LengthModel.MAX).sumOf { density(it.toDouble()) } }
    fun chance(length: Int) = density(length.toDouble()) / total

    private companion object {
        const val TOLD_ERROR = 3.0
        fun List<Double>.median(): Double {
            val s = sorted(); val i = s.size / 2
            return if (s.size % 2 == 1) s[i] else (s[i - 1] + s[i]) / 2
        }
    }
}

/** Learns one person's cycles in order, and can predict the next one at any point. */
internal class Learner(private val settings: CycleSettings) {
    private val kinds = LengthModel.kinds(settings)
    // Bull 2019, table 2. Under 18 is our own estimate from ACOG's 21 to 45 day range.
    private val m0 = if (settings.hasPmos) when (settings.age) {
        // Apple Women's Health Study 2025, PMOS group, weighted by its number of cycles at each age.
        AgeBand.Under18 -> 36.4
        AgeBand.From18 -> 35.7
        AgeBand.From25 -> 33.8
        AgeBand.From35 -> 32.1
        AgeBand.From45 -> 31.1
        null -> 32.9
    } else when (settings.age) {
        AgeBand.Under18 -> 32.0
        AgeBand.From18 -> 30.3
        AgeBand.From25 -> 29.5
        AgeBand.From35 -> 28.0
        AgeBand.From45 -> 27.4
        null -> 29.3
    }
    private val lengths = mutableListOf<Int>()
    private val trust = mutableListOf<Double>()
    /** For each cycle, how well each kind predicted it from the ones before. */
    private val scores = mutableListOf<DoubleArray>()
    private var next: LengthModel? = null

    val model: LengthModel get() = next ?: run {
        val fits = kinds.map { Fit(it, m0, settings.typicalCycle, lengths.takeLast(MEMORY), trust.takeLast(MEMORY)) }
        val logs = DoubleArray(kinds.size) { k -> ln(kinds[k].share) + scores.takeLast(MEMORY).sumOf { it[k] } }
        val top = logs.max(); val w = DoubleArray(kinds.size) { exp(logs[it] - top) }; val total = w.sum()
        LengthModel(fits, DoubleArray(w.size) { w[it] / total })
    }.also { next = it }

    fun add(length: Int) {
        // A gap that may well be two cycles counts for less, instead of all or nothing.
        val sure = 1 - model.twoCycles(length)
        // The small floor keeps one very odd cycle from ruling a kind out for good.
        if (kinds.size > 1) scores += model.fits.let { f -> DoubleArray(f.size) { sure * ln(f[it].chance(length) + 1e-4) } }
        lengths += length; trust += sure; next = null
    }

    private companion object { const val MEMORY = 24 }
}

/** The kinds of person mixed by how well each explains what's been logged. [weights] add up to 1. */
internal class LengthModel(val fits: List<Fit>, private val weights: DoubleArray, private val seen: Seen? = null) {
    /**
     * Ovulation on cycle day [day], give or take [error], for someone whose luteal phase runs [longer] days over average.
     * [doubt] leaves room for a wrong sign, see [Ovulation.doubt]. If no period follows, the prediction drifts back to plain dates.
     */
    class Seen(val day: Int, val error: Double, val longer: Double, val doubt: Double)

    /**
     * The same prediction once ovulation is known. The time from there to the next period varies far less than the time before it,
     * so every length is weighed by how well it fits. Checked on real cycles in research/ovulation.md.
     */
    fun knowing(s: Seen) = LengthModel(fits, weights, s)
    private fun fits(length: Int): Double {
        if (seen == null) return 1.0
        val off = length - seen.day - lutealMean(length) - seen.longer
        return seen.doubt + (1 - seen.doubt) * exp(-off * off / (2 * (OWN_LUTEAL * OWN_LUTEAL + seen.error * seen.error)))
    }

    private val centre = fits.indices.sumOf { weights[it] * fits[it].centre }

    /** Chance of each whole length from [MIN] to [MAX]. */
    val chances: DoubleArray by lazy(LazyThreadSafetyMode.NONE) {
        DoubleArray(MAX - MIN + 1) { i -> plain[i] * fits(MIN + i) }
            // A sign that no length can explain, such as a mistyped day, is ignored.
            .let { a -> val total = a.sum(); if (total < 1e-9) plain else DoubleArray(a.size) { a[it] / total } }
    }

    /** The first length by which [share] of cycles have ended, given it has already reached [atLeast] days. */
    fun quantile(share: Double, atLeast: Int = MIN): Int {
        val from = (atLeast.coerceIn(MIN, MAX)) - MIN
        var left = share * (from..chances.lastIndex).sumOf { chances[it] }
        for (i in from..chances.lastIndex) { left -= chances[i]; if (left <= 1e-12) return MIN + i }
        return MAX
    }

    /** The chances from dates alone. */
    private val plain by lazy(LazyThreadSafetyMode.NONE) { DoubleArray(MAX - MIN + 1) { i -> fits.indices.sumOf { weights[it] * fits[it].chance(MIN + i) } } }

    /** Chance that a gap is really two cycles with a forgotten period between them. Two cycles are two draws from this person's own lengths. */
    fun twoCycles(gap: Int): Double {
        // Anything near the usual length can't be two cycles. This settles most gaps without the sums below.
        if (gap < 1.4 * centre || gap !in MIN..MAX) return if (gap > MAX) 1.0 else 0.0
        val one = (1 - MISSED) * plain[gap - MIN]
        val two = MISSED * (MIN..gap - MIN).sumOf { plain[it - MIN] * plain[gap - it - MIN] }
        return two / (one + two)
    }

    /** True when a gap is better explained by one forgotten period than by one long cycle. */
    fun looksLikeMissedLog(gap: Int): Boolean = twoCycles(gap) > .5

    /** Range of cycle days likely to hold ovulation: length minus luteal phase, both as spreads. */
    fun ovulationDays(share: Double): IntRange {
        val out = DoubleArray(MAX + 1)
        for (i in chances.indices) {
            val length = MIN + i
            val mean = lutealMean(length)
            val weights = LUTEAL.map { exp(-((it - mean) / 2.3).pow(2) / 2) }
            val total = weights.sum()
            LUTEAL.forEachIndexed { k, l -> if (length > l) out[length - l] += chances[i] * weights[k] / total }
        }
        val sum = out.sum()
        fun at(q: Double): Int { var c = 0.0; for (d in out.indices) { c += out[d]; if (c >= q * sum) return d }; return MAX }
        return at((1 - share) / 2)..at((1 + share) / 2)
    }

    companion object {
        const val MIN = 15
        const val MAX = 90
        private const val MISSED = 0.05
        private val LUTEAL = 5..20
        /** How much one person's luteal phase varies, in days. */
        private const val OWN_LUTEAL = 2.0

        /** Bull 2019, table 1. */
        fun lutealMean(length: Int): Double = when {
            length < 21 -> 8.0
            length < 25 -> 11.0
            length < 31 -> 12.4
            else -> 12.9
        }

        fun ovulationDay(length: Int): Int = (length - lutealMean(length)).roundToInt()

        // How these were chosen: research/tuning.md. All from simulated people who are not used to judge the result.
        /** Steady, ordinary and irregular, each either staying put (6 in 10) or changing over the months (4 in 10). */
        private val ANYONE = listOf(Kind(.35, 3.0, 6.0, 1.3), Kind(.36, 3.0, 6.0, 2.8), Kind(.29, 5.0, 6.0, 8.0))
            .let { k -> k.map { Kind(it.share * .6, it.tau, it.nu0, it.s0, .93) } + k.map { Kind(it.share * .4, it.tau, it.nu0, it.s0, .5) } }
        /** With swings this wide, a slow change can't be told from chance, so these have one speed. */
        private val VARIES = listOf(Kind(.2, 4.0, 6.0, 3.0, .93), Kind(.4, 5.0, 6.0, 6.0, .93), Kind(.4, 5.0, 6.0, 10.0, .93))
        /** Splitting this group made no real difference. */
        private val PMOS = listOf(Kind(1.0, 4.0, 4.0, 7.5, .93))

        fun of(s: CycleSettings, lengths: List<Int> = emptyList()) = Learner(s).also { l -> lengths.forEach(l::add) }.model
        fun kinds(s: CycleSettings): List<Kind> = when {
            s.hasPmos -> PMOS
            s.varies -> VARIES
            else -> ANYONE
        }
    }
}
