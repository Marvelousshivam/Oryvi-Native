package space.oryvi.core

import org.junit.Assert.*
import org.junit.Test

class Beta5Test {
    /** "For you" only holds pages someone's own answers point to, and never a guess. */
    @Test fun forYouComesFromAnswersOnly() {
        assertEquals(emptyList<Article>(), Learn.fitting(CycleSettings()))
        val s = CycleSettings(conditions = setOf(Condition.Pmos), goal = Goal.Conceive)
        assertEquals(listOf("pmos", "ovulation"), Learn.fitting(s).map { it.id })
        assertEquals(listOf("pmos", "ovulation"), Learn.ordered(s).take(2).map { it.id })
    }
    @Test fun everyPageIsStillThere() = assertEquals(Learn.articles.map { it.id }.toSet(), Learn.ordered(CycleSettings(age = AgeBand.Under18)).map { it.id }.toSet())
}
