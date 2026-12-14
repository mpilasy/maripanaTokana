// SPDX-FileCopyrightText: Orinasa Njarasoa
// SPDX-License-Identifier: AGPL-3.0-or-later

package orinasa.njarasoa.maripanatokana.domain.model

enum class WeatherSource { OPEN_METEO, PIRATE_WEATHER }
enum class GeocodingSource { SYSTEM_GEOCODER, NOMINATIM }
enum class ClockFormat { SYSTEM, HOUR_12, HOUR_24 }

data class AppSettings(
    val advancedMode: Boolean = false,
    val clockFormat: ClockFormat = ClockFormat.SYSTEM,
    val weatherSource: WeatherSource = WeatherSource.OPEN_METEO,
    val weatherApiKey: String = "",
    /** The key of a model in [WEATHER_MODELS], or null for Automatic (Open-Meteo chooses). */
    val weatherModel: String? = null,
    val geocodingSource: GeocodingSource = GeocodingSource.SYSTEM_GEOCODER,
    val alertsEnabled: Boolean = true,
    val alertsNwsEnabled: Boolean = true,
    val alertsGdacsEnabled: Boolean = true,
    val alertsMeteoAlarmEnabled: Boolean = true,
    val alertsJmaEnabled: Boolean = true,
    val alertsEcccEnabled: Boolean = true,
    val alertsBomEnabled: Boolean = true,
    val alertsNhcEnabled: Boolean = true,
)
