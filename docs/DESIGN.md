# maripànaTokana: design and implementation guide

**maripànaTokana** (Malagasy for "a single thermometer") is a weather app for Android phones, Android TV and the web. The platforms have the same features, and also the same structure and names: a port or a fix in one platform then maps file by file to the other. This guide covers all of them. A line that starts with "Android:" or "Web:" is true for one platform only.

Android: Kotlin and Jetpack Compose, in `app/`. One APK has the phone screens (`MainActivity`), the TV screens (`TvActivity`, which a TV launcher starts) and two Glance home-screen widgets, 4x1 and 4x2.

Web: a PWA built with SvelteKit and Svelte 5, in `web/`.

The app shows current conditions, an hourly forecast, a 10-day forecast, the sun, moon and sea, and saved places. Both forecasts have the same tabs, and each tab shows a row of cards and a trend chart. A chart view shows all measurements at once, for up to 240 hours or for each day. The app also has Help and About pages. Every measurement shows metric and imperial units together.

---

## Table of contents

1. [Technology stack](#1-technology-stack)
2. [Project structure](#2-project-structure)
3. [Architecture overview](#3-architecture-overview)
4. [App startup and location flow](#4-app-startup-and-location-flow)
5. [Domain models](#5-domain-models)
6. [Data layer (APIs and repositories)](#6-data-layer-apis-and-repositories)
7. [Dependency injection and state](#7-dependency-injection-and-state)
8. [UI layer and free-scroll layout](#8-ui-layer-and-free-scroll-layout)
9. [Internationalization (i18n)](#9-internationalization-i18n)
10. [Font system](#10-font-system)
11. [Widgets (Android)](#11-widgets-android)
12. [Advanced mode](#12-advanced-mode)
13. [Settings and pluggable data sources](#13-settings-and-pluggable-data-sources)
14. [Weather alerts](#14-weather-alerts)
15. [Build flavors (Android)](#15-build-flavors-android)
16. [Build configuration](#16-build-configuration)
17. [Signing and release](#17-signing-and-release)
18. [Web server, service worker and deployment](#18-web-server-service-worker-and-deployment)

---

## 1. Technology stack

| Component | Android | Web |
|-----------|---------|-----|
| Language | Kotlin 2.4.21 | TypeScript |
| Build | Gradle 9.8.2, AGP 9.4.1 | Vite |
| UI | Jetpack Compose (BOM 2026.09.00) | SvelteKit 3, Svelte 5 |
| Widgets | Glance 1.2.0 | none |
| Dependency injection | Hilt 2.60.1 | none (Svelte stores) |
| Networking | Retrofit 2.11.0 + OkHttp 4.12.0 | `fetch` with `AbortSignal.timeout` (shared helpers in `api/http.ts`) |
| Serialization | Kotlinx Serialization 1.13.0 | JSON |
| Location | Play Services 21.4.0 (standard flavor) / `LocationManager` (F-Droid flavor) | `navigator.geolocation` |
| Background work | WorkManager 2.12.0 | none |
| Permissions | Accompanist Permissions 0.37.3 (standard flavor) | browser prompt |
| i18n | generated `strings.xml` | `svelte-i18n` |
| Screenshots | `combineBitmaps` | `html2canvas` |
| Hosting | APK | `adapter-node` (`build/index.js`) |
| SDK | Min API 24, compile API 37, target API 36 | |

The weather comes from [Open-Meteo](https://open-meteo.com) (the default, with no API key) or [Pirate Weather](https://pirateweather.net) (optional, with the user's own API key). Both platforms call these APIs from the client.

---

## 2. Project structure

Both platforms use the same names. The table shows the main parts only.

| Part | Android (`app/src/main/java/orinasa/njarasoa/maripanatokana/`) | Web (`web/src/`) |
|------|------|------|
| Entry | `MaripanaTokanaApp.kt`, `MainActivity.kt`, `PrefsMigration.kt` | `routes/+layout.svelte`, `routes/+page.svelte`, `hooks.server.ts` |
| Network | `data/remote/` (`OpenMeteo*`, `PirateWeather*`, `Nominatim*`, one `*ApiService` for each alert source, `WmoWeatherCode.kt`) | `lib/api/` (`openMeteo*.ts`, `pirateWeather.ts`, `geocodingSearch.ts`, `alerts/`, `wmoWeatherCode.ts`) |
| Repositories and sources | `data/repository/` (`WeatherRepositoryImpl`, `WeatherCache`, `CountryResolver`), `data/source/` (pluggable weather and geocoding sources, `FetchErrors.kt`) | `lib/stores/` (`weather.ts`, `weatherSnapshot.ts`, `location.ts`, `forecastHistory.ts`) |
| Location parsing | `data/location/` (`CoordinateParser`, `PlusCode`, `SharedLocationParser`, `PlaceName`, `RegionQualifier`, `Script`) | `lib/domain/` (`plusCode.ts`, `sharedLocationParser.ts`, `script.ts`, `regionQualifier.ts`) |
| Domain models | `domain/model/` | `lib/domain/` |
| Settings | `data/settings/AppSettingsRepository.kt`, `domain/model/AppSettings.kt` | `lib/stores/preferences.ts`, `lib/stores/advancedMode.ts` |
| Phone and web UI | `ui/mobile/` (`weather/`, `settings/`, `permission/`) | `lib/components/` |
| Shared UI code | `ui/common/`, `ui/chart/` (`ChartViewMath`, `ChartStyle`), `ui/theme/` | `lib/utils/chartStyle.ts`, `lib/fonts.ts` |
| TV | `ui/tv/` | none |
| Widgets | `widget/` | none |
| Service worker, proxies | none | `service-worker/index.ts`, `routes/api/`, `lib/server/` |
| i18n | `res/values*/strings.xml` (generated) | `lib/i18n/` (`locales/` links to `shared/i18n/locales`) |

Android: the flavor code is in `app/src/standard/` (Play Services, Accompanist) and `app/src/fdroid/` (native `LocationManager`, no Play Services). Each flavor has `LocationModule`, a location provider, `PermissionHandler`, `WidgetWeatherFetcher` and `DefaultSettings`. Versions are in `gradle/libs.versions.toml`.

Web: `lib/actions/` has the Svelte actions (`longPress`, `dragScroll`). `lib/share.ts` captures screenshots. `lib/credits.ts` and `lib/deviceInfo.ts` feed the About page. `lib/installHint.ts` keeps the browser install prompt for the "Add to Home screen" badge on the About page, and decides when Help shows the install steps (iOS only).

---

## 3. Architecture overview

Both platforms have the same layers. Data flows one way: the UI observes state, the state holder calls the data layer, and the data layer calls APIs or local caches.

| Layer | Android (MVVM, Clean Architecture) | Web |
|-------|---------|-----|
| UI | `WeatherScreen.kt`, `WeatherContent.kt` (Compose), `ui/tv/*`, `widget/*` | `WeatherScreen.svelte` and the other components |
| State | `WeatherViewModel.kt` (`StateFlow`: UI state, saved places, refresh) | `stores/weather.ts`, `stores/savedLocations.ts` |
| Domain | Repository interfaces, value classes | Value objects in `lib/domain/` |
| Data | `WeatherRepositoryImpl`, `LocationRepositoryImpl` (Retrofit, geocoders) | `lib/api/` clients, `stores/location.ts` |
| Wiring | Hilt (`di/`) | Imports |

---

## 4. App startup and location flow

### 4.1 Saved places and the current location

The current location is the device position. Android gets it from `LocationProvider`, which uses Play Services or `LocationManager` according to the flavor. The web uses `navigator.geolocation`.

`SavedLocationsDialog` is the place search. A picked result shows as a preview for 12 hours (web: `locationOverride` in `stores/savedLocations.ts`). If no weather is on screen, for example without location access, the app saves the picked result directly.

The empty heart in the header saves the preview as a favorite, and the full heart removes the favorite. To rename a favorite, the user holds its name (`RenameLocationDialog`). Web: the favorites are in `localStorage`.

When there is at least one favorite, a tap on the place name, or on the arrow before it, opens the list of places. The current location comes first, then the favorites, nearest first, each with its distance and its cached temperature, weather icon and age, in minutes or in hours and minutes (when less than 4 hours old, from `WeatherCache` on Android and `place_weather_summaries_v1` in `weatherSnapshot.ts` on the web). When the list opens, the places whose weather is 2 hours old or missing load again (`refreshStalePlaces` on Android, `refreshStalePlaceSummaries` on the web, `PLACE_SUMMARY_REFRESH_AGE_MS`). The place on screen loads itself; a failed load keeps the old summary. A pencil in the list renames a favorite. The pin in the header goes back to the current location.

A shared place opens as a preview on both platforms, and a Plus Code works too.
- Android: `geo:` links, map links (Google, OpenStreetMap, Apple) and coordinates shared as text (`ACTION_SEND`, `SharedLocationParser`).
- Web: the manifest `share_target`, and the `text`, `url`, `title`, `q` and `loc` URL parameters (`WeatherScreen.svelte`, `sharedLocationParser.ts`).

### 4.2 Fetch sequence
1. The last saved weather for the place shows at once. Android: `WeatherCache` (one JSON file per place). Web: `weatherSnapshot.ts` (`weather_snapshot_v2`, also for offline use).
2. The weather, the air quality (Open-Meteo only), the sea, the place name and the country load at the same time.
3. The alerts load after the weather shows, and merge in when they come. Results for other coordinates are dropped.

Android: the device fix has two steps. `getLastLocation()` returns the cached position at once, and `getFreshLocation()` gets a new position in the background. The weather loads again if the position moved more than 5 km or step 1 gave nothing. The whole fetch has a 45-second timeout.

Web: the app loads the location again when it moves more than 0.045° (about 5 km). Geolocation has a 15-second timeout and Nominatim a 10-second timeout. If the service worker answers with an old cached response, the app marks the data as stale and shows the "refresh failed" line with the offline reason.

The weather loads again on pull to refresh, on a tap on the update time, or when the user comes back to the app after 30 minutes (Android: `refreshIfStale` on resume; web: when the tab becomes visible).

### 4.3 Old location fix

A fix keeps its time. It is old when the fresh request failed and the app uses the cached fix (Android: `LocationFix.fallback`; web: `cached_location` in `localStorage` and the `lastKnownLocation` store). Android: a fix that is more than 30 minutes old is also old. If the weather on screen is for an old device fix, the header shows "Using last known location · 14:05" under the place. The time is the fix time, in the format of the "Updated" line. The TV home shows the same line. Saved places and previews never show it.

---

## 5. Domain models

The four measurement models (`Temperature`, `WindSpeed`, `Pressure`, `Precipitation`) store canonical units (Celsius, m/s, hPa, mm) and derive the display values on demand, so unit conversion lives in one place. `displayDual(metricPrimary)` returns the `(primary, secondary)` strings. Android uses `@JvmInline value class`: the compiler stops type mixing, and the wrapper costs no allocation. The web uses immutable objects in `lib/domain/`. A change to a model on one platform needs the same change on the other.

The air-quality models are `AirQualityIndex.kt`, `HourlyAirQuality.kt` and `DailyAirQuality.kt` (web `airQuality.ts`, `dailyAirQuality.ts`).
- The app takes the US AQI and the European AQI from Open-Meteo (`us_aqi`, `european_aqi`). It does not calculate the index. It maps each index to 5 tiers: Good, Moderate, Unhealthy, Very Unhealthy and Hazardous. The country decides which standard (EU or US) comes first.
- Pollutants: PM2.5, PM10, NO2, O3, SO2, CO, ammonia and dust.
- Pollen: alder, birch, grass, mugwort, olive and ragweed. The 6 types share one risk scale (`pollenTierFor`).
- `HourlyAirQuality` feeds the Air quality tabs. The daily value is the worst AQI of the day. A future day needs at least 6 hours of data to have a value; today needs only 1 hour.

`WeatherData` (`WeatherData.kt`, web `weatherData.ts`) is the complete snapshot for one place. It holds:
- the current conditions, the UV index, and sunrise and sunset;
- the next 24 hours, the 15-minute precipitation nowcast (`minutelyForecast`) and 10 days;
- `chartHourly` (`ChartHour`): up to 240 hours for the chart view;
- the AQI and the hourly AQI forecast;
- the official alerts from the 7 sources.

Other models are `ThermalIndices` (heat index and wind chill), `Normals`, `ForecastChanges`, `Moon`, `Seasons`, `SeaConditions`, `ActivityIndices` (`fromWeatherData()`), `WeatherAlert`, `SavedLocation` and `AppSettings` (web: `preferences.ts`).

---

## 6. Data layer (APIs and repositories)

The app uses four Open-Meteo APIs:
- The forecast API (`OpenMeteoApiService.kt`, `openMeteo.ts`) gives the current, hourly, 15-minute precipitation and daily values. The request asks for `forecast_days=11`, so that the chart view always has 240 hours. The mapper keeps 10 days and the next 24 hours.
- The air-quality API (`OpenMeteoAirQualityApiService.kt`, `openMeteoAirQuality.ts`) gives the current AQI, the value of each pollutant, the CAMS pollen, and the hourly AQI forecast. It asks for `forecast_days=5`; these days feed the 10-day forecast.
- The marine API (`OpenMeteoMarineApiService.kt`, `openMeteoMarine.ts`) gives the waves, the swell, the sea temperature and the sea level for the tides. An inland place gets no sea data, and the Sea card does not show.
- The archive API (`OpenMeteoArchiveApiService.kt`, `openMeteoArchive.ts`) gives past weather (ERA5) for the normal highs and lows. Android: `NormalsCache.kt` keeps the normals of each place for 30 days.

The app also keeps old forecasts to find what changed since yesterday (Android `ForecastSnapshotStore.kt`, web `forecastHistory.ts`).

Pirate Weather has no air quality, so the Air quality tabs do not show with that source.

Place search uses the Open-Meteo Geocoding API first, with Nominatim as fallback. Web: Nominatim does the reverse lookup. A place name splits into a primary city name and a subtext with the region or country. The location details card shows the coordinates in DMS and decimal, and the Plus Code. Android: in Settings (Advanced mode), the user picks the system geocoder or Nominatim. With the system geocoder, the search is as above and the Android `Geocoder` does the reverse lookup. With Nominatim, Nominatim does the search and the reverse lookup. The standard flavor uses the system geocoder by default, and the F-Droid flavor uses Nominatim.

Android: all services share one OkHttp client with a 10 MB HTTP cache (`cacheDir/http`) and a 40-second call timeout. To obey the Nominatim usage policy, `RateLimitedNominatimApiService` sends one request at a time, at most one each second. It keeps the last 32 reverse results by coordinates and language, because one refresh asks for the same place up to 3 times (name, name in Latin letters, country for the alerts).

---

## 7. Dependency injection and state

Android: Hilt injects singletons and repositories through `di/NetworkModule.kt`, `di/CommonLocationModule.kt` (binds `LocationRepository`) and `di/RepositoryModule.kt`. In each flavor (`app/src/standard/`, `app/src/fdroid/`), `LocationModule.kt` binds the `LocationProvider`, and its `LocationBindingModule` binds the `PermissionHandler`.

Web: Svelte stores in `lib/stores/` hold the state, and most of them persist in `localStorage`.
- `weather.ts`: the state (`loading`, `success`, `error`) and the refresh.
- `savedLocations.ts`: the favorites, the active place and the dialog visibility.
- `preferences.ts`: `metricPrimary`, `fontIndex`, `localeIndex`, the weather source and model, the API key and the alert switches.
- `advancedMode.ts`: the Advanced mode switch (`advanced_mode_enabled`).
- `weatherSnapshot.ts`: the last weather for each place.

---

## 8. UI layer and free-scroll layout

This section describes the phone and web screens. The chart view is in 8.5 and the TV screens are in 8.6.

All cards are always open, in one scrolling column (Android `WeatherContent.kt`, web `WeatherScreen.svelte`). The project owner wants the main card on top and every card open, so do not add an accordion or snap pages. The header stays at the top, and the column scrolls under it with a fade at its top edge. The footer is at the bottom (see 8.3). Android: sizes scale with the screen width (`LocalScale`: 1, 0.8 or 0.7).

The background is a navy gradient (`#0E0B3D` to `#1A1565`) with the Blue Marble image at 12% opacity. The cards use glass surfaces on a dark scheme. Android keeps the colours in `ui/theme/Color.kt`. The web has the same values in CSS tokens in `+layout.svelte` (`--surface-section`, `--surface-tile`, `--surface-tile-highlight`, `--hairline`, `--hero-gradient`). The hero gradient is diagonal (`160deg`) on the web and vertical on Android.

Web: the header is inline in `WeatherScreen.svelte`. The other components are in `lib/components/`. Some have the same names as on Android (`ActivitiesCard`, `NowcastCard`, `TemperatureChart`, `OverviewChart`, `WeatherAlertBanner` and others). Others hold code that is inline in `WeatherContent.kt` on Android (`HeroCard`, `HourlyForecast`, `DailyForecast`, `CurrentConditions`, `SeaCard`, `Footer`).

### 8.1 Header location switcher
The header shows:
- The place name with the region under it. An icon changes a name in another script to Latin letters.
- A chip with the local time, if the place is in another time zone.
- A grid icon that opens the location details card: place, coordinates (shown in DMS, copied as decimal) and Plus Code. A tap on a line opens a map, and holding a line copies it.
- The "Updated" line. A tap on it refreshes. If a refresh fails, a red line gives the reason.
- The actions: search, then the heart and the pin (for a saved place or a preview only), then the settings gear (see 4.1).

After 3 seconds without a scroll (`CHROME_IDLE_MS`), the header folds to the name line and the footer hides (`IdleChrome`, web `idleChrome.ts`). A scroll opens them again. An open dialog or a screen reader stops the fold. The folded header has two actions: refresh, and then search (at the current location) or the pin (at a saved place or a preview).

### 8.2 States
While the app waits for the location, "Where are we?" cycles through the 8 languages, with a seconds counter.

The permission and error screens show their text in the app language, and also in the phone language if it is different. They offer "Choose a place" and "Open Settings".

### 8.3 Footer, language button and sharing
The footer is outside the scrolling column and is always left-to-right. It has the display font name (a tap changes the font), the Help and About links, the version line (`v{version}`) and the language flag (a tap changes the language). Web: the footer also stays in view while the mouse is near the bottom edge or the footer has focus.

The chart view, Settings, Help and About show the language flag in a round button over the bottom right corner (`FloatingLanguageButton`, web `SettingsPage.svelte`). It stays on the right in every text direction, as in the footer. A tap shows the next language. Holding the button, or a tap on its arrow, lists all of them. The button takes no height from the page. Instead, the page keeps empty space under its content, so the end of the page can scroll out from under the button.

Each card has a share button. The shared image has the header, the card, and a footer with the app version and the web address (Android `combineBitmaps`, web `share.ts`; see 18.3).

### 8.4 Card order
`WeatherContent.kt` (web `WeatherScreen.svelte`) shows the cards in this order:

1. Alert banner and hero card. The banner shows when official alerts exist. The hero card shows the weather icon and description, the temperature (one decimal in Celsius), the low and high, and a share button. Under these, four tiles show the weather icon, the temperature in colour and the chance of rain for the next full hour and 4, 8 and 12 hours after it.
   - A line under the description shows the rain or snow outlook (`PrecipOutlook`, web `precipOutlook`). The nowcast value that covers the current time tells if rain or snow falls now. A start or stop inside the nowcast gets its time to the minute. After the end of the nowcast, the hourly weather codes decide.
   - A side column shows the US and EU AQI when the air quality is not good, and the UV index when it is moderate or higher.
   - `TemperatureTrend` shows the largest temperature change in the next 6 hours if it is over 5 °C (9 °F). The limit is the same whichever unit shows first.
   - `HighVsNormal` compares today's high with the 10-year normal if they differ by 2 °C or more.
2. Hourly Forecast, for the next 24 hours. A button in the title row opens the chart view (8.5). If the source is Open-Meteo and rain or snow comes in the next 2 hours, the nowcast card (`NowcastCard`) shows first.
   - The tabs (`ForecastTabs`) are Conditions, heat index, wind chill, precipitation, wind, pressure, humidity, UV and air quality. The heat index and wind chill tabs show only when an hour has the index, and the air quality tab only when air-quality data exists. Each card keeps its own last tab (`rememberSavedForecastMode` on Android, `hourlyForecastTab` and `dailyForecastTab` on the web), and opens on it the next time. A kept tab that the place does not have shows Conditions, and the kept choice stays.
   - Each tab shows a row of cards that scrolls sideways, with a chart that scrolls with it (`ChartScrub`): `TemperatureChart` for Conditions and `OverviewChart` for the other tabs.
3. 10-Day Forecast. It has the same tabs, with `DailyTemperatureChart` for Conditions, and its title button opens the chart view in the daily mode. A block on top (`ForecastChangesBlock`) lists up to 4 changes since yesterday's forecast. The daily temperature chart shows the normal highs and lows.
4. Current Conditions: 6 tiles. They are temperature on a dial from today's low to high (with the heat index or the wind chill when one applies), precipitation with the chance in the next hour, wind with a compass, gust, pressure with a gauge and 3-hour trend (`pressureTrend`), and humidity with dew point. If the weather code tells the kind of precipitation (sleet, freezing rain or hail), the precipitation tile uses the icon of that code (`precipIconCode`).
5. Sky & Air: the sun (day length with change vs yesterday, sunrise and sunset, civil twilight first/last light, and the noon sun), the moon (phase, rise and set, next new or full moon), the sun's declination with the days to the next solstice or equinox, air quality, UV, cloud cover and visibility. The air-quality tile opens `AirQualityDetailDialog` with the pollutants and the pollen.
6. Sea, only when the place has sea data: waves, swell, sea temperature, and the next high and low tides, with a note that the values are estimates.
7. Activities (`ActivitiesCard`): ratings for running, laundry (day only), UV safety (day only), skin comfort, car washing, driving and stargazing (night only). Rows that do not apply to the time of day are hidden. The rules and their limits are in `ActivityIndices` (web `activityIndices.ts`).

### 8.5 Chart view
The chart view is `ui/mobile/weather/chart/ChartViewScreen.kt` on Android and `ChartView.svelte` on the web. The shared math (`chartDays`, `chartDayMaxIndex`) is in `ui/chart/ChartViewMath.kt` (web `utils/chartView.ts`). The data comes from `WeatherData.chartHourly` (`ChartHour`).

The chart button of the hourly forecast opens the view in the hourly mode, and the one of the 10-day forecast opens it in the daily mode (`ChartViewMode`). Back closes it. The mode name (Hourly or Daily) follows the title, and a tap on it opens a list to change the mode (`ModeDropdown`).
- Hourly mode: up to 240 hours (10 days) in stacked panels that scroll sideways together. The view opens at the current hour. One finger scrolls the hours, and a tap moves the hour under it to the selection line.
- Daily mode: one point for each day, all in the width of the screen. A point holds the day's high and low, its totals, highest and mean values, and its highest hourly gust and air quality. A tap selects a day.

From top to bottom, the panels are:
1. a time axis with weather icons;
2. temperature, with dew point, heat index and wind chill;
3. precipitation, with the chance of rain;
4. wind, with gusts and direction arrows;
5. pressure;
6. humidity;
7. UV index, with the air quality as a dashed line on its own scale (only if an hour has a UV index or air quality).

A card above the panels shows the values of the selected hour or day in both units. A tap on the card swaps the units. The title and the card stay in view, and only the panels scroll (web: `SettingsPage` with `pinned`).

The card has a Heat Index or a Wind Chill tile when an hour or day in the view has that index. The tile takes the name of the index at the selected hour, or else of the first index in the view; a day with both shows the heat index. Its value is in the colour of its line.

The value text gets smaller until each value fits on one line (`VALUE_SIZES`). It does not get bigger again while the card shows the same tiles, so the size does not jump as the selection moves.

`ui/chart/ChartStyle.kt` (web `utils/chartStyle.ts`) holds the colours and line styles. The main-page charts and the TV charts use the same set.

### 8.6 Android TV
`TvActivity` shows the weather of one place, with screens made for the D-pad. The manifest declares it with the `LEANBACK_LAUNCHER` category and does not require a touchscreen. The phone and the TV share one APK, so there is one build and one release. The TV screens in `ui/tv/` are separate Compose screens: they do not use `WeatherContent`, but they use the data layer and the preferences (saved places, units, language) of the phone.

Rule: the TV has no weather source choice and no Advanced mode. Do not add them.

A card with focus has a white border. OK opens the card, and Back returns to the card that had focus. A TV screen shows the same values as the phone, except where this section tells otherwise.

The home screen (`TvActivity.kt`) has a panel on the left and two rows of cards on the right.
- The panel shows the place, the old-fix line (see 4.3), the worst alert, the current weather, the time and the update time. Its buttons open Air quality (when there is air-quality data), Current Conditions, Settings and About, and OK on the place opens Places.
- OK on the update time loads the weather again. The old weather stays on screen until the new weather comes. If the load fails, the panel shows "Couldn't refresh".
- The right side has one row of hourly cards and one row of daily cards. OK on a card opens its chart.

The forecast times are in the time zone of the place. The update time and the fix time are in the time zone of the TV. If the place is in another time zone (`isRemoteTimezone`), the panel shows the time of the place with a clock, and the weekday if the date is different, instead of the TV time. A TV icon then marks the TV's own times, and the hourly cards and the screensaver also show the TV time.

`TvChart.kt` has the hourly chart and the daily chart. Left and Right move the selected hour or day. In the hourly chart, Up and Down move one whole day. The screen shows one plot at a time, and OK shows the next plot.

Related values share a plot: temperature with dew point, heat index and wind chill (the daily chart adds the low); precipitation with the chance of rain; wind with gusts; and UV index with the air quality as a dashed line on its own scale. Humidity has its own plot, and so does pressure in the hourly chart. The cards above the plot show the values of the selected hour or day in both units.

`TvDetails.kt` has the current conditions: a row of two wide tiles (temperature, precipitation), then two rows of six tiles. The same file has the air-quality screen (both standards, pollutants, pollen) and the alerts screen with the full text.

`TvPlaces.kt` has the search, the device location and the saved places, with the same storage as the phone. `TvSettings.kt` has the Settings page (units, language, clock format and Help) and the About and Licenses pages (see section 13).

`TvDream.kt` is the screensaver, a `DreamService`. It shows the time, the weather of the place that the TV app shows, the worst alert and the next hours. The content drifts to prevent screen burn-in. A phone can also use this screensaver.

---

## 9. Internationalization (i18n)

Both platforms support 8 languages:

| Index | Language | Notes |
|-------|----------|-------|
| 0 | Malagasy (`mg`) | |
| 1 | Arabic (`ar`) | RTL layout, Eastern Arabic digits `٠-٩`, Arabic decimal separator `٫` |
| 2 | English (`en`) | |
| 3 | Spanish (`es`) | |
| 4 | French (`fr`) | |
| 5 | Hindi (`hi`) | Devanagari digits `०-९` |
| 6 | Nepali (`ne`) | Devanagari digits `०-९` |
| 7 | Chinese (`zh`) | |

One set of JSON files, `shared/i18n/locales/*.json`, gives both platforms the same texts. `flattenForWeb` adds the `web_only` keys and drops the `android_only` keys.
- Android: `shared/i18n/generate-android-strings.js` writes all `res/values*/strings.xml` files, the English `values/` included. The in-app language switch uses a localized `ContextWrapper` (`WeatherScreen.kt`) and `MainActivity.attachBaseContext`.
- Web: `svelte-i18n` gives reactive translations (`$_('key')`). `src/lib/i18n/locales` links to the shared files, and the Dockerfile copies the real files over the link. `<html dir="rtl">` is set when Arabic is selected.

On the first start, the app uses the first device language (Android, `DefaultLanguage.kt`) or browser language (web, `initI18n` in `i18n/index.ts`) that it has. If it has none of them, it uses English. An existing Android install keeps its saved language, which is Malagasy if the user never changed it.

Numbers use `Locale.US` internally. At display time, `localizeDigits()` (Android `SupportedLocale.localizeDigits()`) changes the digits, and changes the decimal point to the separator of the language: a comma for French, Spanish and Malagasy, and `٫` for Arabic.

Times follow the clock format setting (System default, 12-hour or 24-hour; System follows the 24-hour or 12-hour clock of the device on Android or of the browser region on the web). The helpers are in `ui/common/ClockFormat.kt` (`uses24HourClock`, `resolveUses24HourClock`, `clockPattern`, `hourLabelPattern`, `clockFormat`) and `web/src/lib/utils/date.ts` (`uses24HourClock`, `setClockFormat`, `resolveUses24HourClock`, `formatTimeAtLocation`, `formatHourAtLocation`).

A time with minutes is "21:05" or "9:05 PM". A full-hour label is "21:00" or "9 PM", but a place or device at a :30 or :45 offset keeps the minutes. The AM/PM marker is in the app language and has no dots, because the digit helper changes dots to commas.

---

## 10. Font system

Both platforms have 23 font pairings: the system default, 21 Google Fonts pairings, and Allo (index 22, one family for display and body). Tabular numbers (`tnum`) are on for 6 pairings: indexes 16 to 20, and 22.
- Android: `ui/theme/AppFonts.kt`. The `LocalDisplayFont` and `LocalBodyFont` CompositionLocals pass the fonts down the tree.
- Web: `src/lib/fonts.ts`. The CSS variables `--font-display`, `--font-body` and `--font-features` style the page. Each pairing points to a self-hosted CSS file in `static/fonts`, such as `/fonts/orbitron-outfit.css`, and `+layout.svelte` links the file of the selected pairing.

---

## 11. Widgets (Android)

There are two Glance home-screen widgets. `WeatherWidget` (4x1) shows the city, the temperature in both units, the weather description and the refresh time. `WeatherWidgetLarge` (4x2) adds feels-like, humidity, wind and a 3-day forecast row.

`WorkManager` updates the widgets every 30 minutes (`WeatherUpdateWorker`) while a widget is on the home screen. The forecast comes from `BaseWidgetWeatherFetcher`, a standalone Retrofit fetcher without Hilt. The widgets always use Open-Meteo (with the weather model of the app) and the device location, not the active favorite or the chosen weather source. The flavor `WidgetWeatherFetcher` uses the last known device position first (the standard flavor asks for a new fix when there is none), then the coordinates that the app saved.

The same update loads the active alerts with the app's `WeatherRepository.fetchAlerts`, through the `WidgetEntryPoint` Hilt entry point, so the alert settings apply. The widgets show the alert count as a badge, and `WidgetCache.kt` keeps the alerts with the weather.

A tap on the widget opens the app. A tap on the time refreshes the widget: `RefreshActionCallback` queues a one-time `WeatherUpdateWorker` job, because the fetch takes longer than a broadcast may run (a location fix alone can take 20 s). The app saves a place name with its last GPS position. The widget uses that name only if its own position is within about 5 km; else it looks up the name.

---

## 12. Advanced mode

Advanced mode is a switch in Settings (Android `ui/mobile/settings/SettingsScreen.kt`, saved as `settings_advanced_mode`; web `stores/advancedMode.ts`, `advanced_mode_enabled`). It stays on until the user turns it off. When it is on:
- Settings shows the weather source, alerts and location sections. Android: the location section has the geocoder choice. Web: it has only information about geocoding.
- The main screen shows the alert sources that failed.

Turning it off clears a place preview and loads the device weather again. Search and place previews work without Advanced mode.

---

## 13. Settings and pluggable data sources

The Settings screen always shows the Clock format choice (System default, 12-hour or 24-hour), the Advanced mode switch and an About row. With Advanced mode on, Settings also has these controls:
- The weather source: Open-Meteo (the default, with no key) or Pirate Weather (an optional API key, with a test button next to it).
- The weather model, for Open-Meteo only: Automatic (the default) or one model from `WEATHER_MODELS` (ECMWF IFS, ECMWF AIFS, GFS, ICON, Météo-France, UK Met Office, GEM, JMA). Each model has its own number of forecast days. Android: `WeatherModel.kt`. Web: `domain/weatherModel.ts`.
- The location section. Android: the geocoding source, the system geocoder or Nominatim. Web: information about geocoding.
- A main alerts switch and one switch for each of the 7 official alert sources.

Settings, Help and About share the `SettingsPage` layout. Help has three sections: places and favorites; language, font and units; weather data. Web: on iOS, outside the installed app, Help also has an Install section.

About shows the version, the hash and the UTC commit time (Android `BuildConfig.COMMIT_TIME`; web `__GIT_HASH__` and `__COMMIT_TIME__` from `vite.config.ts`). It also has the license, the Help and Licenses links, the source code and web links, and the device information (Android `DeviceInfo.kt`, web `lib/deviceInfo.ts`). A tap on the source code link, the web link, or the F-Droid or Obtainium badge shows a QR code that another phone can scan. A tap on the GitHub releases badge opens the releases page.

The Licenses page (`LicensesScreen`) has the credits for data, imagery, fonts and libraries (web: `lib/credits.ts`). A tap on a credit shows its licence text in the app (Android `R.raw`, web `static/licenses/`), or opens its licence page.

On the TV (`TvSettings.kt`), About is one list of full-width rows: the app with its version and build line, the copyright and licence, the four sharing links as buttons (OK shows the QR code), this device, and a Licenses row at the end. The TV Licenses page has one row for each credit. OK on a credit with a bundled text opens it with one card for each paragraph, so Up and Down scroll through the text. Back returns focus to the row the user came from.

---

## 14. Weather alerts

Official alerts come from 7 sources. Only official agencies issue alerts. Rule: the app makes no alerts of its own from the forecast; derived alerts were removed in 1.2.1, so do not add them again.

| Source | Area | Web access |
|--------|------|------------|
| NWS | United States | browser, direct |
| GDACS | world | browser, direct |
| MeteoAlarm | Europe | server proxy |
| JMA | Japan | browser, direct |
| ECCC | Canada | server proxy |
| BOM | Australia | server proxy |
| NHC | hurricanes | server proxy |

The web proxies the sources that do not send CORS headers (see section 18).

Android (`WeatherRepositoryImpl.kt`) is the canonical implementation of the parsers. The web (`lib/api/alerts/`) has the same severity mapping, field names, source tags and deduplication.

The app uses each source only for its countries. Android uses bounding boxes as a fallback. Where a regional source covers the place, the app skips GDACS (web: `api/alerts/index.ts`). The GDACS feed lists events for the whole world, so Android keeps one download for 10 minutes.

A MeteoAlarm alert shows only when its area names the area of the place:
- France: the department name must be the same ("Loire" is not "Haute-Loire").
- Italy: the region, with its Italian name.
- Other countries: whole words, without the words for the type of area.

In Spain, Slovenia, Norway, Sweden, Estonia, Finland, Ukraine, Czechia and Poland, the alert areas are zones that place names cannot match, so these countries also use the whole-word rule. An exact match would need the MeteoAlarm zone shapes. The project does not use them, on purpose.

The alert banner merges the source badges of all alerts. When there is more than one alert, each alert has its own expand and collapse control. Each source badge links to its alert. The banner is collapsed by default. Its colour is orange for a watch, red for a warning and purple for an emergency. The alerts load after the weather shows (see 4.2).

---

## 15. Build flavors (Android)

| | `standard` | `fdroid` |
|---|---|---|
| Location provider | `PlayServicesLocationProvider` | `NativeLocationProvider` |
| Permissions UI | Accompanist Permissions | Activity Result API (system permission request) |
| Default geocoder | System geocoder | Nominatim |
| Play Services | Included | Not included |
| Build command | `./gradlew assembleStandardRelease` | `./gradlew assembleFdroidRelease` |

The location providers differ:

- `PlayServicesLocationProvider` (`standard`): the fused provider with balanced power accuracy and a 10 s timeout for a fresh fix.
- `NativeLocationProvider` (`fdroid`): Android `LocationManager`. The last location is the newer of the GPS and network fixes when less than 24 hours old. A fresh fix is the first one from the GPS, network or passive provider, with a 30 s timeout; after a timeout, it falls back to a fix that is less than 24 hours old.

---

## 16. Build configuration

Android: versions are in `gradle/libs.versions.toml`. `jvmToolchain(21)` in `app/build.gradle.kts` gives a JDK 21 from any vendor on the F-Droid CI. `auto-provisioning=disabled` must stay in `gradle.properties`.

Web (in `web/`):
- `npm run dev`: Vite dev server at `localhost:5173`.
- `npm run build`: compiles the Svelte components, bundles all the JS into one chunk (`output.bundleStrategy: 'single'`), and writes the Node.js server to `build/`.
- `npm run check`: type-check with `svelte-check`.
- `npm test`: Vitest unit tests (`src/**/*.test.ts`).

---

## 17. Signing and release

Android release APKs are signed when `keystore.properties` exists, or when the `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` environment variables are set. Otherwise they are unsigned. Git ignores the keystore and `keystore.properties`. F-Droid builds the app from clean source tags and lists it as `orinasa.njarasoa.maripanatokana`.

---

## 18. Web server, service worker and deployment

### 18.1 Server
The web build uses `@sveltejs/adapter-node`. It makes a Node.js server (`node build/index.js`; `PORT`, default 3000) that serves the app. Do not use `adapter-static`.
- `hooks.server.ts` redirects `/svelte` to `/` and sets the security headers.
- `routes/api/alerts/{meteoalarm,bom,nhc,eccc}/+server.ts` proxy the alert sources that have no CORS. The proxies keep each response for 5 minutes (`lib/server/proxy.ts`, `ttlCache.ts`).
- `routes/api/csp-report` takes the violation reports of the Content Security Policy. `vite.config.ts` sets the policy, and the browser enforces it.

### 18.2 Service worker
`src/service-worker/index.ts` uses two caches and does not precache. On activate, it deletes all other caches.
- `app-{version}`: page navigations and app assets, network first, with the cache as offline fallback.
- `api-cache`: responses from `api.open-meteo.com`, `air-quality-api.open-meteo.com` and `nominatim.openstreetmap.org`, network first, at most 50 entries. Each entry gets an `X-SW-Cached-At` header, which `openMeteo.ts` reads to find stale data.

### 18.3 Screenshot sharing
`src/lib/share.ts` uses `html2canvas` to capture a PNG of the header and the card, with a footer that has `maripànaTokana v{version}` and the site address. The Web Share API shares the PNG; if it is not available, the PNG downloads. The PNG has the date and time in its EXIF data.

### 18.4 Deployment
A Docker multi-stage build (`node:24-alpine`) runs `node build/index.js`. The build context is the repository root. `docker-compose.yml` maps the host port (default 3080).
