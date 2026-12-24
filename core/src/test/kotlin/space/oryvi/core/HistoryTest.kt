package space.oryvi.core

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class HistoryTest {
    private val today = LocalDate.of(2026, 12, 23)
    private fun d(m: Int, day: Int, y: Int = 2026) = LocalDate.of(y, m, day)
    private fun starts(text: String) = History.read(text, today).periods.map { it.start }

    @Test fun datesInManyStyles() {
        assertEquals(listOf(d(9, 3), d(10, 1), d(10, 30), d(11, 27)), starts("My periods: 3 Sept 2026, 1st October 2026\n30-10-2026 and Nov 27, 2026"))
        assertEquals(listOf(d(10, 1), d(10, 29)), starts("2026-10-01\n2026/10/29"))
    }
    @Test fun worksOutDayAndMonthOrder() {
        assertEquals(listOf(d(9, 3), d(10, 1), d(10, 30)), starts("03/09/2026 01/10/2026 30/10/2026"))
        assertEquals(listOf(d(9, 3), d(10, 1), d(10, 30)), starts("09/03/2026 10/01/2026 10/30/2026"))
        // Nothing above 12, so the gaps decide.
        assertEquals(listOf(d(9, 3), d(10, 1), d(10, 29).withDayOfMonth(29)), starts("3/9/26, 1/10/26, 29/10/26"))
        assertEquals(listOf(d(8, 5), d(9, 2), d(10, 1)), starts("8/5/2026, 9/2/2026, 10/1/2026"))
    }
    @Test fun dayByDaySpreadsheet() {
        val f = History.read("Date;Temperature;Bleeding\n2026-10-01;36.4;heavy\n2026-10-02;36.5;2\n2026-10-03;36.5;spotting\n2026-10-04;36.6;\n2026-10-05;36.6;none\n2026-10-29;36.5;light", today)
        assertEquals(mapOf(d(10, 1) to DayLog(Flow.Heavy), d(10, 2) to DayLog(Flow.Medium), d(10, 3) to DayLog(Flow.Spotting), d(10, 29) to DayLog(Flow.Light)), f.logs)
    }
    @Test fun startAndEndSpreadsheet() {
        val f = History.read("Period start,Period end,Cycle length\n01/10/2026,05/10/2026,28\n29/10/2026,01/11/2026,27\n", today)
        assertEquals(listOf(5, 4), f.periods.map { it.days }); assertEquals(listOf(d(10, 1), d(10, 29)), f.periods.map { it.start })
    }
    @Test fun wholeCyclesGiveOnlyTheirFirstDay() =
        assertEquals(listOf(1, 1), History.read("start date,end date\n2026-10-01,2026-10-28\n2026-10-29,2026-11-25", today).periods.map { it.days })
    @Test fun jsonFromAnyApp() {
        assertEquals(listOf(d(10, 1), d(10, 29)), starts("""[{"date":"2026-10-01","type":"period","value":{"option":"heavy"}},{"date":"2026-10-02","type":"period","value":{"option":"light"}},{"date":"2026-10-10","type":"mood","value":[{"option":"happy"}]},{"date":"2026-10-29","type":"period","value":{"option":"medium"}}]"""))
        assertEquals(listOf(d(10, 1), d(10, 29)), starts("""{"user":{"born":"1999-01-02"},"data":[{"day":"2026-10-01T00:00:00.000Z","period":"heavy"},{"day":"2026-10-12T00:00:00.000Z","pain":["cramps"]},{"day":"2026-10-29T00:00:00.000Z","period":"light"}]}"""))
        assertEquals(listOf(d(10, 1), d(10, 29)), starts("""{"operationalData":{"cycles":[{"period_start_date":"2026-10-01 00:00:00","period_end_date":"2026-10-05"},{"period_start_date":"2026-10-29 00:00:00"}]}}"""))
    }
    @Test fun clueFile() {
        val f = History.read("""[{"date":"2026-10-01","type":"period","id":"a","value":{"option":"heavy"}},{"date":"2026-10-02","type":"period","value":{"option":"light"}},{"date":"2026-10-01","type":"pain","value":[{"option":"period_cramps"},{"option":"something_new"}]},
            {"date":"2026-10-02","type":"feelings","value":[{"option":"sad"}]},{"date":"2026-10-14","type":"tests","value":[{"option":"ovulation_positive"}]},{"date":"2026-10-20","type":"spotting","value":{"option":"red"}},{"date":"2026-10-30","type":"period","value":{"option":"medium"}},{"date":"2026-10-21","type":"exercise","value":[{"option":"running"}]}]""", today)
        assertEquals(mapOf(d(10, 1) to DayLog(Flow.Heavy, setOf("Cramps")), d(10, 2) to DayLog(Flow.Light, mood = "Sad"), d(10, 14) to DayLog(ovulationTest = true), d(10, 20) to DayLog(Flow.Spotting), d(10, 30) to DayLog(Flow.Medium)), f.logs)
        assertEquals(0, f.skipped); assertEquals(listOf(d(10, 1), d(10, 30)), f.periods.map { it.start })
    }
    @Test fun floFile() {
        val f = History.read("""{"user":{"birthday":"1999-01-02"},"operationalData":{"cycles":[{"period_start_date":"2026-10-01","period_end_date":"2026-10-05"},{"period_start_date":"2026-10-29","period_end_date":""},{"period_start_date":"2026-12-21","period_end_date":"2026-12-26"}],
            "point_events_manual_v2":[{"date":"2026-10-14","category":"OvulationTest","subcategory":"Positive"},{"date":"2026-10-13","category":"OvulationTest","subcategory":"Negative"},{"date":"2026-10-02","category":"Symptom","subcategory":"Cramps"},{"date":"2026-10-03","category":"Sex","subcategory":"Unprotected"}]}}""", today)
        assertEquals(listOf(5, 1, 3), f.periods.map { it.days }); assertEquals(listOf(d(10, 1), d(10, 29), d(12, 21)), f.periods.map { it.start })
        assertEquals(DayLog(Flow.Medium, setOf("Cramps")), f.logs[d(10, 2)]); assertEquals(true, f.logs[d(10, 14)]!!.ovulationTest); assertEquals(false, f.logs[d(10, 13)]!!.ovulationTest); assertEquals(DayLog(Flow.Medium), f.logs[d(10, 3)])
    }
    @Test fun dripFile() {
        val f = History.read("date,temperature.value,temperature.exclude,temperature.time,bleeding.value,bleeding.exclude,pain.cramps,pain.tenderBreasts,mood.happy,note.value\n2026-10-01,36.45,false,07:00,3,false,true,,,\"first, day\"\n2026-10-02,37.9,true,07:00,0,false,,,true,\n2026-10-03,36.5,,,2,true,,true,,\n2026-10-29,,,,1,false,,,,\n", today)
        assertEquals(DayLog(Flow.Heavy, setOf("Cramps"), note = "first, day", temperature = 36.45), f.logs[d(10, 1)]); assertEquals(DayLog(Flow.Spotting, mood = "Happy"), f.logs[d(10, 2)])
        assertEquals(DayLog(symptoms = setOf("Breast tenderness"), temperature = 36.5), f.logs[d(10, 3)]); assertEquals(DayLog(Flow.Light), f.logs[d(10, 29)])
    }
    private fun zip(vararg files: Pair<String, String>) = java.io.ByteArrayOutputStream().also { o -> java.util.zip.ZipOutputStream(o).use { z -> for ((n, t) in files) { z.putNextEntry(java.util.zip.ZipEntry(n)); z.write(t.toByteArray()); z.closeEntry() } } }.toByteArray()
    @Test fun zippedFiles() {
        val z = zip("settings.json" to """{"theme":"dark"}""", "daily entries.csv" to "Date,Bleeding\n2026-10-01,heavy\n2026-10-29,light", "photo.png" to "x")
        assertEquals(listOf(d(10, 1), d(10, 29)), History.read(z, today).periods.map { it.start }); assertFalse(History.locked(z))
        val shut = z.copyOf().also { it[6] = (it[6].toInt() or 1).toByte() }; assertTrue(History.locked(shut)); assertThrows(IllegalArgumentException::class.java) { History.read(shut, today) }
        assertThrows(IllegalArgumentException::class.java) { History.read(zip("a.json" to "{}"), today) }
        assertEquals(listOf(d(10, 1)), History.read("2026-10-01".toByteArray(), today).periods.map { it.start })
        // A small file that unpacks into a huge one is refused.
        assertThrows(IllegalArgumentException::class.java) { History.read(zip("big.csv" to "0".repeat(30_000_000)), today) }
    }
    @Test fun ownSpreadsheetStillWorks() {
        val data = OryviData().withLog(d(10, 1), DayLog(Flow.Heavy, setOf("Cramps"), "Tired", "note", 6))
        assertEquals(data.logs, History.read(Csv.export(data), today).logs)
    }
    @Test fun futureAndBrokenDatesAreCounted() {
        val f = History.read("2026-10-01, 2027-03-01, 2026-02-31", today); assertEquals(2, f.skipped); assertEquals(1, f.logs.size)
    }
    @Test fun nothingUsefulIsRefused() {
        for (t in listOf("", "hello there", "a,b\n1,2", "{}", "[1,2]", """{"steps":[{"date":"2026-10-01","count":200}]}"""))
            assertThrows(t, IllegalArgumentException::class.java) { History.read(t, today) }
    }
}
