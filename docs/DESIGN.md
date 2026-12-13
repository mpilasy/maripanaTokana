# maripànaTokana - Design & Implementation Guide

**maripànaTokana** (Malagasy for "a single thermometer") is a weather app for Android phones, Android TV and the web. The platforms have the same features, and the same structure and names. This guide covers all of them. A line that starts with "Android:" or "Web:" is true for one platform only.

- **Android**: Kotlin and Jetpack Compose, in `app/`. One APK has the phone screens (`MainActivity`) and the TV screens (`TvActivity`, started by a TV launcher). Wear OS and Android Auto are not supported.
- **Web**: a PWA built with SvelteKit and Svelte 5, in `web/`.

The app shows current conditions, an hourly forecast, a 10-day forecast, the sun, moon and sea, and saved places. Both forecasts have the same tabs (Conditions, Heat index and Wind chill when they apply, Precipitation, Wind, Pressure, Humidity, UV, and Air quality). Each tab shows a row of cards and a trend chart. A chart view shows up to 240 hours, or the days, in stacked panels. The app also has Help and About pages. Every measurement shows metric and imperial units together.

Android only: two Glance home-screen widgets, 4x1 and 4x2.

---

## Table of Contents

1. [Technology Stack](#1-technology-stack)
2. [Project Structure](#2-project-structure)
3. [Architecture Overview](#3-architecture-overview)
4. [App Startup & Location Flow](#4-app-startup--location-flow)
5. [Domain Models](#5-domain-models)
6. [Data Layer (API & Repositories)](#6-data-layer-api--repositories)
7. [Dependency Injection & State](#7-dependency-injection--state)
8. [UI Layer & Free-Scroll Layout](#8-ui-layer--free-scroll-layout)
9. [Internationalization (i18n)](#9-internationalization-i18n)
10. [Font System](#10-font-system)
11. [Widgets (Android)](#11-widgets-android)
12. [Advanced Mode](#12-advanced-mode)
13. [Settings & Pluggable Data Sources](#13-settings--pluggable-data-sources)
14. [Weather Alerts](#14-weather-alerts)
15. [Build Flavors (Android)](#15-build-flavors-android)
16. [Build Configuration](#16-build-configuration)
17. [Signing & Release](#17-signing--release)
18. [Key Design Decisions](#18-key-design-decisions)
19. [Web Server, Service Worker & Deployment](#19-web-server-service-worker--deployment)

---

## 1. Technology Stack

| Component | Android | Web |
|-----------|---------|-----|
| Language | Kotlin 2.4.21 | TypeScript |
| Build | Gradle 9.8.2, AGP 9.4.1 | Vite |
| UI | Jetpack Compose (BOM 2026.09.00) | SvelteKit 3, Svelte 5 |
| Widgets | Glance 1.2.0 | none |
| Dependency injection | Hilt 2.60.1 | none (Svelte stores) |
| Networking | Retrofit 2.11.0 + OkHttp 4.12.0 | `fetch` with a timeout helper (`api/http.ts`) |
| Serialization | Kotlinx Serialization 1.12.0 | JSON |
| Location | Play Services 21.4.0 (Standard) / LocationManager (F-Droid) | `navigator.geolocation` |
| Background work | WorkManager 2.12.0 | none |
| Permissions | Accompanist Permissions 0.37.3 (Standard) | browser prompt |
| i18n | generated `strings.xml` | `svelte-i18n` |
| Screenshots | `combineBitmaps` | `html2canvas` |
| Hosting | APK | `adapter-node` (`build/index.js`) |
| SDK | Min API 24, compile API 37, target API 36 | |

**Weather API:** [Open-Meteo](https://open-meteo.com) (default, no API key) and [Pirate Weather](https://pirateweather.net) (optional, the user enters their own API key). Both platforms call them from the client.

---

## 2. Project Structure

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

Web: `lib/actions/` has the Svelte actions (`longPress`, `dragScroll`). `lib/share.ts` captures screenshots. `lib/credits.ts` and `lib/deviceInfo.ts` feed the About page. `lib/installHint.ts` decides when to show the iOS Install link.

---

## 3. Architecture Overview

Both platforms have the same layers. Data flows one way: the UI observes state, the state holder calls the data layer, and the data layer calls APIs or local caches.

| Layer | Android (MVVM, Clean Architecture) | Web |
|-------|---------|-----|
| UI | `WeatherScreen.kt`, `WeatherContent.kt` (Compose), `ui/tv/*`, `widget/*` | `WeatherScreen.svelte` and the other components |
| State | `WeatherViewModel.kt` (`StateFlow`: UI state, saved places, refresh) | `stores/weather.ts`, `stores/savedLocations.ts` |
| Domain | Repository interfaces, value classes | Value objects in `lib/domain/` |
| Data | `WeatherRepositoryImpl`, `LocationRepositoryImpl` (Retrofit, geocoders) | `lib/api/` clients, `stores/location.ts` |
| Wiring | Hilt (`di/`) | Imports |

---

## 4. App Startup & Location Flow

### 4.1 Saved Locations & Current Location Navigation
- **Current Location**: the device position. Android: `LocationProvider` (Play Services or `LocationManager`). Web: `navigator.geolocation`.
- **Search and preview**: `SavedLocationsDialog` is the place search. A picked result shows as a preview for 12 hours (web: `locationOverride` in `stores/savedLocations.ts`). When no weather is on screen (for example, without location access), a picked result is saved directly.
- **Saved Favorites**: the empty heart in the header saves a preview. The full heart removes a saved place. Holding the place name renames it (`RenameLocationDialog`). There is no reorder. Web: the list is in `localStorage`.
- **Header Navigation**: the header actions are search, then heart and pin (only for a saved place or a preview; the pin goes back to the current location), then the settings gear. Under the header, a pager row has arrows and dots. Swipe (web: more than 80 px, not on the forecast strips), or tap the arrows, to cycle between Current Location and saved places. Holding an arrow opens a list of all places.
- **Shared places**: both platforms open a shared place as a preview. Android: `geo:` links, map links (Google, OpenStreetMap, Apple) and coordinates shared as text (`ACTION_SEND`, `SharedLocationParser`). Web: the manifest `share_target` and the `text`, `url`, `title`, `q` and `loc` URL parameters (`WeatherScreen.svelte`, `sharedLocationParser.ts`). Plus Codes are also accepted.

### 4.2 Fetch Sequence
1. The last saved weather for the place shows at once. Android: `WeatherCache` (one JSON file per place). Web: `weatherSnapshot.ts` (`weather_snapshot_v2`, also for offline use).
2. The weather, the air quality (Open-Meteo only), the place name and the country load at the same time.
3. The alerts load after the weather shows, and merge in when they come. Results for other coordinates are dropped.

Android: the device fix has two steps. `getLastLocation()` returns the cached position at once. `getFreshLocation()` gets a new position in the background. If the position moved more than 5 km, or step 1 gave nothing, the weather loads again. The whole fetch has a 45-second timeout.

Web: the app loads the location again when it moves more than 0.045° (about 5 km). Timeouts: geolocation 15 s, Nominatim 10 s. If the service worker answers with an old cached response, the app marks the data as stale and shows the "refresh failed" line with the offline reason.

**Old fix**: a fix keeps its time. A fix is old when it is more than 30 minutes old, or when the fresh request failed and the cached fix is used (Android: `LocationFix`, `fallback`; web: `cached_location` in `localStorage` and the `lastKnownLocation` store). When the shown weather is for the device location and its fix is old, the header shows "Using last known location · 14:05" under the place (the fix time, in the format of the "Updated" line). The TV home shows the same line. Saved places and previews do not show it.

**Refresh**: pull to refresh, tap the update time, or come back to the app (web: make the tab visible) after 30 minutes (Android: `refreshIfStale` on resume).

---

## 5. Domain Models

The four measurement models (`Temperature`, `WindSpeed`, `Pressure`, `Precipitation`) store canonical units (Celsius, m/s, hPa, mm) and derive display values on demand. `displayDual(metricPrimary)` returns the `(primary, secondary)` strings. Android: `@JvmInline value class`, so the compiler stops type mixing and there is no allocation cost. Web: immutable objects in `lib/domain/`. A change to one platform's model needs the same change on the other.

**Air quality** (`AirQualityIndex.kt`, `HourlyAirQuality.kt`, `DailyAirQuality.kt`; web `airQuality.ts`, `dailyAirQuality.ts`):
- The app holds the US AQI and the European AQI from Open-Meteo (`us_aqi`, `european_aqi`) and maps them to 5 tiers: Good, Moderate, Unhealthy, Very Unhealthy and Hazardous. The app does not calculate the index. The primary standard (EU or US) depends on the country.
- Pollutants: PM2.5, PM10, NO2, O3, SO2, CO, ammonia and dust.
- Pollen: Alder, Birch, Grass, Mugwort, Olive and Ragweed. The 6 types share one risk scale (web `pollenTierFor`).
- `HourlyAirQuality` feeds the Air quality tabs. The daily value is the worst AQI of the day. A future day with less than 6 hours of data has no value. Today needs only 1 hour.

**`WeatherData`** (`WeatherData.kt`, web `weatherData.ts`) is the complete snapshot: current conditions, official alerts (7 sources), the next 24 hours, the 15-minute precipitation nowcast (`minutelyForecast`), 10 days, the AQI and the hourly AQI forecast, the UV index, and sunrise and sunset. `chartHourly` (`ChartHour`) holds up to 240 hours for the chart view. Other models: `ThermalIndices` (heat index and wind chill), `Normals` and `ForecastChanges`, `Moon` and `Seasons`, `SeaConditions`, `ActivityIndices` (`fromWeatherData()`), `WeatherAlert`, `SavedLocation`, and `AppSettings` (web: `preferences.ts`).

---

## 6. Data Layer (API & Repositories)

- **Weather Forecast** (`OpenMeteoApiService.kt`, `openMeteo.ts`): requests current, hourly, 15-minute precipitation and daily variables with `forecast_days=11`. The extra day makes sure the chart view has 240 hours. The mapper keeps 10 days and the next 24 hours.
- **Air Quality & Pollen** (`OpenMeteoAirQualityApiService.kt`, `openMeteoAirQuality.ts`): current AQI, per-pollutant values, CAMS pollen, and the hourly AQI forecast (`forecast_days=5`, which feeds the 10-day forecast).
- **Sea** (`OpenMeteoMarineApiService.kt`, `openMeteoMarine.ts`): waves, swell, sea temperature and the sea level for the tides. An inland place gets no sea data, and the Sea card does not show.
- **Normals** (`OpenMeteoArchiveApiService.kt`, `openMeteoArchive.ts`): past weather (ERA5) for the normal highs and lows. Android: `NormalsCache.kt` keeps them for each place for 30 days. Old forecasts are kept to find what changed since yesterday (Android `ForecastSnapshotStore.kt`, web `forecastHistory.ts`).
- **Pirate Weather** has no air quality, so the Air quality tabs do not show with that source.
- **Geocoding**: place search uses the Open-Meteo Geocoding API first, with Nominatim as fallback. Nominatim also does the reverse lookup. Place names are split into a primary city name and region or country subtext. The location details card shows the coordinates in DMS and decimal, and the Plus Code. Android: the user picks the System Geocoder or Nominatim in Settings (Advanced Mode). The default is the System Geocoder in the standard flavor and Nominatim in the F-Droid flavor.
- **Network** (Android): all services share one OkHttp client with a 10 MB HTTP cache (`cacheDir/http`) and a 40-second call timeout.
- **Nominatim policy** (Android): `RateLimitedNominatimApiService` sends one request at a time, at most one per second, and keeps the last 32 reverse results by coordinates and language. One refresh asks for the same place up to 3 times (name, Latin-letter name, country for alerts).

---

## 7. Dependency Injection & State

Android: Hilt injects singletons and repositories through `di/NetworkModule.kt`, `di/CommonLocationModule.kt` (binds `LocationRepository`) and `di/RepositoryModule.kt`. The flavor `LocationModule.kt` files in `app/src/standard/` and `app/src/fdroid/` bind the `LocationProvider`, and their `LocationBindingModule` binds the `PermissionHandler`.

Web: Svelte stores in `lib/stores/` drive the state, and most persist in `localStorage`.
- `weather.ts`: the state (`loading`, `success`, `error`) and the refresh.
- `savedLocations.ts`: the favorites, the active place and the dialog visibility.
- `preferences.ts`: `metricPrimary`, `fontIndex`, `localeIndex`, the weather source and model, the API key and the alert switches.
- `advancedMode.ts`: the Advanced Mode switch (`advanced_mode_enabled`).
- `weatherSnapshot.ts`: the last weather for each place.

---

## 8. UI Layer & Free-Scroll Layout

This section describes the phone and web screens. The chart view is in 8.5 and the TV screens are in 8.6.

All cards are always open. They sit in one scrolling column (Android `WeatherContent.kt`, web `WeatherScreen.svelte`). The UI has no accordion and no snap paging. The header and the pager row are fixed at the top, and the column scrolls under them with a fade at its top edge. The footer is fixed at the bottom. Android: sizes scale with the screen width (`LocalScale`: 1, 0.8 or 0.7).

The background is a navy gradient (`#0E0B3D` to `#1A1565`) with the Blue Marble image at 12% opacity. The cards use glass surfaces on a dark scheme. Android: `ui/theme/Color.kt`. Web: the CSS tokens in `+layout.svelte` (`--surface-section`, `--surface-tile`, `--surface-tile-highlight`, `--hairline`, `--hero-gradient`) with the same values. The hero gradient is diagonal (`160deg`) on the web and vertical on Android.

Web: the header is inline in `WeatherScreen.svelte`. The other components are in `lib/components/` with the same names as on Android (`HeroCard`, `HourlyForecast`, `DailyForecast`, `CurrentConditions`, `SeaCard`, `ActivitiesCard`, `ChartView`, `Footer`, and so on).

### 8.1 Header Location Switcher
The top header provides instant location control:
- Location name + region subtext. An icon switches a name in another script to Latin letters.
- For a place in another time zone, a chip shows its local time.
- The grid icon opens the location details card: place, DMS and decimal coordinates, Plus Code. Tap a line to open a map; hold a line to copy it.
- The "Updated" line: tap it to refresh. When a refresh fails, a red line gives the reason.
- Search, heart, pin and settings actions, and the pager row (see 4.1).
- After a few seconds without scrolling, the header folds to the name line (`IdleChrome`). Its actions are then refresh, and search (at the current location) or the pin (at a saved place or a preview); settings is not there. A scroll opens the header again.

### 8.2 States
- **Loading**: "Where are we?" cycles through the 8 languages, with a seconds counter.
- **Permission and error screens**: the text shows in the app language and, when different, in the phone language. They offer "Choose a place" and "Open Settings".
- **Refresh**: pull to refresh, tap the update time, or come back to the app after 30 minutes (`refreshIfStale` on resume).

### 8.3 Shared Places
Both platforms open a shared place as a preview (see 4.1).

### 8.4 Card Order
`WeatherContent.kt` shows the cards in this order:
1. **Alert banner and hero card**: The banner shows official alerts when any exist. The hero card shows the weather icon and description, the temperature (one decimal in Celsius), the low and high, and a share button. A side column shows the rain or snow outlook (`PrecipOutlook`, web `precipOutlook`): rain or snow now comes from the nowcast value that covers the current time, as on the nowcast card; a start or stop inside the nowcast has its time to the minute; past the nowcast, the hourly weather codes decide. It also shows the US and EU AQI when air quality is not good. Under these, four hour tiles show the weather at +0, +4, +8, and +12 hours.
2. **Hourly forecast**: The title row has a button that opens the chart view (8.5). The nowcast card (`NowcastCard`) shows first, only when the source is Open-Meteo and rain or snow comes in the next 2 hours. Tabs follow (`ForecastTabs`): Conditions, Heat index and Wind chill (each only when an hour has it), Precipitation, Wind, Pressure, Humidity, UV, and Air quality. Each tab shows a row of cards that scrolls sideways, with a chart that scrolls with it (`ChartScrub`): `TemperatureChart` (hourly) or `DailyTemperatureChart` (daily) for Conditions, and `OverviewChart` for the other tabs. The Air quality tab shows only when air quality data exists. The hourly list has the next 24 hours.
3. **10-day forecast**: The title row has a button that opens the chart view in the daily mode (8.5). It has the same tabs as the hourly forecast. A block on top (`ForecastChangesBlock`) lists up to 4 changes since yesterday's forecast. The cards and the daily temperature chart show the normal highs and lows.
4. **Current conditions**: 6 tiles: temperature with feels-like, precipitation with cloud cover (the rain or snow now; with both, the snow and a line for the rain; the icon is the weather code's when it tells the kind, such as sleet, freezing rain or hail, `precipIconCode`), wind with compass, gust, pressure with gauge, and humidity with dew point.
5. **Sun & Air**: the sun tile (arc with the length of the day, sunrise and sunset, and the noon sun from overhead today and in a year), the moon tile (arc, phase, rise and set, next new or full moon), the declination tile (dial from 23° S to 23° N, days to the next solstice or equinox), air quality with a dial, UV with a dial, cloud cover, and visibility. The air-quality tile opens `AirQualityDetailDialog` (pollutants and pollen).
6. **Sea** (only when the place has sea data): waves, swell, sea temperature, and the next high and low tides, with a note that the values are estimates.
7. **Activities** (`ActivitiesCard`): Ratings for running, laundry, UV safety, skin comfort, car washing and driving (`ActivityIndices`, web `activityIndices.ts`). Skin comfort: the dew point (below 5, -2 and -10 °C) or a humidity below 35 or 25 %. Car washing: rain or snow now, frost, or a wet day (50 % or 1 mm) today or tomorrow is poor; a wet day after tomorrow, or 30 % tomorrow, is fair. Driving: from the WMO code (freezing rain, heavy snow or hail; snow, fog or heavy rain; light rain), the visibility (200 m, 1 km, 5 km), the gusts (25, 17, 12 m/s) and rain at 1 °C or less. The other ratings use the current weather.

The hero card also shows the largest change of the temperature in the next 6 hours, when it is over 5 °C (9 °F) whatever unit shows first (`TemperatureTrend`), and, when the high differs from the 10-year normal by 2 °C or more, today's high against the normal (`HighVsNormal`). The four hour tiles show the temperature in colour and the chance of rain.

### 8.5 Chart View
`ui/mobile/weather/chart/ChartViewScreen.kt`. The chart button in the hourly forecast card opens it in the hourly mode, and the one in the 10-day forecast card opens it in the daily mode (`ChartViewMode`); Back closes it. Under the place name, the title is followed by the mode (Hourly or Daily) with an arrow: a tap opens a list under it to change the mode (`ModeDropdown`). The hourly mode shows up to 240 hours (10 days) in stacked panels that scroll sideways together, and opens at the current hour. The daily mode shows one point for each day of the daily forecast in the same panels, all in the width: the high and low, the daily totals, highest and mean values, and the highest hourly gust and air quality of each day (`chartDays`, `chartDayMaxIndex`); a tap selects a day. The panels, from top to bottom, are a time axis with weather icons, temperature (with dew point, heat index and wind chill), precipitation (with the chance of rain), wind (with gusts and direction arrows), pressure, humidity, and UV index with the air quality as a dashed line on its own scale (only when an hour has a UV index or air quality). A card at the top shows the values of the selected hour or day in both units; a tap changes the units. The title and the card stay in view, and only the panels under them scroll (web: `SettingsPage` with `pinned`). Its Wind Chill or Heat Index tile (only when an hour or day has one; named after the index of the selected hour, else the first one of the view) shows the index in the colour of its line, the same values as the lines (in the daily mode, from the day's high or low); a day with both shows the heat index. The values are 13 sp, or 12, 11 or 10 sp when one does not fit its tile on one line (`VALUE_SIZES`); the size only goes down while the card shows the same tiles. One finger scrolls the hours, and a tap moves the hour under it to the selection line. The data comes from `WeatherData.chartHourly` (`ChartHour`). `ui/chart/ChartStyle.kt` holds the colours and line styles that the main-page charts and the TV charts also use. The web has the same view in `ChartView.svelte`.

### 8.6 Android TV
`TvActivity` (declared in the manifest with the `LEANBACK_LAUNCHER` category and no touchscreen requirement) shows the weather of one place with screens made for the D-pad. A card has a white border when it has focus; OK opens it; Back returns to the card that had focus. The TV screens use the phone's data layer and preferences (saved places, units, language) but not `WeatherContent`.
- **Home** (`TvActivity.kt`): a left panel with the place (and "Using last known location · time" when the device fix is old), the worst alert, the weather icon, temperature, feels-like, the time and the update time (OK on it loads the weather again at once, as a tap on the phone's update time; the screen keeps the old weather until the new weather comes, and shows "Couldn't refresh" when it fails), an air-quality button, and Details, Settings and About buttons. On the right, one row of hourly cards and one row of daily cards. OK on an hour or a day opens its chart. The forecast times are the place's. The update time and the fix time are the TV's own, as on the phone. For a place in another time zone (`isRemoteTimezone`), the panel shows the place's time with a clock (with the weekday when the date differs), a TV icon marks the TV's own times, and the hourly cards and the screensaver hours also show the TV's time.
- **Charts** (`TvChart.kt`): the hourly chart and the daily chart. Left and right move the selected hour or day; up and down move a whole day in the hourly chart; OK shows the next value. Related values share one plot: temperature with dew point, heat index and wind chill (the daily chart also has the low); precipitation with the chance of rain; wind with gusts; UV index with the air quality as a dashed line on its own scale; the humidity; and, in the hourly chart, the pressure. The cards above the plot show the values of the selected hour or day in both units. The title row also shows the time and the update time, as on Details.
- **Details** (`TvDetails.kt`): the place with the time and the update time, as on the home panel. A first row of two wide tiles: the temperature (with the heat index or wind chill when one applies, as on the phone) and the precipitation (as on the phone, with the chance of precipitation in the next hour). Then two rows of six: wind, gust, pressure, humidity and dew point, UV, visibility; air quality, sunrise, sunset, moon, the noon sun, and the declination. There is no cloud cover tile: it did not fit. The same file has the air-quality screen (both standards, pollutants, pollen) and the alerts screen (full text).
- **Places** (`TvPlaces.kt`): search, device location and the saved places, with the same storage as the phone.
- **Settings** (`TvSettings.kt`): units, language, Help, and About. The weather source choice and the Advanced Mode options are not on the TV.
- **Screensaver** (`TvDream.kt`): a `DreamService` that shows the time, the weather of the TV app's place, the worst alert and the next hours. The content drifts to avoid screen burn-in. Phones can choose it too.

The **footer** is outside the scrolling column, and always left-to-right. It has the display font name (tap to change the font), the Help and About links, the version line (`v{version} • #{git hash} • {build time}`), and the language flag (tap to change the language). Web: it also has an Install link on iOS only (`InstallDialog`: Share, then Add to Home Screen).

The chart view, Settings, Help and About have the language flag in a round button over the bottom right corner (`FloatingLanguageButton`, web `SettingsPage.svelte`), on the right in every text direction, as in the footer: a tap shows the next language, and holding it or the arrow lists them. It takes no height from the page; the page keeps room under its content, so the end can scroll out from under it.

Each card has a share button. The shared image is the header and the card, with a footer that has the app version and the web address (Android `combineBitmaps`, web `share.ts`; see section 19).

---

## 9. Internationalization (i18n)

Both platforms support 8 languages:
- **Index 0**: Malagasy (`mg`)
- **Index 1**: Arabic (`ar`, RTL layout, Eastern Arabic digits `٠-٩`, Arabic decimal `٫`)
- **Index 2**: English (`en`)
- **Index 3**: Spanish (`es`)
- **Index 4**: French (`fr`)
- **Index 5**: Hindi (`hi`, Devanagari digits `०-९`)
- **Index 6**: Nepali (`ne`, Devanagari digits `०-९`)
- **Index 7**: Chinese (`zh`)

The texts come from `shared/i18n/locales/*.json`. `flattenForWeb` adds the `web_only` keys and drops the `android_only` keys.
- Android: `shared/i18n/generate-android-strings.js` writes all `res/values*/strings.xml` files, including the English `values/`. The in-app language switch uses a localized `ContextWrapper` (`WeatherScreen.kt`) and `MainActivity.attachBaseContext`.
- Web: `svelte-i18n` handles reactive translations (`$_('key')`). `src/lib/i18n/locales` links to the shared files. The Dockerfile copies the real files over the link. `<html dir="rtl">` is set when Arabic is selected.

On the first start, the app uses the first device language (Android, `DefaultLanguage.kt`) or browser language (web, `initI18n` in `i18n/index.ts`) that it has, else English. An Android app that was installed before keeps its language (Malagasy if the user never changed it).

Numbers use `Locale.US` internally. At display time, `localizeDigits()` (Android `SupportedLocale.localizeDigits()`) changes the digits, and the decimal point to the language's separator: a comma for French, Spanish and Malagasy, and `٫` for Arabic.

Times follow the 24-hour or 12-hour clock of the device (Android `DateFormat.is24HourFormat`, whose default comes from the device region) or of the browser region (web `Intl` `hourCycle`). The helpers are `ui/common/ClockFormat.kt` (`uses24HourClock`, `clockPattern`, `hourLabelPattern`, `clockFormat`) and `web/src/lib/utils/date.ts` (`uses24HourClock`, `formatTimeAtLocation`, `formatHourAtLocation`). A time with minutes is "21:05" or "9:05 PM"; a full-hour label is "21:00" or "9 PM" (a place or device at a :30 or :45 offset keeps the minutes). The AM/PM marker is in the app language, without dots, because the digit helper changes dots to commas.

---

## 10. Font System

Both platforms have 23 font pairings: the system default, 21 Google Fonts pairings, and Allo (index 22, one family for display and body). Tabular numbers (`tnum`) are on for 6 pairings (indexes 16 to 20, and 22).
- Android: `ui/theme/AppFonts.kt`. `LocalDisplayFont` and `LocalBodyFont` CompositionLocals pass the fonts down the tree.
- Web: `src/lib/fonts.ts`. The CSS variables `--font-display`, `--font-body` and `--font-features` style the page. Each pairing points to a self-hosted CSS file in `static/fonts` (for example `/fonts/orbitron-outfit.css`). `+layout.svelte` links the file of the selected pairing.

---

## 11. Widgets (Android)

Two Glance home screen widgets:
- **4x1 (`WeatherWidget`)**: city, dual-unit temperature, weather description, and refresh time.
- **4x2 (`WeatherWidgetLarge`)**: adds feels-like, humidity, wind, and a 3-day forecast row.

`WorkManager` updates them every 30 minutes (`WeatherUpdateWorker`, `BaseWidgetWeatherFetcher`: a standalone Retrofit fetcher, no Hilt). The same fetch loads the active alerts with the app's `WeatherRepository.fetchAlerts` (through the `WidgetEntryPoint` Hilt entry point, so the alert settings apply), and the widgets show their count as a badge. The widget cache (`WidgetCache.kt`) also keeps the alerts. The flavor `WidgetWeatherFetcher` tries a fresh location fix first, then the saved coordinates. The widgets always use Open-Meteo and the device location, not the active favorite or the chosen weather source.

Tapping the widget opens the app. Tapping the time refreshes it: `RefreshActionCallback` queues a one-time `WeatherUpdateWorker` job, because the fetch (a location fix can take 20 s) is longer than a broadcast may run. The widget shows the place name that the app saved with its last GPS position only when the widget position is within about 5 km of it. Else it looks up the name.

---

## 12. Advanced Mode

A switch in Settings (Android `ui/mobile/settings/SettingsScreen.kt`, saved as `settings_advanced_mode`; web `stores/advancedMode.ts`, `advanced_mode_enabled`). It stays on until the user turns it off. It:
- Shows the Weather source, Alerts and (Android) Location (geocoder) sections in Settings.
- Shows the alert sources that failed, on the main screen.
- When turned off, clears a place preview and loads the device weather again.

Search and place previews do not need Advanced Mode. The 12-hour limit applies to a preview. The TV has no Advanced Mode.

---

## 13. Settings & Pluggable Data Sources

The Settings screen always shows the Advanced mode switch and an About row. Web: it also shows the geocoding information. With Advanced Mode on, it also controls:
- **Weather Source**: Open-Meteo (default, keyless) or Pirate Weather (optional API key with an inline test).
- **Weather Model** (Open-Meteo only): Automatic (default) or one model from `WEATHER_MODELS` (ECMWF IFS, ECMWF AIFS, GFS, ICON, Météo-France, UK Met Office, GEM, JMA). Each model has its number of forecast days. Android: `WeatherModel.kt`. Web: `domain/weatherModel.ts`.
- **Geocoding Source** (Android): System Geocoder or Nominatim.
- **Alert Toggles**: a master alerts switch and one toggle for each of the 7 official sources.

Settings, Help and About share the `SettingsPage` layout. Help has three sections (Places and favorites; Language, font and units; Weather data). About has the version, the hash and the UTC commit time (Android `BuildConfig.COMMIT_TIME`; web `__GIT_HASH__` and `__COMMIT_TIME__` from `vite.config.ts`), the license, the Help and Licenses links, the source code and web links, the F-Droid and Obtainium badges (a tap shows the QR code, for another phone to scan), the GitHub releases badge (a tap opens it), and the device information (Android `DeviceInfo.kt`, web `lib/deviceInfo.ts`). The Licenses page (`LicensesScreen`) has the credits for data, imagery, fonts and libraries (web: `lib/credits.ts`). A tap on a credit shows its licence text in the app (Android `R.raw`, web `static/licenses/`), or opens its licence page.

The TV About is one list of full-width rows: the app with its version and build line, the copyright and licence, the four sharing links as buttons side by side (OK shows the QR code; F-Droid and Obtainium with their badge), this device (label and value in two columns), and a Licenses row last. The TV Licenses page has one row for each credit under its section. OK on a credit with a bundled text opens it, one card per paragraph, so Up and Down scroll through it. Back returns focus to the row it came from.

---

## 14. Weather Alerts

Official alerts come from 7 sources: NWS (US), GDACS (global), MeteoAlarm (Europe), JMA (Japan), ECCC (Canada), BOM (Australia), and NHC (hurricanes). Only official agencies supply alerts. The app makes no alerts of its own.
- **Parsing**: Android (`WeatherRepositoryImpl.kt`) is the canonical implementation. Web (`lib/api/alerts/`) has the same severity mapping, field names, source tags and deduplication.
- **CORS** (web): the browser calls NWS, GDACS and JMA directly. MeteoAlarm, BOM, NHC and ECCC go through server routes (see section 19).
- **Multiple alerts UI**: alerts from several sources show merged source badges on the banner, with an expand and collapse control for each alert. The banner is collapsed by default: orange for a watch, red for a warning or emergency. Source badges link to the alert.
- **Coverage**: each source is used only for its countries (Android: with bounding boxes as fallback). GDACS is skipped where a regional source covers the place (web: `api/alerts/index.ts`). The GDACS feed lists events for the whole world, so Android keeps one download for 10 minutes.
- **MeteoAlarm areas**: an alert shows only when its area names the place's area. France must have the same department name ("Loire" is not "Haute-Loire"). Italy uses the region, with its Italian name. Other countries match whole words, without the words for the type of area. In Spain, Slovenia, Norway, Sweden, Estonia, Finland, Ukraine, Czechia and Poland, the alert areas are zones that place names cannot match, so these countries also use the whole-word rule. Matching them exactly needs the MeteoAlarm zone shapes, which the project does not use (a decision, not a gap).
- **Loading**: alerts load after the weather shows (see 4.2).

---

## 15. Build Flavors (Android)

| | `standard` | `fdroid` |
|---|---|---|
| Location Provider | `PlayServicesLocationProvider` | `NativeLocationProvider` |
| Permissions UI | Accompanist Permissions | Simplified native dialogs |
| Default Geocoder | System Geocoder | Nominatim |
| Play Services Blob | Included | **Excluded** |
| Build command | `./gradlew assembleStandardRelease` | `./gradlew assembleFdroidRelease` |

---

## 16. Build Configuration

Android: versions are in `gradle/libs.versions.toml`. `jvmToolchain(21)` in `app/build.gradle.kts` gives a vendor-agnostic JDK 21 on F-Droid CI. `auto-provisioning=disabled` stays set in `gradle.properties`.

Web (in `web/`):
- `npm run dev`: Vite dev server at `localhost:5173`.
- `npm run build`: compiles the Svelte components, bundles the JS into a single chunk (`output.bundleStrategy: 'single'`), and emits the Node.js server to `build/`.
- `npm run check`: type-check with `svelte-check`.
- `npm test`: Vitest unit tests (`src/**/*.test.ts`).

---

## 17. Signing & Release

Android release APKs are signed when `keystore.properties` exists or the `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` environment variables are set. Otherwise they are unsigned. The keystore and `keystore.properties` are gitignored. F-Droid builds are built from clean source tags and listed as `orinasa.njarasoa.maripanatokana`.

---

## 18. Key Design Decisions

- **Free-Scroll Layout**: all cards stay open in one scrolling column.
- **Tabbed Forecasts**: the hourly and 10-day forecasts each show a row of cards with an overview chart. Tabs switch the measurement. The chart view shows all measurements at once.
- **One APK for phone and TV** (Android): the TV screens are separate Compose screens in `ui/tv/`, with their own entry activity, and they share the data layer.
- **Same structure on both platforms**: the same features, files and names.
- **Immutable measurement types**: value classes (Android) and value objects (web) keep unit conversion in one place.
- **Dual Units**: metric and imperial show together, with an instant global unit toggle.
- **Shared i18n locales**: one set of JSON files gives both platforms the same texts.
- **Single-chunk web bundle**: all JS compiles into one chunk.
- **No derived alerts**: only official agencies supply alert data.

---

## 19. Web Server, Service Worker & Deployment

**Server** (`@sveltejs/adapter-node`): the build is a Node.js server (`node build/index.js`; `PORT`, default 3000) that serves the app. Do not use `adapter-static`.
- `hooks.server.ts` redirects `/svelte` to `/` and sets the security headers.
- `routes/api/alerts/{meteoalarm,bom,nhc,eccc}/+server.ts` proxy the alert sources that have no CORS. The proxies keep each response for 5 minutes (`lib/server/proxy.ts`, `ttlCache.ts`).
- `routes/api/csp-report` takes the reports of the report-only Content Security Policy (set in `vite.config.ts`).

**Service worker** (`src/service-worker/index.ts`): it uses two caches and does not precache. On activate, it deletes other caches.
- `app-{version}`: page navigations and app assets (NetworkFirst, offline fallback to the cache).
- `api-cache`: responses from `api.open-meteo.com`, `air-quality-api.open-meteo.com` and `nominatim.openstreetmap.org` (NetworkFirst, at most 50 entries, stamped with `X-SW-Cached-At`). `openMeteo.ts` reads this header to detect stale data.

**Screenshot sharing** (`src/lib/share.ts`): `html2canvas` captures a PNG of the header and the card, with a footer that has `maripànaTokana v{version}` and the site address. The Web Share API shares it, or it downloads. The PNG has the date and time in its EXIF data.

**Deployment**: a Docker multi-stage build (`node:24-alpine`) runs `node build/index.js`. The build context is the repository root. `docker-compose.yml` maps the host port (default 3080).
