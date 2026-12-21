// SPDX-FileCopyrightText: Orinasa Njarasoa
// SPDX-License-Identifier: AGPL-3.0-or-later

package orinasa.njarasoa.maripanatokana.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import orinasa.njarasoa.maripanatokana.domain.model.ChartHour
import orinasa.njarasoa.maripanatokana.domain.model.HourlyForecast
import orinasa.njarasoa.maripanatokana.domain.model.Precipitation
import orinasa.njarasoa.maripanatokana.domain.model.Pressure
import orinasa.njarasoa.maripanatokana.domain.model.Temperature
import orinasa.njarasoa.maripanatokana.domain.model.WeatherData
import orinasa.njarasoa.maripanatokana.domain.model.WindSpeed

class WeatherCacheTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun data(name: String) = WeatherData(
        temperature = Temperature.fromCelsius(21.5),
        feelsLike = Temperature.fromCelsius(20.0),
        tempMin = Temperature.fromCelsius(15.0),
        tempMax = Temperature.fromCelsius(Double.NaN),
        weatherCode = 3,
        locationName = name,
        pressure = Pressure.fromHPa(1013.0),
        humidity = 50,
        dewPoint = Temperature.fromCelsius(10.0),
        windSpeed = WindSpeed.fromMetersPerSecond(4.0),
        windDeg = null,
        windGust = null,
        rain = Precipitation.fromMm(1.5),
        snow = null,
        cloudCover = 10,
        uvIndex = null,
        visibility = null,
        sunrise = 1L,
        sunset = 2L,
        hourlyForecast = listOf(
            HourlyForecast(1000L, Temperature.fromCelsius(18.0), 1, 20, WindSpeed.fromMetersPerSecond(2.0), 90,
                Pressure.fromHPa(1010.0), Precipitation.fromMm(0.0))
        ),
        chartHourly = listOf(
            ChartHour(1000L, Temperature.fromCelsius(18.0), null, 1, true, Precipitation.fromMm(0.4), 30,
                WindSpeed.fromMetersPerSecond(2.0), 90, WindSpeed.fromMetersPerSecond(5.0), Pressure.fromHPa(1010.0), 70, null)
        ),
        timestamp = 123456789L,
    )

    @Test
    fun roundTripsPerKeyPreservingTimestamp() {
        val cache = WeatherCache(tmp.newFolder("c"))
        cache.save("gps", data("Here"))
        cache.save("12.5,-3.0", data("There"))

        val gps = cache.load("gps")!!
        assertEquals("Here", gps.locationName)
        assertEquals(123456789L, gps.timestamp)
        assertEquals(21.5, gps.temperature.celsius, 0.0)
        assertEquals(1, gps.hourlyForecast.size)
        assertEquals(data("Here").chartHourly, gps.chartHourly)
        assertEquals(true, gps.tempMax.celsius.isNaN())
        assertEquals("There", cache.load("12.5,-3.0")!!.locationName)
    }

    @Test
    fun missingOrCorruptReturnsNull() {
        val dir = tmp.newFolder("d")
        val cache = WeatherCache(dir)
        assertNull(cache.load("gps"))
        dir.resolve("gps.json").writeText("{not json")
        assertNull(cache.load("gps"))
    }

    @Test
    fun concurrentSavesForDifferentKeysDoNotMix() {
        val cache = WeatherCache(tmp.newFolder("e"))
        val threads = listOf("a", "b").map { key ->
            Thread { repeat(50) { cache.save(key, data("city-$key")) } }
        }
        threads.forEach { it.start() }
        threads.forEach { it.join() }

        assertEquals("city-a", cache.load("a")!!.locationName)
        assertEquals("city-b", cache.load("b")!!.locationName)
    }

    @Test
    fun loadSummariesReturnsRecentEntriesAndSkipsStaleOrMissing() {
        val cache = WeatherCache(tmp.newFolder("f"))
        val now = 2_000_000_000_000L
        cache.save("gps", data("Here").copy(timestamp = now - 3_600_000L, sunrise = (now - 10_000_000L) / 1000, sunset = (now + 10_000_000L) / 1000))
        cache.save("boundary", data("FourHours").copy(timestamp = now - PLACE_SUMMARY_MAX_AGE_MS))
        cache.save("stale", data("Old").copy(timestamp = now - PLACE_SUMMARY_MAX_AGE_MS - 1_000L))

        val summaries = cache.loadSummaries(listOf("gps", "boundary", "stale", "missing"), nowMs = now)
        assertEquals(setOf("gps"), summaries.keys)
        val gps = summaries["gps"]!!
        assertEquals(21.5, gps.temperature.celsius, 0.0)
        assertEquals(3, gps.weatherCode)
        assertEquals(false, gps.isNight)
    }

    @Test
    fun stalePlacesKeepsPlacesTwoHoursOldOrMissing() {
        val cache = WeatherCache(tmp.newFolder("g"))
        val now = 2_000_000_000_000L
        cache.save("fresh", data("Fresh").copy(timestamp = now - PLACE_SUMMARY_REFRESH_AGE_MS + 1_000L))
        cache.save("old", data("Old").copy(timestamp = now - PLACE_SUMMARY_REFRESH_AGE_MS))
        val places = listOf("fresh", "old", "missing").map { PlaceToRefresh(it, 1.0, 2.0, it, null) }

        assertEquals(listOf("old", "missing"), cache.stalePlaces(places, nowMs = now).map { it.key })
    }
}
