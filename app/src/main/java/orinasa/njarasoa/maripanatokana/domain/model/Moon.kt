// SPDX-FileCopyrightText: Orinasa Njarasoa
// SPDX-FileCopyrightText: 2014 Volodymyr Agafonkin (SunCalc formulas)
// SPDX-License-Identifier: AGPL-3.0-or-later AND BSD-2-Clause

package orinasa.njarasoa.maripanatokana.domain.model

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * The moon's phase, place in the sky, rise and set, calculated on the device. The formulas are
 * those of SunCalc (Volodymyr Agafonkin, BSD-2-Clause), after "Astronomy Answers" by Aart Kerkhoven.
 * The web app has the same code in `web/src/lib/domain/moon.ts`; keep the two the same.
 */
object Moon {
    private const val RAD = PI / 180
    private const val DAY_MS = 86_400_000.0
    private const val J1970 = 2440588.0
    private const val J2000 = 2451545.0
    private const val J0 = 0.0009
    private const val E = RAD * 23.4397 // obliquity of the Earth

    /** [fraction] lit (0-1); [phase] 0 = new, 0.25 = first quarter, 0.5 = full, 0.75 = last quarter. */
    data class Illumination(val fraction: Double, val phase: Double)

    /** [azimuth] in degrees from north, clockwise; [altitude] in degrees above the horizon. */
    data class Position(val azimuth: Double, val altitude: Double)

    /** Epoch millis; null when the moon does not rise (or set) in the 24 hours searched. */
    data class Times(val rise: Long?, val set: Long?)

    private fun toDays(ms: Long) = ms / DAY_MS - 0.5 + J1970 - J2000

    private fun rightAscension(l: Double, b: Double) = atan2(sin(l) * cos(E) - tan(b) * sin(E), cos(l))
    private fun declination(l: Double, b: Double) = asin(sin(b) * cos(E) + cos(b) * sin(E) * sin(l))
    private fun siderealTime(d: Double, lw: Double) = RAD * (280.16 + 360.9856235 * d) - lw

    private fun astroRefraction(h: Double): Double {
        val a = if (h < 0) 0.0 else h
        return 0.0002967 / tan(a + 0.00312536 / (a + 0.08901179))
    }

    private class Coords(val ra: Double, val dec: Double, val dist: Double)

    private fun sunCoords(d: Double): Coords {
        val m = RAD * (357.5291 + 0.98560028 * d)
        val c = RAD * (1.9148 * sin(m) + 0.02 * sin(2 * m) + 0.0003 * sin(3 * m))
        val l = m + c + RAD * 102.9372 + PI
        return Coords(rightAscension(l, 0.0), declination(l, 0.0), 0.0)
    }

    private fun moonCoords(d: Double): Coords {
        val l = RAD * (218.316 + 13.176396 * d)
        val m = RAD * (134.963 + 13.064993 * d)
        val f = RAD * (93.272 + 13.229350 * d)
        val lon = l + RAD * 6.289 * sin(m)
        val lat = RAD * 5.128 * sin(f)
        return Coords(rightAscension(lon, lat), declination(lon, lat), 385001 - 20905 * cos(m))
    }

    /** Altitude in radians, with refraction; azimuth in radians from south, westward (SunCalc's). */
    private fun rawPosition(ms: Long, lat: Double, lon: Double, sun: Boolean = false): Pair<Double, Double> {
        val lw = RAD * -lon
        val phi = RAD * lat
        val d = toDays(ms)
        val c = if (sun) sunCoords(d) else moonCoords(d)
        val h = siderealTime(d, lw) - c.ra
        val az = atan2(sin(h), cos(h) * sin(phi) - tan(c.dec) * cos(phi))
        val alt = asin(sin(phi) * sin(c.dec) + cos(phi) * cos(c.dec) * cos(h))
        return az to alt + astroRefraction(alt)
    }

    fun position(ms: Long, lat: Double, lon: Double): Position {
        val (az, alt) = rawPosition(ms, lat, lon)
        return Position(((az / RAD + 180) % 360 + 360) % 360, alt / RAD)
    }

