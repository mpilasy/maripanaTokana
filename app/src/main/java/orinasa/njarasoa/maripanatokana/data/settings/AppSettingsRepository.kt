// SPDX-FileCopyrightText: Orinasa Njarasoa
// SPDX-License-Identifier: AGPL-3.0-or-later

package orinasa.njarasoa.maripanatokana.data.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import orinasa.njarasoa.maripanatokana.DefaultSettings
import orinasa.njarasoa.maripanatokana.domain.model.AppSettings
import orinasa.njarasoa.maripanatokana.domain.model.ClockFormat
import orinasa.njarasoa.maripanatokana.domain.model.GeocodingSource
import orinasa.njarasoa.maripanatokana.domain.model.weatherModelFor
import orinasa.njarasoa.maripanatokana.domain.model.WeatherSource
import orinasa.njarasoa.maripanatokana.ui.common.CLOCK_FORMAT_KEY
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppSettingsRepository @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)

    private val privatePrefs = context.getSharedPreferences("private_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()
    val current: AppSettings get() = _settings.value

    // Refresh the state directly after each write. A SharedPreferences change listener is held
    // weakly by Android, and R8 can turn the listener field into a local, so in release builds it
    // was garbage-collected and settings changes never reached the UI.
    private fun edit(target: SharedPreferences, block: SharedPreferences.Editor.() -> Unit) {
        target.edit(action = block)
        _settings.value = load()
    }

    private fun load() = AppSettings(
        advancedMode = prefs.getBoolean("settings_advanced_mode", false),
        clockFormat = prefs.getString(CLOCK_FORMAT_KEY, null)
            ?.let { runCatching { ClockFormat.valueOf(it) }.getOrNull() }
            ?: ClockFormat.SYSTEM,
        weatherSource = prefs.getString("settings_weather_source", null)
            ?.let { runCatching { WeatherSource.valueOf(it) }.getOrNull() }
            ?: WeatherSource.OPEN_METEO,
        weatherApiKey = privatePrefs.getString("settings_weather_api_key", "") ?: "",
        weatherModel = weatherModel(prefs),
        geocodingSource = prefs.getString("settings_geocoding_source", null)
            ?.let { runCatching { GeocodingSource.valueOf(it) }.getOrNull() }
            ?: DefaultSettings.geocodingSource,
        alertsEnabled = prefs.getBoolean("settings_alerts_enabled", true),
        alertsNwsEnabled = prefs.getBoolean("settings_alerts_nws", true),
        alertsGdacsEnabled = prefs.getBoolean("settings_alerts_gdacs", true),
        alertsMeteoAlarmEnabled = prefs.getBoolean("settings_alerts_meteoalarm", true),
        alertsJmaEnabled = prefs.getBoolean("settings_alerts_jma", true),
        alertsEcccEnabled = prefs.getBoolean("settings_alerts_eccc", true),
        alertsBomEnabled = prefs.getBoolean("settings_alerts_bom", true),
        alertsNhcEnabled = prefs.getBoolean("settings_alerts_nhc", true),
    )

    fun updateWeatherSource(source: WeatherSource) {
        edit(prefs) { putString("settings_weather_source", source.name) }
    }

    fun updateWeatherModel(key: String?) {
        edit(prefs) { if (key == null) remove(WEATHER_MODEL_KEY) else putString(WEATHER_MODEL_KEY, key) }
    }

    fun updateWeatherApiKey(key: String) {
        edit(privatePrefs) { putString("settings_weather_api_key", key) }
    }

    fun updateGeocodingSource(source: GeocodingSource) {
        edit(prefs) { putString("settings_geocoding_source", source.name) }
    }

    fun updateAlertsEnabled(enabled: Boolean) {
        edit(prefs) { putBoolean("settings_alerts_enabled", enabled) }
    }

    fun updateAlertsNwsEnabled(enabled: Boolean) {
        edit(prefs) { putBoolean("settings_alerts_nws", enabled) }
    }

    fun updateAlertsGdacsEnabled(enabled: Boolean) {
        edit(prefs) { putBoolean("settings_alerts_gdacs", enabled) }
    }

    fun updateAlertsMeteoAlarmEnabled(enabled: Boolean) {
        edit(prefs) { putBoolean("settings_alerts_meteoalarm", enabled) }
    }

    fun updateAlertsJmaEnabled(enabled: Boolean) {
        edit(prefs) { putBoolean("settings_alerts_jma", enabled) }
    }

    fun updateAlertsEcccEnabled(enabled: Boolean) {
        edit(prefs) { putBoolean("settings_alerts_eccc", enabled) }
    }

    fun updateAlertsBomEnabled(enabled: Boolean) {
        edit(prefs) { putBoolean("settings_alerts_bom", enabled) }
    }

    fun updateAlertsNhcEnabled(enabled: Boolean) {
        edit(prefs) { putBoolean("settings_alerts_nhc", enabled) }
    }

    fun updateAdvancedMode(enabled: Boolean) {
        edit(prefs) { putBoolean("settings_advanced_mode", enabled) }
    }

    fun updateClockFormat(format: ClockFormat) {
        edit(prefs) { putString(CLOCK_FORMAT_KEY, format.name) }
    }

    companion object {
        private const val WEATHER_MODEL_KEY = "settings_weather_model"

        /** The chosen model key from the settings [prefs], or null for Automatic. An unknown key gives Automatic. */
        fun weatherModel(prefs: SharedPreferences): String? =
            weatherModelFor(prefs.getString(WEATHER_MODEL_KEY, null))?.key
    }
}
