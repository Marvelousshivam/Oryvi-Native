package space.oryvi.core

import org.junit.Assert.*
import org.junit.Test

/** The Kotlin must give the same answers as docs/proof/forgetting.py and kinds.py, or the proof is about something else. */
class PredictionTest {
    private fun fit(centre: Double, width: Double, freedom: Double, kind: Kind, m0: Double, told: Int?, vararg h: Int) {
        val m = Fit(kind, m0, told, h.toList())
        assertEquals(centre, m.centre, 1e-5); assertEquals(width, m.width, 1e-5); assertEquals(freedom, m.freedom, 1e-5)
    }
    @Test fun oneKindMatchesTheProof() {
        val old = Kind(1.0, 3.7, 2.0, 2.5); val wide = Kind(1.0, 6.0, 6.0, 6.0); val pmos = Kind(1.0, 4.0, 4.0, 7.5)
        fit(29.3, 4.465423, 2.0, old, 29.3, null)
        fit(32.739092, 3.417623, 2.0, old, 29.3, 35)
        fit(28.407472, 3.246690, 2.0, old, 29.3, null, 28)
        fit(30.184240, 3.197282, 3.572500, old, 29.3, 30, 31, 27, 33)
        fit(28.537485, 13.015893, 5.152337, old, 29.3, 28, 28, 29, 27, 28, 60, 28)
        fit(33.211821, 7.336751, 7.572500, wide, 29.3, 34, 25, 44, 31)
        fit(35.974, 9.791621, 5.572500, pmos, 33.8, null, 38, 29, 52)
    }
    /** Expected values come from docs/proof/kinds.py, a separate version in Python. */
    @Test fun mixtureMatchesTheProof() {
        fun mix(low: Int, middle: Int, high: Int, on28: Double, s: CycleSettings, vararg h: Int) {
            val m = LengthModel.of(s, h.toList())
            assertEquals(listOf(low, middle, high), listOf(m.quantile(.1), m.quantile(.5), m.quantile(.9))); assertEquals(on28, m.chances[28 - LengthModel.MIN], 1e-7)
        }
        mix(23, 29, 37, .08204615, CycleSettings())
        mix(26, 28, 30, .28062142, CycleSettings(), 28, 29, 28, 27, 28)
        mix(21, 32, 45, .04113785, CycleSettings(), 24, 41, 30, 47, 27)
        mix(25, 30, 35, .08795257, CycleSettings(typicalCycle = 30), 31, 27, 33)
        mix(22, 33, 46, .03808711, CycleSettings(typicalCycle = 34, regularity = Regularity.Varies), 25, 44, 31)
        // Growing a day longer every cycle, and more cycles than are remembered.
        mix(31, 33, 36, .00978528, CycleSettings(), *IntArray(10) { 26 + it })
        mix(27, 29, 32, .14433026, CycleSettings(), *IntArray(28) { 28 + it % 2 * 2 }, 36)
        // Gaps that may be two cycles count for less: 46 days about half, 57 almost nothing.
        mix(22, 29, 36, .07846202, CycleSettings(), 28, 29, 28, 46, 28)
        mix(26, 28, 31, .20599396, CycleSettings(), 28, 29, 28, 57)
    }
    @Test fun learnsHowMuchSomeoneVariesFromTheirOwnCycles() {
        fun width(vararg h: Int) = LengthModel.of(CycleSettings(), h.toList()).let { it.quantile(.9) - it.quantile(.1) }
        assertTrue(width(28, 29, 28, 27, 28) <= 5); assertTrue(width(24, 41, 30, 47, 27) >= 18)
    }
    @Test fun chancesAddUp() {
        for (n in 0..6) assertEquals(1.0, LengthModel.of(CycleSettings(), List(n) { 26 + it * 2 }).chances.sum(), 1e-9)
    }
    @Test fun rangeNarrowsAsLogsBuildUp() {
        fun width(n: Int) = LengthModel.of(CycleSettings(), List(n) { 28 + it % 2 }).let { it.quantile(.9) - it.quantile(.1) }
        assertTrue(width(0) > width(2)); assertTrue(width(2) >= width(6)); assertTrue(width(6) >= width(12))
    }
    @Test fun oneOddCycleBarelyMovesTheAverage() {
        val calm = LengthModel.of(CycleSettings(), List(6) { 28 }).quantile(.5).toDouble()
        assertEquals(calm, LengthModel.of(CycleSettings(), listOf(28, 28, 41, 28, 28, 28)).quantile(.5).toDouble(), 1.0)
    }
    @Test fun saidTheyVaryGivesAWiderRange() {
        fun w(r: Regularity?) = LengthModel.of(CycleSettings(regularity = r), listOf(29)).let { it.quantile(.9) - it.quantile(.1) }
        assertTrue(w(Regularity.Varies) > w(null) + 5)
    }
    @Test fun quantilesRespectDaysAlreadyPassed() {
        val m = LengthModel.of(CycleSettings(), listOf(28, 28, 29))
        for (from in 15..90) for (q in listOf(.1, .5, .9)) assertTrue(m.quantile(q, from) >= from)
    }
    @Test fun missedLogIsSpottedButALongCycleIsNot() {
        val m = LengthModel.of(CycleSettings(), listOf(28, 29, 28, 27))
        assertTrue(m.looksLikeMissedLog(57)); assertFalse(m.looksLikeMissedLog(35)); assertFalse(m.looksLikeMissedLog(28))
    }
    @Test fun ovulationMatchesPublishedAverages() {
        assertEquals(16, LengthModel.ovulationDay(28)) // Johnson 2018: day 16 is most common
        val days = LengthModel.of(CycleSettings(), List(12) { 28 }).ovulationDays(.8)
        assertTrue(days.toString(), 16 in days && days.first in 11..14 && days.last in 17..20)
    }
}