    /** The sun's place in the sky, as [position] gives the moon's. */
    fun sunPosition(ms: Long, lat: Double, lon: Double): Position {
        val (az, alt) = rawPosition(ms, lat, lon, sun = true)
        return Position(((az / RAD + 180) % 360 + 360) % 360, alt / RAD)
    }

    fun illumination(ms: Long): Illumination {
        val d = toDays(ms)
        val s = sunCoords(d)
        val m = moonCoords(d)
        val sdist = 149598000.0
        val phi = acos(sin(s.dec) * sin(m.dec) + cos(s.dec) * cos(m.dec) * cos(s.ra - m.ra))
        val inc = atan2(sdist * sin(phi), m.dist - sdist * cos(phi))
        val angle = atan2(cos(s.dec) * sin(s.ra - m.ra), sin(s.dec) * cos(m.dec) - cos(s.dec) * sin(m.dec) * cos(s.ra - m.ra))
        return Illumination((1 + cos(inc)) / 2, 0.5 + 0.5 * inc * (if (angle < 0) -1 else 1) / PI)
    }

    /** The rise and set in the 24 hours from [dayStart] (epoch millis, e.g. midnight at the place). */
    fun times(dayStart: Long, lat: Double, lon: Double): Times {
        val hc = 0.133 * RAD
        fun altAt(hours: Int) = rawPosition(dayStart + hours * 3_600_000L, lat, lon).second - hc
        var h0 = altAt(0)
        var rise: Double? = null
        var set: Double? = null
        // Fits a parabola through each two hours of altitudes and finds where it crosses the horizon
        for (i in 1..23 step 2) {
            val h1 = altAt(i)
            val h2 = altAt(i + 1)
            val a = (h0 + h2) / 2 - h1
            val b = (h2 - h0) / 2
            val xe = -b / (2 * a)
            val ye = (a * xe + b) * xe + h1
            val disc = b * b - 4 * a * h1
            var roots = 0
            var x1 = 0.0
            var x2 = 0.0
            if (disc >= 0) {
                val dx = sqrt(disc) / (abs(a) * 2)
                x1 = xe - dx
                x2 = xe + dx
                if (abs(x1) <= 1) roots++
                if (abs(x2) <= 1) roots++
                if (x1 < -1) x1 = x2
            }
            if (roots == 1) {
                if (h0 < 0) rise = i + x1 else set = i + x1
            } else if (roots == 2) {
                rise = i + if (ye < 0) x2 else x1
                set = i + if (ye < 0) x1 else x2
            }
            if (rise != null && set != null) break
            h0 = h2
        }
        return Times(rise?.let { dayStart + (it * 3_600_000).toLong() }, set?.let { dayStart + (it * 3_600_000).toLong() })
    }

    /** The first and last day (epoch millis, within about a day) of a polar night or midnight sun. */
    data class PolarPeriod(val since: Long, val until: Long)

    /**
     * The polar night ([midnightSun] false: the sun stays down all day) or the midnight sun (it stays up)
     * that includes [ms] at latitude [lat], from the sun's height at noon and at midnight on each day.
     */
    fun polarPeriod(ms: Long, lat: Double, midnightSun: Boolean): PolarPeriod {
        // The sun's upper edge, with refraction, is on the horizon at -0.833°
        fun holds(t: Long): Boolean {
            val dec = sunCoords(toDays(t)).dec / RAD
            return if (midnightSun) abs(lat + dec) - 90 >= -0.833 else 90 - abs(lat - dec) <= -0.833
        }
        val day = DAY_MS.toLong()
        var since = ms
        while (since - ms > -366 * day && holds(since - day)) since -= day
        var until = ms
        while (until - ms < 366 * day && holds(until + day)) until += day
        return PolarPeriod(since, until)
    }

