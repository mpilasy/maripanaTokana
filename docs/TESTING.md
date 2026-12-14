# Testing Guide

This guide covers the Android app (F-Droid and standard flavors, phone and TV) and the web app (PWA). Write a check once. A note that starts with "Android:", "Web:" or "TV:" applies to that platform only.

## Automated Tests

```bash
# Android
./gradlew testFdroidDebugUnitTest testStandardDebugUnitTest   # JVM unit tests
./gradlew lintFdroidDebug                                     # Android lint

# Web (run in web/)
npm install
npm run check    # svelte-check and the service worker type check
npm test         # Vitest unit tests
npm run build    # production build in build/ (adapter-node)
node build/index.js   # run the built server (PORT, default 3000)
```

The build must finish with no error. One warning is expected: Vite warns that some chunks are larger than 500 kB.

Android unit tests are in `app/src/test/java/orinasa/njarasoa/maripanatokana/` (JUnit 4 and MockK). They cover the domain models, the chart view math, the location parsers (coordinates, Plus Codes, shared links, place names, scripts), the geocoders, the Open-Meteo mapper, the weather cache, the alert-source failures, the country resolver, the widget formats and `WeatherViewModel`. There are no instrumented tests (`app/src/androidTest` is empty).

`WeatherViewModel` takes its IO dispatcher in its constructor. The Hilt constructor gives `Dispatchers.IO`. The tests give their `StandardTestDispatcher`. Then no cache work continues after a test ends. A class that starts coroutines on `Dispatchers.IO` and has coroutine tests must do the same. If not, the next test can fail with `UncaughtExceptionsBeforeTest`.

Web unit tests are the `src/**/*.test.ts` files. Vitest runs them in the Node environment. The settings are in `web/vite.config.ts`. The tests are next to the code they test (`src/lib/api/`, `domain/`, `stores/`, `utils/`, `server/`). There are no end-to-end tests.

CI runs on each push to `main` and each pull request:
- `ci.yml`: the i18n parity check (`node scripts/check_i18n_parity.js`), the Android unit tests, lint (allowed to fail), and on web `npm ci`, `npm run check`, `npm test` and `npm run build`.
- `version-sync-check.yml`: checks that the Android and web versions match.
- `fdroid-build.yml`: on a version tag (`v*`), builds the F-Droid and standard release APKs and makes the GitHub release.

Check the status at https://github.com/mpilasy/maripanaTokana/actions.

Two scripts test on a device or emulator:
- `scripts/test_fdroid_build.sh`: builds the F-Droid release, checks that it has no Google classes, checks the metadata and fastlane files, checks that two builds are identical, and tests on a device.
- `scripts/test_permission_flow.sh`: the permission, location and weather scenarios that the top of the script lists. Start the emulator with `emulator -avd <name> -wipe-data` first. Set `TEST_DEV` to choose the device. It uses the emulator console to set the location.

## Test Setup

### Android

