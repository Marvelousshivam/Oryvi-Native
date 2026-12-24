package space.oryvi.app

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.BasalBodyTemperatureRecord
import androidx.health.connect.client.records.MenstruationFlowRecord
import androidx.health.connect.client.records.MenstruationPeriodRecord
import androidx.health.connect.client.records.OvulationTestRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.testing.FakeHealthConnectClient
import androidx.health.connect.client.testing.FakePermissionController
import androidx.health.connect.client.units.Temperature
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import space.oryvi.core.Flow
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Made-up records in a made-up Health Connect. The real one on the phone is never opened here. */
class HealthTest {
    private val zone = ZoneId.systemDefault(); private val today = LocalDate.now(); private val m = Metadata.manualEntry()
    private fun at(daysAgo: Long, hour: Int): Instant = today.minusDays(daysAgo).atTime(hour, 0).atZone(zone).toInstant()
    private fun off(i: Instant) = zone.rules.getOffset(i)
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun allow(vararg words: String) = FakePermissionController(false).apply { replaceGrantedPermissions((Health.body + Health.periods).filter { p -> words.any { it in p } }.toSet()) }
    private fun health(allowed: FakePermissionController, vararg r: androidx.health.connect.client.records.Record): Health {
        val c: HealthConnectClient = FakeHealthConnectClient(permissionController = allowed); runBlocking { c.insertRecords(r.toList()) }; return Health(context, c)
    }
    private val night = SleepSessionRecord(at(3, 23), off(at(3, 23)), at(2, 7), off(at(2, 7)), m)
    private fun heart(daysAgo: Long, hour: Int, beats: Long) = at(daysAgo, hour).let { RestingHeartRateRecord(it, off(it), beats, m) }
    private fun test(daysAgo: Long, result: Int) = at(daysAgo, 9).let { OvulationTestRecord(it, off(it), result, m) }

    @Test fun eachReadingLandsOnItsDay() = runBlocking {
        val t = at(2, 6)
        val r = health(allow("SLEEP", "HEART", "TEMPERATURE", "OVULATION"), night, heart(2, 6, 60), heart(2, 8, 64), BasalBodyTemperatureRecord(t, off(t), m, Temperature.celsius(36.52), 0),
            test(4, OvulationTestRecord.RESULT_NEGATIVE), test(3, OvulationTestRecord.RESULT_POSITIVE), test(1, OvulationTestRecord.RESULT_INCONCLUSIVE)).read(today.minusDays(29), today)
        // The night belongs to the morning it ended on.
        assertEquals(480, r.body[today.minusDays(2)]?.sleep); assertNull(r.body[today.minusDays(3)]?.sleep); assertEquals(62, r.body[today.minusDays(2)]?.heart)
        assertEquals(mapOf(today.minusDays(2) to 36.52), r.temperatures); assertEquals(mapOf(today.minusDays(4) to false, today.minusDays(3) to true), r.tests)
    }
    @Test fun onlyWhatWasAllowedIsRead() = runBlocking {
        val r = health(allow("SLEEP"), night, heart(2, 6, 60), test(3, OvulationTestRecord.RESULT_POSITIVE)).read(today.minusDays(29), today)
        assertEquals(480, r.body[today.minusDays(2)]?.sleep); assertNull(r.body[today.minusDays(2)]?.heart); assertTrue(r.tests.isEmpty())
        val none = health(allow(), night, heart(2, 6, 60)).read(today.minusDays(29), today); assertTrue(none.body.isEmpty())
    }
    @Test fun oldPeriodsAreFoundWithTheirFlow() = runBlocking {
        fun period(daysAgo: Long, days: Long) = MenstruationPeriodRecord(at(daysAgo, 8), off(at(daysAgo, 8)), at(daysAgo - days + 1, 20), off(at(daysAgo - days + 1, 20)), m)
        val heavy = at(19, 12).let { MenstruationFlowRecord(it, off(it), m, MenstruationFlowRecord.FLOW_HEAVY) }
        val f = health(allow("MENSTRUATION", "HISTORY"), period(76, 5), period(48, 4), period(20, 5), heavy).periods(today)
        assertEquals(listOf(76L, 48L, 20L).map { today.minusDays(it) }, f.periods.map { it.start }); assertEquals(listOf(5, 4, 5), f.periods.map { it.days })
        assertEquals(Flow.Heavy, f.logs[today.minusDays(19)]?.flow)
        // Without permission for older data, only the last month can be read.
        assertEquals(listOf(today.minusDays(20)), health(allow("MENSTRUATION"), period(76, 5), period(20, 5)).periods(today).periods.map { it.start })
    }
}