    /**
     * The first time after [fromMs] at which the phase reaches [target] (0 = new moon, 0.5 = full moon), in epoch
     * millis, to about a minute: steps of 6 hours, then halves.
     */
    fun nextPhase(fromMs: Long, target: Double): Long {
        // How far the phase is past the target, from -0.5 to 0.5: it goes from below 0 to 0 or more at the target
        fun past(ms: Long) = ((illumination(ms).phase - target) % 1 + 1.5) % 1 - 0.5
        val step = 6 * 3_600_000L
        var a = fromMs
        var b = a + step
        while (!(past(a) < 0 && past(b) >= 0)) {
            a = b
            b += step
        }
        while (b - a > 60_000) {
            val m = (a + b) / 2
            if (past(m) < 0) a = m else b = m
        }
        return b
    }

    /** Index into moon_phases: new, waxing crescent, first quarter, waxing gibbous, full, waning gibbous, last quarter, waning crescent. */
    fun phaseIndex(phase: Double): Int = ((phase * 8 + 0.5).toInt()) % 8

    private fun solarMeanAnomaly(d: Double) = RAD * (357.5291 + 0.98560028 * d)

    private fun eclipticLongitude(m: Double): Double {
        val c = RAD * (1.9148 * sin(m) + 0.02 * sin(2 * m) + 0.0003 * sin(3 * m))
        return m + c + RAD * 102.9372 + PI
    }

    private fun fromJulian(j: Double): Long = ((j + 0.5 - J1970) * DAY_MS).toLong()

    /** Civil twilight (first light and last light, sun at -6°) for the solar day around [noonMs] (epoch millis). */
    fun civilTwilight(noonMs: Long, lat: Double, lon: Double): Times =
        sunCrossingTimes(noonMs, lat, lon, -6.0)

    /**
     * Rise and set times (epoch millis) when the sun crosses [altitudeDeg] on the solar day around [noonMs].
     * Null when the sun never crosses that altitude (polar night, midnight sun, or white nights).
     */
    fun sunCrossingTimes(noonMs: Long, lat: Double, lon: Double, altitudeDeg: Double): Times {
        val lw = RAD * -lon
        val phi = RAD * lat
        val d = toDays(noonMs)
        val n = round(d - J0 - lw / (2 * PI))
        val ds = J0 + lw / (2 * PI) + n
        val m = solarMeanAnomaly(ds)
        val l = eclipticLongitude(m)
        val dec = declination(l, 0.0)
        val jNoon = J2000 + ds + 0.0053 * sin(m) - 0.0069 * sin(2 * l)
        val cosH = (sin(altitudeDeg * RAD) - sin(phi) * sin(dec)) / (cos(phi) * cos(dec))
        val result = if (cosH < -1.0 || cosH > 1.0) {
            Times(null, null)
        } else {
            val w = acos(cosH)
            val a = J0 + (w + lw) / (2 * PI) + n
            val jSet = J2000 + a + 0.0053 * sin(m) - 0.0069 * sin(2 * l)
            val jRise = jNoon - (jSet - jNoon)
            Times(fromJulian(jRise), fromJulian(jSet))
        }
        return result
    }

    /** Daylight duration in seconds for the solar day around [noonMs] (horizon at -0.833°). */
    fun daylightSeconds(noonMs: Long, lat: Double, lon: Double): Long {
        val lw = RAD * -lon
        val phi = RAD * lat
        val d = toDays(noonMs)
        val n = round(d - J0 - lw / (2 * PI))
        val ds = J0 + lw / (2 * PI) + n
        val m = solarMeanAnomaly(ds)
        val l = eclipticLongitude(m)
        val dec = declination(l, 0.0)
        val cosH = (sin(-0.833 * RAD) - sin(phi) * sin(dec)) / (cos(phi) * cos(dec))
        val seconds = when {
            cosH > 1.0 -> 0L
            cosH < -1.0 -> 86_400L
            else -> round(acos(cosH) / PI * 86_400.0).toLong()
        }
        return seconds
    }

    /** Change in daylight duration in seconds vs yesterday (positive = longer today) around [noonMs]. */
    fun daylightDeltaSeconds(noonMs: Long, lat: Double, lon: Double): Long =
        daylightSeconds(noonMs, lat, lon) - daylightSeconds(noonMs - DAY_MS.toLong(), lat, lon)
}
