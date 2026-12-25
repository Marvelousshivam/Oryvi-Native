package space.oryvi.core

import java.time.temporal.ChronoUnit.DAYS

/** How many days today is past the end of the range, or 0 while it's still inside. Kept apart from the engine, which is frozen for the study. */
val CycleState.daysPastRange: Int
    get() = if (timing is Timing.Late) DAYS.between(nextPeriodRange.end, cycleStart.plusDays(day - 1L)).toInt().coerceAtLeast(0) else 0
