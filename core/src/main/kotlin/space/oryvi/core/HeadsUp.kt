package space.oryvi.core

import java.time.LocalDate
import java.time.temporal.ChronoUnit.DAYS

object HeadsUp {
    /** How many days ahead someone can ask to be told. */
    val CHOICES = 1..7

    /** [CycleEngine.headsUpDue] with the first reminder moved [lead] days ahead of the range. The second one, for long ranges, stays where it is. */
    fun due(state: CycleState, today: LocalDate, lead: Int): Boolean {
        if (lead <= 1) return CycleEngine.headsUpDue(state, today)
        if (state.timing !is Timing.Expected || state.phase == Phase.Menstrual) return false
        return today.plusDays(lead.toLong()) == state.earliestLikely || today.plusDays(2) == state.nextPeriod && DAYS.between(state.earliestLikely, state.nextPeriod) >= 7
    }
}
