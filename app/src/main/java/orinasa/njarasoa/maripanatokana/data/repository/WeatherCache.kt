// SPDX-FileCopyrightText: Orinasa Njarasoa
// SPDX-License-Identifier: AGPL-3.0-or-later

package orinasa.njarasoa.maripanatokana.data.repository

import orinasa.njarasoa.maripanatokana.util.AppLog
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.json.Json
import orinasa.njarasoa.maripanatokana.domain.model.Temperature
import orinasa.njarasoa.maripanatokana.domain.model.WeatherData
import orinasa.njarasoa.maripanatokana.domain.model.isDaytime
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

const val PLACE_SUMMARY_MAX_AGE_MS = 4 * 3_600_000L

/** The list of places loads again a place whose weather is this old or missing. */
const val PLACE_SUMMARY_REFRESH_AGE_MS = 2 * 3_600_000L

/** A place in the list of places: its cache key and its position. [name] and [subtext] are the ones to keep on a new load. */
data class PlaceToRefresh(val key: String, val latitude: Double, val longitude: Double, val name: String?, val subtext: String?)

/** Cached temperature and weather icon for one place in the saved-places list. */
data class PlaceWeatherSummary(
    val temperature: Temperature,
    val weatherCode: Int,
    val isNight: Boolean,
    val timestamp: Long,
)

/** Last successful [WeatherData] per location key ("gps", saved-location id, "preview"), as JSON files. */
@Singleton
class WeatherCache(private val dir: File) {
    @Inject constructor(@ApplicationContext context: Context) : this(File(context.filesDir, "weather_cache"))

    private val json = Json {
        ignoreUnknownKeys = true
        allowSpecialFloatingPointValues = true
    }

    private fun sanitize(key: String) = key.replace(Regex("[^A-Za-z0-9._-]"), "_")

    private fun file(key: String) = File(dir, sanitize(key) + ".json")

    @Synchronized
    fun save(key: String, data: WeatherData) {
        try {
            dir.mkdirs()
            val tmp = File(dir, sanitize(key) + ".json.tmp")
            tmp.writeText(json.encodeToString(WeatherData.serializer(), data.copy(alertsLoading = false)))
            val target = file(key)
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
        } catch (e: Exception) {
            AppLog.w("WeatherCache", "save failed", e)
        }
    }

    @Synchronized
    fun load(key: String): WeatherData? = try {
        file(key).takeIf { it.exists() }?.let { json.decodeFromString(WeatherData.serializer(), it.readText()) }
    } catch (e: Exception) {
        AppLog.w("WeatherCache", "load failed", e)
        null
    }

    /** Loads cached summaries (strictly less than 4 hours old) for [keys], skipping missing or stale entries. */
    @Synchronized
    fun loadSummaries(keys: List<String>, nowMs: Long = System.currentTimeMillis()): Map<String, PlaceWeatherSummary> {
        val summaries = LinkedHashMap<String, PlaceWeatherSummary>()
        for (key in keys) {
            val data = load(key)
            if (data != null && nowMs - data.timestamp < PLACE_SUMMARY_MAX_AGE_MS && data.temperature.celsius.isFinite()) {
                summaries[key] = PlaceWeatherSummary(
                    temperature = data.temperature,
                    weatherCode = data.weatherCode,
                    isNight = !isDaytime(data.timestamp / 1000, data.sunrise, data.sunset),
                    timestamp = data.timestamp,
                )
            }
        }
        return summaries
    }

    /** The places of [candidates] whose cached weather is at least [PLACE_SUMMARY_REFRESH_AGE_MS] old, or missing. */
    @Synchronized
    fun stalePlaces(candidates: List<PlaceToRefresh>, nowMs: Long = System.currentTimeMillis()): List<PlaceToRefresh> =
        candidates.filter { p -> load(p.key)?.let { nowMs - it.timestamp >= PLACE_SUMMARY_REFRESH_AGE_MS } ?: true }

    /** Deletes the data of all locations, for example after a change of the weather model. */
    @Synchronized
    fun clear() {
        dir.listFiles()?.forEach { it.delete() }
    }
}
