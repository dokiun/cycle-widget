package com.cyclewidget
import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.MenstruationPeriodRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.*
import java.time.temporal.ChronoUnit.DAYS
import kotlin.math.roundToInt
object CycleData {
 val read = HealthPermission.getReadPermission(MenstruationPeriodRecord::class)
 val history = HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY
 val background = HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND
 private fun prefs(c: Context) = c.getSharedPreferences("cycle", Context.MODE_PRIVATE)
 data class Period(val start: LocalDate, val endExclusive: LocalDate)
 data class State(val day: Int, val length: Int?, val duration: Int?, val shift: Int?, val active: Boolean, val updated: String)
 fun clear(c: Context) { prefs(c).edit().clear().apply() }
 fun permissions(client: HealthConnectClient): Set<String> = buildSet {
 add(read)
 if (client.features.getFeatureStatus(HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_HISTORY) == HealthConnectFeatures.FEATURE_STATUS_AVAILABLE) add(history)
 if (client.features.getFeatureStatus(HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_IN_BACKGROUND) == HealthConnectFeatures.FEATURE_STATUS_AVAILABLE) add(background)
 }
 suspend fun sync(c: Context, foreground: Boolean): String {
 if (HealthConnectClient.getSdkStatus(c) != HealthConnectClient.SDK_AVAILABLE) return "Health Connect no disponible"
 val client = HealthConnectClient.getOrCreate(c)
 val granted = client.permissionController.getGrantedPermissions()
 if (read !in granted) { clear(c); return "Sin permiso de menstruación" }
 if (!foreground && background !in granted) return "Abre la app para sincronizar"
 val zone = ZoneId.systemDefault()
 val now = Instant.now()
 val start = now.minusSeconds((if (history in granted) 365L else 30L)*86400)
 val records = mutableListOf<Period>()
 var token: String? = null
 do {
 val result = client.readRecords(ReadRecordsRequest(MenstruationPeriodRecord::class, TimeRangeFilter.between(start, now), pageToken = token))
 records += result.records.map {
 val s = it.startTime.atZone(it.startZoneOffset ?: zone).toLocalDate()
 val e = it.endTime.minusNanos(1).atZone(it.endZoneOffset ?: zone).toLocalDate().plusDays(1)
 Period(s,maxOf(s.plusDays(1),e))
 }
 token = result.pageToken
 } while(token != null)
 val merged = mutableListOf<Period>()
 for(r in records.sortedBy { it.start }) {
 val last = merged.lastOrNull()
 if(last != null && r.start < last.endExclusive) merged[merged.lastIndex] = Period(last.start,maxOf(last.endExclusive,r.endExclusive))
 else merged.add(r)
 }
 prefs(c).edit().putString("periods",merged.joinToString(";") { "${it.start},${it.endExclusive}" }).putString("updated",LocalDate.now().toString()).apply()
 return "${merged.size} períodos sincronizados"
 }
 fun state(c: Context,today: LocalDate=LocalDate.now()): State? {
 val p=prefs(c)
 val periods=p.getString("periods","").orEmpty().split(';').filter { it.contains(',') }.mapNotNull {
 runCatching { val a=it.split(','); Period(LocalDate.parse(a[0]),LocalDate.parse(a[1])) }.getOrNull()
 }.filter { it.start <= today }.sortedBy { it.start }
 val latest=periods.lastOrNull() ?: return null
 val intervals=periods.zipWithNext { a,b -> DAYS.between(a.start,b.start).toInt() }.filter { it>0 }.takeLast(6)
 val durations=periods.filter { it.endExclusive<=today }.takeLast(6).map { DAYS.between(it.start,it.endExclusive).toInt() }
 val mean=intervals.takeIf { it.isNotEmpty() }?.average()?.roundToInt()
 val duration=durations.takeIf { it.isNotEmpty() }?.average()?.roundToInt()
 val shift=if(intervals.size>=2) intervals.last()-intervals[intervals.lastIndex-1] else null
 return State(DAYS.between(latest.start,today).toInt()+1,mean,duration,shift,today<latest.endExclusive,p.getString("updated","").orEmpty())
 }
}