- Device or emulator (API 24 and up), and USB debugging for a physical device.
- Build: `./gradlew assembleFdroidDebug` (or `assembleFdroidRelease`).
- Install: `adb install app/build/outputs/apk/fdroid/debug/app-fdroid-debug.apk`. On a phone with more than one user, add `--user 0`.
- Emulators: `emulator -list-avds` lists them. `emulator @<name>` starts one.
- Mock location: `scripts/set_default_mock_location.sh` puts all running emulators at Antananarivo (`emu geo fix`). For another place, or for the `network` and `fused` providers too, use the test-provider commands in [SCREENSHOTS.md](SCREENSHOTS.md#method) (step 2). Remove the test providers when you finish (the last step).

### Web

- Dev server: `npm run dev`, then open `http://localhost:5173`.
- Production build (needed for the service worker and offline checks): `npm run build && npm run preview`, then open `http://localhost:4173`. Or run Docker: `docker compose up -d --build` in `web/`, then open `http://localhost:3080/`.

### F-Droid APK checks (Android)

```bash
unzip -q app/build/outputs/apk/fdroid/debug/app-fdroid-debug.apk -d /tmp/fdroid-test
find /tmp/fdroid-test -name "*.dex" -exec strings {} \; | grep -i "FusedLocationProviderClient\|PlayServices"
# Must return nothing
ls -lh app/build/outputs/apk/fdroid/debug/app-fdroid-debug.apk
# About 24 MB (debug). The release APK is about 9 MB.
```

Reproducible build (critical for F-Droid). Build twice and compare:

```bash
./gradlew clean assembleFdroidRelease && sha256sum app/build/outputs/apk/fdroid/release/*.apk > /tmp/build1.sha
./gradlew clean assembleFdroidRelease && sha256sum app/build/outputs/apk/fdroid/release/*.apk > /tmp/build2.sha
diff /tmp/build1.sha /tmp/build2.sha   # no difference
```

## Functional Checklist (Android and Web)

### Location and launch

#### Launch

- [ ] The app opens with no crash and shows a loading indicator
- [ ] It resolves to the weather screen, the permission request or the error screen
- [ ] Web: with no cached location, a loading spinner shows, then the browser asks for geolocation

#### Permission

- [ ] The permission request shows on first launch. Granting it fetches the weather
- [ ] Denying it does not close the app. A screen shows in the app language and, when different, the system (Android) or browser (web) language. Android: the permission screen has "Grant Permission" (after a permanent denial, "Open Settings", which opens the app settings) and "Choose a place". Web: the error screen has "Retry", "Choose a place" and "Open Settings"
- [ ] Without location access, a picked place is saved directly
- [ ] Android: a permission change in Settings makes the app adapt

#### Location acquisition and cache

- [ ] A cached location shows at once. A fresh position updates it in the background and does not block the UI (Web: only if the position moved more than 5 km)
- [ ] Android: the app waits for a fresh fix for up to 10 seconds (standard build) or 30 seconds (F-Droid build, GPS, network or passive provider). Then it uses the newest cached fix
- [ ] Android: when the fix is more than 30 minutes old, or the fresh fix fails and a cached fix is used, the header shows "Using last known location · time" under the place. Web: it shows when the fresh position fails and the cached position is used. A fresh fix removes it. It does not show for a saved place or a preview. (Web test: block location after a first visit. TV: the home screen shows it under the place name)

### Saved places and search

- [ ] The header shows the city name, and the region and country below it
- [ ] The search icon opens the search. You can search by city, postal code, decimal coordinates or Plus Code. Web: also DMS coordinates and map links
- [ ] A picked result shows as a preview for 12 hours. It is not saved
- [ ] The empty heart shows only for a preview. It saves the place. The full heart removes a saved place
- [ ] Holding the name of a saved place opens the rename dialog (Save, Cancel, Reset)
- [ ] The pin icon (shown for a preview or a saved place) goes back to the current location
- [ ] When there is at least one favorite, a tap on the place name, or on the arrow before it, opens the list of places: the current location first, then the favorites nearest first, with their distance. The pencil renames a favorite
- [ ] The grid icon opens the location details: the place, DMS coordinates and Plus Code. A tap on a line opens a map (web: OpenStreetMap). Holding a line copies it
- [ ] The Latin-letters icon shows for place names in another script, and switches the name
- [ ] For a place in another time zone, a chip shows its local time
- [ ] Changing the place scrolls the content back to the top
- [ ] Android: sharing a `geo:` link, a map link (Google, OpenStreetMap, Apple) or coordinates as text to the app opens that place as a preview
- [ ] Web: opening `/?q=-18.8430,49.1535` (or a map link in `q`) opens that place as a preview
- [ ] A very long place name is cut or wrapped, not broken

### Layout and cards

- [ ] All cards sit in one column that scrolls up and down. All cards are always open (no accordion, no collapse control)
- [ ] Card order: alert banner (when alerts exist), hero card, hourly forecast, 10-day forecast, Current Conditions, Sky & Air, Sea (when the place has sea data), Activities
- [ ] The header stays at the top. After 3 seconds without a scroll, the header folds to one line and the footer goes out of view. A scroll opens the header and shows the footer again. With a screen reader on, both stay open

#### Hero card

- [ ] Meteocons icon (day or night) and the condition text
- [ ] Temperature in °C with 1 decimal (°F as a whole number), with the second unit below it, and the low and high
- [ ] A line under the condition text shows the rain or snow outlook when rain or snow is expected
- [ ] US AQI and EU AQI show in the side column only when air quality is not Good. The UV index shows there when it is Moderate or higher
- [ ] 4 hour tiles show the hours +0, +4, +8 and +12
- [ ] Nowcast: "Minutely Nowcast" shows in the Hourly Forecast card only when precipitation is expected in the next 2 hours (Open-Meteo source). Android: TalkBack reads the chart as a sentence with the peak amount in both units

#### Hourly Forecast

- [ ] Tabs: Conditions, Heat index and Wind chill (only when an hour has them), Precipitation, Wind, Pressure, Humidity, UV Index, Air Quality (only when air quality data exists)
- [ ] Each tab shows a horizontal row of hourly cards, with an overview chart below it. The row scrolls smoothly

#### 10-Day Forecast

- [ ] The same tabs. A row of 10 daily cards (day, date, condition, low and high), with an overview chart below it
- [ ] The block on top lists the changes since yesterday's forecast, when there are some
- [ ] The temperature chart shows the normal highs and lows as dotted lines

#### Chart view

- [ ] The chart button in the hourly card opens the hourly mode at the current hour. The one in the 10-day card opens the daily mode
- [ ] The mode name at the top ("Chart view · Hourly") opens a list with Hourly and Daily, which changes the mode
- [ ] The panels scroll together. In Hourly mode, a tap moves the hour to the selection line. In Daily mode, the days fit the width and a tap selects a day. The card at the top shows the values in both units
- [ ] Back closes the chart view

#### Current conditions and Sky & Air

- [ ] Tiles for temperature, precipitation, wind and gust, pressure, humidity, dew point, sun, moon, declination, air quality, UV index, cloud cover and visibility. A place with no gust data shows `--`
- [ ] The air quality tile opens the detailed pollutant and pollen breakdown (pollen tier badges)
- [ ] The UV tile shows the severity tier
- [ ] Sea: a coastal place shows waves, swell, sea temperature and the next high and low tides. An inland place shows no Sea card
- [ ] Activities: the card shows the activity indices

#### Alert banner

- [ ] The banner shows when there are alerts, and expands on tap
- [ ] In Advanced Mode, the app lists the alert sources that failed

### Dual units

- [ ] Every value shows both units. Metric first: temperature °C and °F, wind m/s and mph, pressure hPa and inHg, precipitation mm and in, visibility km and mi
- [ ] A tap on any dual value (temperature, feels-like, min/max, wind, pressure, dew point, visibility) swaps primary and secondary for all values
- [ ] The choice stays after a reload or restart. Android: also after a rotation

### Share

- [ ] The hero card and each card has a share button
- [ ] It makes a PNG with the place, the card, and a footer with the app name, version and web address (`https://maripana.njarasoa.org`)
- [ ] Android: the share menu opens (WhatsApp, email and so on). The image has the date and time in its EXIF data, and no location
- [ ] Web: when the browser can share files, the Web Share sheet opens. If not, the PNG downloads as `maripanatokana-weather.png`

### Help and About

- [ ] The "Help" link in the footer opens the Help page (sections with questions and answers). Back returns to the weather screen
- [ ] The "About" link opens the About page: app name, version, license, the Help and Licenses links, the "Source code" and "On the web" links, the badges and the device information. The Licenses page has the data source credits. The Help link opens the Help page. Back returns
- [ ] The F-Droid, Obtainium and GitHub badges show. F-Droid and Obtainium open their QR code. GitHub opens the releases page
- [ ] Web: the F-Droid and Obtainium badges show on all devices, also on iPhone and iPad. The GitHub badge shows only on Android. When the app is not opened from the Home Screen, the "Add to Home screen" badge shows: it opens the browser's install prompt, or a panel with the steps
- [ ] TV About: the F-Droid and Obtainium cards show their badges, the source code and web cards show none. OK opens the QR code without a badge

### Languages (8)

First start: the app uses the first device language (Android) or browser language (web) that it has, else English. On web, clear the site data first. Android: after an update, the app keeps the language of the earlier version.

The flag at the right end of the footer cycles through the languages in this order: Malagasy, Arabic, English, Spanish, French, Hindi, Nepali, Chinese. Holding it opens a list.

| Language | Verify |
|----------|--------|
| Malagasy (mg) | Comma decimal separator. The font renders correctly |
| Arabic (ar) | RTL layout on all screens, Arabic digits (٠١٢٣٤٥٦٧٨٩), icons placed for RTL |
| English (en) | LTR, standard digits |
| Spanish (es) | Comma decimal separator, accents show correctly |
| French (fr) | Comma decimal separator, accents show correctly |
| Hindi (hi) | Devanagari script and digits (०१२३४५६७८९) |
| Nepali (ne) | Devanagari script and digits |
| Chinese (zh) | Standard digits, no text overflow |

For each language:
- [ ] All labels, weather descriptions, day and month names, cardinal directions and UV severity labels are in that language, and no raw key shows
- [ ] The decimal separator and digits are right for the language
- [ ] The language stays after a restart or reload
- [ ] Web, Arabic: `<html dir="rtl">` is set. The footer stays LTR. Another language restores `dir="ltr"`

### Fonts (23 pairings)

The font button at the left end of the footer shows the font name.
- [ ] A tap cycles through the 23 pairings. Holding it opens a list
- [ ] The display font (place name, card values) and the body font (labels, text) both change. All fonts render clearly
- [ ] Index 0 is the system default. The choice stays after a restart or reload
- [ ] Web: the fonts load from the app itself (`/fonts/*.css`), with no request to `fonts.googleapis.com`. Pairings 16 to 20 and 22 use tabular numbers (`"tnum"`)

The list is in `app/src/main/java/orinasa/njarasoa/maripanatokana/ui/theme/AppFonts.kt` (Android) and `web/src/lib/fonts.ts` (web).

### Refresh and offline

- [ ] Pull to refresh: drag down from the top (web: past about 80 px). An indicator shows. On release, fresh weather loads and a spinner shows during the fetch
- [ ] Tap to refresh: a tap on the update time under the place name refreshes the weather
- [ ] Auto-refresh: when the app resumes (web: when you return to the tab) with data older than 30 minutes, it refreshes by itself and the "Updated:" time changes. (Web: you can lower `STALE_MS` in `src/lib/stores/weather.ts` to test)

#### Offline or network error

- [ ] With no connection and no saved forecast, an error screen shows with a retry button that retries the fetch
- [ ] With a saved forecast, the last forecast shows with the line "Couldn't refresh · data from {time}"
- [ ] When the connection returns, a refresh recovers

### Settings and Advanced Mode

The gear icon at the top right opens Settings. It shows when the header is open, not when the header is folded.

- [ ] With Advanced Mode off, Settings shows the Advanced mode switch, its description and the About row
- [ ] Activation: turning "Advanced mode" on shows the Weather source, Alerts and Location / Geocoding sections (web: an information line on geocoding). It stays on after a restart or reload
- [ ] Deactivation: turning it off hides the sections, clears a place preview and goes back to the current location. Clearing app data (web: site data) resets it
- [ ] Search and place previews do not need Advanced Mode. A preview expires after 12 hours

#### Weather source

- [ ] Open-Meteo is the default and needs no key
- [ ] Pirate Weather shows an API key field. "Test" with a valid key shows success and the weather loads. An invalid key shows an error and the key is not saved
- [ ] The choice stays after you close and reopen Settings
- [ ] With Open-Meteo, the weather model list shows Automatic (default) and the models. A model with fewer days shows fewer days in the 10-day forecast

#### Alerts

- [ ] The master switch turns off all alert fetching
- [ ] Each of the 7 sources (NWS, GDACS, MeteoAlarm, JMA, ECCC, BOM, NHC) toggles alone. A disabled source shows no banner, even in a region it covers. The toggles stay after a restart
- [ ] Geocoding source (Android): Nominatim is the default on the F-Droid build, the system geocoder on the standard build. Both return search results. The choice stays

### Stability and accessibility

- [ ] No ANR, no crash, no UI freeze in any operation. No memory growth after repeated refreshes
- [ ] Fast repeated reloads, unit toggles, language cycles and font cycles cause no duplicate API call, wrong value, missing translation or layout break
- [ ] Android: landscape works, data stays on rotation, and no element is cut off
- [ ] Text is readable at normal zoom with enough contrast. Android: touch targets are at least 48 dp
- [ ] Targets: Android cold start under 3 seconds, warm start under 1 second, weather call under 2 seconds, total refresh under 5 seconds, initial memory under 100 MB

## Android Only

### Widgets

Test both widgets, if configured.
- [ ] 4x1 compact: shows the current temperature and the place name. Tapping it opens the app. Tapping the time refreshes it
- [ ] 4x2 detailed: shows the current conditions and a 3-day forecast. Tapping it opens the app
- [ ] When alerts are active, a badge on both widgets shows their number
- [ ] Both widgets update by themselves

### Android TV

Install the same APK on an Android TV device or emulator. Use the remote (D-pad) only. The TV has no weather source choice and no Advanced Mode. The screens are described in [DESIGN.md](DESIGN.md#86-android-tv).
- [ ] The app shows in the TV launcher and opens the TV home screen
- [ ] The card with focus has a white border. OK opens it. Back returns to the card that had focus
- [ ] OK on an hour or a day opens the hourly or daily chart. Left and right move the selection
- [ ] Details, air quality, alerts, places and settings (units, language, Help) open and work
- [ ] A change of units, language or saved places stays after a restart
- [ ] When you select the app as the screensaver in the system settings, it shows the time and the weather

### Device matrix

| Device | API | Purpose |
|--------|-----|---------|
| Emulator | 24 | Minimum support |
| Emulator | 30 and up | Modern Android |
| Physical phone | 24 and up | Real performance |
| Tablet (optional) | 24 and up | Wide layout |
| Android TV (emulator or device) | 24 and up | TV screens with the remote |

### Logcat

The app logs only warnings, and only in debug builds.

```bash
adb logcat -c
adb logcat | grep "NativeLocation\|PlayLocation\|WeatherRepo\|OpenMeteo\|WeatherCache\|CountryResolver"
```

- `PlayLocation` must not appear in the F-Droid build. `NativeLocation` (F-Droid) shows only when a location request fails.
- No exception stack trace may show during normal use.

## Web Only

### PWA and server

- [ ] The service worker registers (DevTools, Application, Service Workers)
- [ ] The manifest is detected (Application, Manifest). Chrome shows "Install app"
- [ ] The page has `apple-mobile-web-app-title` = maripànaTokana and the 180x180 `apple-touch-icon`
- [ ] The theme color `#0E0B3D` applies to the title bar
- [ ] `/svelte` gives a 301 redirect to `/` (`src/hooks.server.ts`)
- [ ] Network tab: JS and CSS files come compressed (Brotli or gzip). Versioned assets have `max-age=31536000`. A repeat visit reuses the cached assets

#### iOS install link

- [ ] On iPhone or iPad, in a browser tab, Help has an "Install" section with two steps (Share, then Add to Home Screen). The "Add to Home screen" badge in About opens a panel with the same steps and a Close button
- [ ] On other systems, Help has no "Install" section. In the app opened from the Home Screen, neither shows
- [ ] Without an iPhone, use an iPhone user agent and touch emulation in DevTools

### Offline (production build)

1. Load the app, allow geolocation, wait for the weather.
2. In DevTools, Application, Service Workers, check "Offline". Reload.
3. The app shell loads from the cache. The last weather shows, with its real age.
4. Uncheck "Offline". Pull to refresh or reload. Fresh data loads.

### Responsive layout

Test at 320 px (small phone), 375 px, 414 px (large phone) and 768 px (tablet portrait) in the DevTools device toolbar.
- [ ] The hero card scales with no overflow
- [ ] The hourly and 10-day card rows scroll horizontally
- [ ] The detail cards keep a 2-column grid
- [ ] The footer does not overlap the content
- [ ] The page body has no horizontal scroll

### Advanced Mode storage

- [ ] The setting is `advanced_mode_enabled` in `localStorage`. A preview time is `advanced_override_set_time`. The unit choice is also in `localStorage`

## Screenshots for the Stores

Use the default system settings for each language. Do not change the system font size, the text scaling or the developer options.

The store screenshots are 6 phone screenshots per language (`1.png` to `6.png`) and 3 TV screenshots. [SCREENSHOTS.md](SCREENSHOTS.md) has the capture steps and the content of each screenshot.

- Format: PNG or JPEG. Size: 320 to 3840 px per side. Aspect ratio: 4:3 to 16:9.
- Phone: `fastlane/metadata/android/{locale}/images/phoneScreenshots/`. TV: `fastlane/metadata/android/en-US/images/tvScreenshots/` (`1.png` to `3.png`).

## Test Report

After a test, record: the device (model and API level), the app version (version code), the date, the result (pass, pass with notes, fail), the count of passed functional, language (X/8), font (X/23) and UI checks, the issues found, and the startup time, location time and memory use.

## Troubleshooting

- **The app does not start**: check that the device has Android 7.0 (API 24) or newer and that the permissions are granted. Clear the app data and reinstall.
- **Location does not work**: check the location permission and that location services are on. Check that the device has a GPS or network location. Check logcat.
- **Crash**: get the stack trace from logcat. Report the device, the Android version and the steps to reproduce.
- **Wrong translation**: check the selected language. Check that the system language does not override it. Clear the app data and restart.

## After Testing

1. Check that all tests pass.
2. Capture the screenshots for all 8 languages.
3. Write down the issues you found.
4. Release as described in [FDROID.md](FDROID.md#releases).
