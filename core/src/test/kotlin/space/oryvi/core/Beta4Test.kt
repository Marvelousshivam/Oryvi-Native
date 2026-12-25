package space.oryvi.core

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.temporal.ChronoUnit.DAYS

class Beta4Test {
    private val start = LocalDate.of(2026, 12, 1)
    private fun person(gaps: List<Int>, varies: Boolean = false): OryviData {
        var d = OryviData(settings = CycleSettings(regularity = if (varies) Regularity.Varies else null)); var s = start
        for (gap in listOf(0) + gaps) { s = s.minusDays(gap.toLong()); for (i in 0L..4L) d = d.withLog(s.plusDays(i), DayLog(Flow.Medium)) }
        return d
    }
    private fun told(d: OryviData, lead: Int) = (0L..60L).filter { val day = start.plusDays(it); HeadsUp.due(CycleEngine.state(d, day)!!, day, lead) }

    @Test fun theReminderMovesByAsManyDaysAsAsked() {
        for (d in listOf(person(listOf(28, 29, 27, 28, 28)), person(listOf(38, 27, 45, 31, 36), true))) {
            val early = DAYS.between(start, CycleEngine.state(d, start)!!.earliestLikely); val usual = told(d, 1)
            for (lead in HeadsUp.CHOICES) {
                val days = told(d, lead)
                // Never while still bleeding, so a very early range can lose its first reminder but not the second.
                if (early - lead > 5) assertTrue("$lead: $days", early - lead in days)
                assertTrue("$lead: $days", days.size <= 2); assertEquals(usual.drop(1), days.filter { it != early - lead && it != early - 1 }.ifEmpty { usual.drop(1) })
            }
            assertEquals((0L..60L).filter { val day = start.plusDays(it); CycleEngine.headsUpDue(CycleEngine.state(d, day)!!, day) }, usual)
        }
    }

    /** Every word has to survive the trip into the email app, in any script. */
    @Test fun theEmailCarriesTheWholeMessage() {
        val text = Feedback.message("Chart is blank? 50% & more + \"quotes\" #1\nदूसरी लाइन, größer = besser", Feedback.facts("2.0.0-beta4", "Pixel 8, Android 14"))
        val link = java.net.URI(Feedback.link(text)); assertEquals("mailto", link.scheme)
        val (to, rest) = link.rawSchemeSpecificPart.split("?", limit = 2); assertEquals(Feedback.MAIL, to)
        val parts = rest.split("&").associate { it.substringBefore("=") to java.net.URLDecoder.decode(it.substringAfter("="), "UTF-8") }
        assertEquals(setOf("subject", "body"), parts.keys); assertEquals(text, parts.getValue("body").replace("\r\n", "\n")); assertFalse("+" in rest)
    }

    @Test fun feedbackNamesThePhoneOnlyWhenAsked() {
        assertEquals("Oryvi 2.0.0-beta4", Feedback.facts("2.0.0-beta4"))
        val phone = Feedback.phone("samsung", "SM-A515F", "17", Language.Hindi, 130)
        assertEquals("Samsung SM-A515F, Android 17, Hindi, text size 130%", phone)
        assertEquals("Pixel 8, Android 14, English, text size 100%", Feedback.phone("Pixel", "Pixel 8", "14", Language.English, 100))
        assertEquals("The chart is blank\n\nOryvi 2.0.0-beta4, $phone", Feedback.message("  The chart is blank\n", Feedback.facts("2.0.0-beta4", phone)))
    }
}
