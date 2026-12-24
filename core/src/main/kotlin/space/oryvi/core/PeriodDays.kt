package space.oryvi.core

import java.time.LocalDate

/** Marking a whole period on the calendar by tapping days. */
object PeriodDays {
    /** Days that count as bleeding now, before anything is changed. */
    fun marked(data: OryviData): Set<LocalDate> = data.logs.filterValues { it.flow?.isPeriod == true }.keys + data.settings.knownStarts.filter { it !in data.logs }

    /**
     * What a tap on [day] leaves marked. The first tap away from any other bleeding fills in a whole period of the usual length,
     * so a past period takes one tap. Every other tap adds or removes that one day.
     */
    fun tap(marked: Set<LocalDate>, day: LocalDate, today: LocalDate, usual: Int): Set<LocalDate> {
        if (day.isAfter(today)) return marked
        if (day in marked) return marked - day
        if ((-NEAR..NEAR).any { day.plusDays(it) in marked }) return marked + day
        return marked + (0L until usual).map { day.plusDays(it) }.takeWhile { d -> !d.isAfter(today) && (1..2L).none { d.plusDays(it) in marked } }.ifEmpty { listOf(day) }
    }

    /** Changes only the flow of the days that changed. Flow levels, symptoms and notes already logged stay as they are. */
    fun save(data: OryviData, marked: Set<LocalDate>): OryviData {
        val before = marked(data); var out = data
        for (d in marked - before) out = out.withLog(d, out.draft(d).copy(flow = Flow.Medium))
        for (d in before - marked) out = out.withLog(d, out.draft(d).copy(flow = null))
        return out
    }

    private const val NEAR = 4L
}
