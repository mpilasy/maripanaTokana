// SPDX-FileCopyrightText: Orinasa Njarasoa
// SPDX-License-Identifier: AGPL-3.0-or-later

package orinasa.njarasoa.maripanatokana.domain.model

import kotlinx.serialization.Serializable
import java.util.Locale

/**
 * Value object encapsulating atmospheric pressure. Stores the canonical value in hPa;
 * inHg is always derived so both units are available once a value is set.
 */
@Serializable
@JvmInline
value class Pressure private constructor(val hPa: Double) {

    val inHg: Double
        get() = hPa * 0.02953

    fun displayHPa(): String = if (hPa.isFinite()) "%.0f hPa".format(Locale.US, hPa) else "-- hPa"

    fun displayInHg(): String = if (inHg.isFinite()) "%.2f inHg".format(Locale.US, inHg) else "-- inHg"

    /** Dual-unit display: "1013 hPa / 29.92 inHg" */
    fun displayDual(): String = "${displayHPa()} / ${displayInHg()}"

    /** Returns (primary, secondary) based on preferred unit system. */
    fun displayDual(metricPrimary: Boolean): Pair<String, String> =
        if (metricPrimary) displayHPa() to displayInHg()
        else displayInHg() to displayHPa()

    companion object {
        fun fromHPa(hPa: Double): Pressure = Pressure(hPa)

        fun fromInHg(inHg: Double): Pressure = Pressure(inHg / 0.02953)
    }
}

enum class PressureTrend { RISING, STEADY, FALLING }

const val PRESSURE_TREND_THRESHOLD_HPA = 1.5
const val PRESSURE_TREND_HOUR_INDEX = 2

/** Barometric tendency comparing current pressure with the forecast ~3 hours ahead. */
fun pressureTrend(current: Pressure, future: Pressure?): PressureTrend? {
    val result = if (future == null || !current.hPa.isFinite() || !future.hPa.isFinite()) {
        null
    } else {
        val delta = future.hPa - current.hPa
        when {
            delta >= PRESSURE_TREND_THRESHOLD_HPA -> PressureTrend.RISING
            delta <= -PRESSURE_TREND_THRESHOLD_HPA -> PressureTrend.FALLING
            else -> PressureTrend.STEADY
        }
    }
    return result
}
