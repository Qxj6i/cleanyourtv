package com.gathin.tvhome

import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.*

data class PrayerLocation(val name: String, val latitude: Double, val longitude: Double, val zone: String)
data class PrayerDay(val fajr: String, val sunrise: String, val dhuhr: String, val asr: String, val maghrib: String, val isha: String, val nextName: String, val nextAtMillis: Long)

object OnePrayer {
    val cities = listOf(
        PrayerLocation("أحد المسارحة",16.7100,42.9500,"Asia/Riyadh"),
        PrayerLocation("جازان",16.8892,42.5511,"Asia/Riyadh"),
        PrayerLocation("الرياض",24.7136,46.6753,"Asia/Riyadh"),
        PrayerLocation("مكة المكرمة",21.3891,39.8579,"Asia/Riyadh"),
        PrayerLocation("جدة",21.4858,39.1925,"Asia/Riyadh"),
        PrayerLocation("المدينة المنورة",24.5247,39.5692,"Asia/Riyadh"),
        PrayerLocation("الدمام",26.4207,50.0888,"Asia/Riyadh"),
        PrayerLocation("دبي",25.2048,55.2708,"Asia/Dubai"),
        PrayerLocation("القاهرة",30.0444,31.2357,"Africa/Cairo")
    )

    // Solar-position approximation; MWL uses 18° Fajr / 17° Isha.
    // Umm al-Qura uses 18.5° Fajr and 90 minutes after Maghrib (120 in Ramadan).
    fun calculate(location: PrayerLocation, date: LocalDate = LocalDate.now(ZoneId.of(location.zone)), ummAlQura: Boolean = true): PrayerDay {
        val day = date.dayOfYear.toDouble()
        val gamma = 2.0 * Math.PI / 365.0 * (day - 1.0)
        val decl = 0.006918 - 0.399912*cos(gamma) + 0.070257*sin(gamma) - 0.006758*cos(2*gamma) + 0.000907*sin(2*gamma) - 0.002697*cos(3*gamma) + 0.00148*sin(3*gamma)
        val eq = 229.18 * (0.000075 + 0.001868*cos(gamma) - 0.032077*sin(gamma) - 0.014615*cos(2*gamma) - 0.040849*sin(2*gamma))
        val lat = Math.toRadians(location.latitude)
        val zone = ZoneId.of(location.zone).rules.getOffset(date.atTime(12,0).atZone(ZoneId.of(location.zone)).toInstant()).totalSeconds / 3600.0
        val noon = 720.0 - 4.0*location.longitude - eq + zone*60.0
        fun angleTime(angle: Double, morning: Boolean): Double {
            val c = (sin(Math.toRadians(-angle)) - sin(lat)*sin(decl)) / (cos(lat)*cos(decl))
            val h = Math.toDegrees(acos(c.coerceIn(-1.0,1.0))) * 4.0
            return noon + if (morning) -h else h
        }
        val fajr = angleTime(if (ummAlQura) 18.5 else 18.0, true)
        val sunrise = angleTime(0.833, true)
        val dhuhr = noon + 2.0
        val asrAltitude = atan(1.0 / (1.0 + tan(abs(lat-decl))))
        val asrHour = Math.toDegrees(acos(((sin(asrAltitude)-sin(lat)*sin(decl))/(cos(lat)*cos(decl))).coerceIn(-1.0,1.0))) * 4.0
        val asr = noon + asrHour
        val maghrib = angleTime(0.833, false)
        val isRamadan = runCatching { java.time.chrono.HijrahDate.from(date).get(java.time.temporal.ChronoField.MONTH_OF_YEAR) == 9 }.getOrDefault(false)
        val isha = if (ummAlQura) maghrib + if (isRamadan) 120.0 else 90.0 else angleTime(17.0,false)
        val values = listOf("الفجر" to fajr,"الشروق" to sunrise,"الظهر" to dhuhr,"العصر" to asr,"المغرب" to maghrib,"العشاء" to isha)
        fun fmt(m: Double): String {
            val total = ((m.roundToInt() % 1440) + 1440) % 1440
            return "%02d:%02d".format(total/60,total%60)
        }
        val zoneId = ZoneId.of(location.zone)
        val nowMillis = System.currentTimeMillis()
        val safeThreshold = nowMillis + 15_000L
        val candidates = values.map { (name, minute) ->
            val localDateTime = date.atStartOfDay().plusSeconds((minute * 60.0).roundToLong())
            Triple(name, localDateTime.atZone(zoneId).toInstant().toEpochMilli(), minute)
        }
        val next = candidates.firstOrNull { it.second > safeThreshold }
        val nextName: String
        val nextMillis: Long
        if (next != null) {
            nextName = next.first
            nextMillis = next.second
        } else {
            val tomorrow = maxOf(date.plusDays(1), LocalDate.now(zoneId).plusDays(1))
            val tomorrowFajr = calculate(location, tomorrow, ummAlQura)
            nextName = "الفجر"
            nextMillis = tomorrow.atStartOfDay(zoneId).toInstant().toEpochMilli() +
                tomorrowFajr.fajr.substringBefore(':').toLong() * 3_600_000L +
                tomorrowFajr.fajr.substringAfter(':').toLong() * 60_000L
        }
        return PrayerDay(fmt(fajr),fmt(sunrise),fmt(dhuhr),fmt(asr),fmt(maghrib),fmt(isha),nextName,nextMillis)
    }
}
