package space.oryvi.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.BasalBodyTemperatureRecord
import androidx.health.connect.client.records.MenstruationFlowRecord
import androidx.health.connect.client.records.MenstruationPeriodRecord
import androidx.health.connect.client.records.OvulationTestRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SkinTemperatureRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import space.oryvi.app.ui.OryviTheme
import space.oryvi.core.Body
import space.oryvi.core.DayLog
import space.oryvi.core.Flow
import space.oryvi.core.History
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.math.roundToInt
import kotlin.reflect.KClass

/**
 * Reads what other apps and watches have saved in Health Connect, Android's own store on this phone.
 * Oryvi never writes there, because any app allowed to read it could then learn about someone's period.
 */
class Health(private val c: Context, given: HealthConnectClient? = null) {
    class Reading(val body: Map<LocalDate, Body>, val temperatures: Map<LocalDate, Double>, val tests: Map<LocalDate, Boolean>)

    val available: Boolean get() = HealthConnectClient.getSdkStatus(c) == HealthConnectClient.SDK_AVAILABLE
    private val client by lazy { given ?: HealthConnectClient.getOrCreate(c) }

    suspend fun granted(): Set<String> = client.permissionController.getGrantedPermissions()
    suspend fun disconnect() = client.permissionController.revokeAllPermissions()

    /** Every day from [from] to today. Kinds that weren't allowed, or that nothing has saved, are left out. */
    suspend fun read(from: LocalDate, today: LocalDate): Reading {
        val ok = granted(); val zone = ZoneId.systemDefault()
        val span = TimeRangeFilter.between(from.atStartOfDay(zone).toInstant(), Instant.now())
        val body = sortedMapOf<LocalDate, Body>()
        fun put(d: LocalDate, change: (Body) -> Body) { if (!d.isBefore(from) && !d.isAfter(today)) body[d] = change(body[d] ?: Body()) }

        if (StepsRecord::class.permission() in ok) {
            // Totals come from Health Connect, which removes steps counted by both a watch and a phone.
            client.aggregateGroupByPeriod(AggregateGroupByPeriodRequest(setOf(StepsRecord.COUNT_TOTAL), TimeRangeFilter.between(from.atStartOfDay(), today.plusDays(1).atStartOfDay()), Period.ofDays(1)))
                // Today isn't over, so its steps would drag the average down.
                .forEach { day -> day.result[StepsRecord.COUNT_TOTAL]?.let { n -> val d = day.startTime.toLocalDate(); if (d.isBefore(today)) put(d) { it.copy(steps = n.toInt()) } } }
        }
        // Sleep belongs to the morning it ends on. The longest session wins, since two apps may save the same night.
        all(SleepSessionRecord::class, span, ok).groupBy { it.endTime.day(it.endZoneOffset, zone) }.forEach { (d, s) ->
            val minutes = s.maxOf { Duration.between(it.startTime, it.endTime).toMinutes() }.toInt()
            if (minutes in 60..1200) put(d) { it.copy(sleep = minutes) }
        }
        all(RestingHeartRateRecord::class, span, ok).groupBy { it.time.day(it.zoneOffset, zone) }.forEach { (d, r) -> put(d) { b -> b.copy(heart = r.map { it.beatsPerMinute }.average().roundToInt()) } }
        // Older phones don't know about skin temperature.
        runCatching { all(SkinTemperatureRecord::class, span, ok) }.getOrNull().orEmpty().groupBy { it.endTime.day(it.endZoneOffset, zone) }.forEach { (d, r) ->
            val t = r.flatMap { it.deltas }.map { it.delta.inCelsius }; if (t.isNotEmpty()) put(d) { it.copy(skin = (t.average() * 100).roundToInt() / 100.0) }
        }
        val temperatures = all(BasalBodyTemperatureRecord::class, span, ok).groupBy { it.time.day(it.zoneOffset, zone) }.mapValues { (_, r) -> (r.first().temperature.inCelsius * 100).roundToInt() / 100.0 }.filterValues { it in 34.0..42.0 }
        val tests = all(OvulationTestRecord::class, span, ok).filter { it.result == OvulationTestRecord.RESULT_POSITIVE || it.result == OvulationTestRecord.RESULT_NEGATIVE }
            .groupBy { it.time.day(it.zoneOffset, zone) }.mapValues { (_, r) -> r.any { it.result == OvulationTestRecord.RESULT_POSITIVE } }
        return Reading(body, temperatures, tests)
    }

    /** Periods other apps have saved, for the person to check before they're added. */
    suspend fun periods(today: LocalDate): History.Found {
        val ok = granted(); val zone = ZoneId.systemDefault()
        // Without the extra permission, Android only shows the last 30 days.
        val from = if (HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY in ok) today.minusYears(10) else today.minusDays(29)
        val span = TimeRangeFilter.between(from.atStartOfDay(zone).toInstant(), Instant.now()); val logs = sortedMapOf<LocalDate, DayLog>()
        for (p in all(MenstruationPeriodRecord::class, span, ok)) {
            var d = p.startTime.day(p.startZoneOffset, zone); val end = p.endTime.day(p.endZoneOffset, zone); var n = 0
            while (!d.isAfter(end) && !d.isAfter(today) && n++ < 14) { logs[d] = DayLog(Flow.Medium); d = d.plusDays(1) }
        }
        for (f in all(MenstruationFlowRecord::class, span, ok)) logs[f.time.day(f.zoneOffset, zone)] = DayLog(when (f.flow) {
            MenstruationFlowRecord.FLOW_LIGHT -> Flow.Light; MenstruationFlowRecord.FLOW_HEAVY -> Flow.Heavy; else -> Flow.Medium
        })
        return History.Found(logs, 0)
    }

    private suspend fun <T : Record> all(kind: KClass<T>, span: TimeRangeFilter, ok: Set<String>): List<T> {
        if (kind.permission() !in ok) return emptyList()
        val out = mutableListOf<T>(); var page: String? = null
        do { val r = client.readRecords(ReadRecordsRequest(kind, span, pageToken = page)); out += r.records; page = r.pageToken } while (page != null)
        return out
    }
    private fun Instant.day(offset: ZoneOffset?, zone: ZoneId): LocalDate = if (offset != null) atOffset(offset).toLocalDate() else atZone(zone).toLocalDate()

    companion object {
        private fun KClass<out Record>.permission() = HealthPermission.getReadPermission(this)
        val body = setOf(StepsRecord::class, SleepSessionRecord::class, RestingHeartRateRecord::class, SkinTemperatureRecord::class, BasalBodyTemperatureRecord::class, OvulationTestRecord::class).map { it.permission() }.toSet()
        val periods = setOf(MenstruationPeriodRecord::class.permission(), HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY)
    }
}

/** Shown by Android when someone asks why Oryvi wants health data. */
class HealthWhyActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OryviTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(22.dp), Arrangement.spacedBy(14.dp)) {
                        Text(tr("Why Oryvi asks for health data"), style = MaterialTheme.typography.headlineMedium)
                        for (line in HEALTH_WHY) Text(tr(line), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}

val HEALTH_WHY = listOf(
    "Waking temperature and ovulation tests show when ovulation happened. That makes the next period easier to predict.",
    "Resting heart rate, skin temperature, sleep and steps are shown next to your cycle, so you can see your own patterns. They don't change predictions.",
    "Periods saved by other apps can be brought in, after you check them.",
    "Oryvi only reads. It never adds anything to Health Connect, so other apps can't learn about your cycle from Oryvi.",
    "What it reads is kept in Oryvi's encrypted record on this phone. Oryvi has no internet access.",
)
