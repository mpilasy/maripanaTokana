# maripànaTokana

**maripànaTokana** (Malagasy for "a single thermometer") is a weather app for Android phones and Android TV, with a [web version](./web) that has the same features. You can use the web version at **[maripana.njarasoa.org](https://maripana.njarasoa.org)** without installing anything. Every value shows in metric and imperial units side by side.

<p align="center">
  <img src="fastlane/metadata/android/mg/images/phoneScreenshots/1.png" width="24%" alt="Main card, in Malagasy">
  <img src="fastlane/metadata/android/ne/images/phoneScreenshots/3.png" width="24%" alt="Chart view, in Nepali">
  <img src="fastlane/metadata/android/es/images/phoneScreenshots/5.png" width="24%" alt="Sky and air, in Spanish">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6.png" width="24%" alt="Sea and activities, in English">
</p>
<p align="center">
  <img src="fastlane/metadata/android/en-US/images/tvScreenshots/1.png" width="49%" alt="Android TV home screen">
  <img src="fastlane/metadata/android/en-US/images/tvScreenshots/2.png" width="49%" alt="Android TV chart">
</p>

## Features

The phone app and the web app have the same features. Only the widgets and the choice of geocoder are Android only.

### Weather

The main card shows the condition, the temperature, today's low and high, and the next 12 hours in 4 tiles. It also tells you when rain or snow starts or stops, when today is much warmer or colder than normal, and when the UV index or the air quality needs attention.

Below it, all cards stay open in one scrolling column:

- The hourly forecast (24 hours) and the 10-day forecast. Both have tabs for conditions, heat index and wind chill, precipitation, wind, pressure, humidity, UV and air quality, each with a chart. Each card remembers its last tab. The 10-day forecast also shows what changed since yesterday's forecast, and the normal highs and lows. The chart button on each of the two cards opens the chart view, with up to 240 hours, or the 10 days, in stacked panels that scroll together.
- A rain and snow nowcast for the next 2 hours, at the top of the hourly card, when rain or snow is expected (Open-Meteo only).
- Current conditions: the temperature with the heat index or wind chill, precipitation, wind and gusts, pressure with its 3-hour trend, humidity and dew point.
- Sky & Air: the sun (with daylight change vs yesterday and civil twilight) and the moon, the sun's declination, air quality with each pollutant (and pollen in Europe), UV, cloud cover and visibility.
- Sea: waves, swell, sea temperature and tides, where the place has sea data. The values are estimates, not for navigation.
- Activities: ratings for running, drying laundry, sun protection, skin comfort, car washing, driving and stargazing.

Weather alerts come from 7 official sources: NWS (US), NHC (hurricanes), MeteoAlarm (Europe), JMA (Japan), ECCC (Canada), BOM (Australia) and GDACS (global, only where no regional source covers the place).

The weather data comes from [Open-Meteo](https://open-meteo.com), with no key, or from [Pirate Weather](https://pirateweather.net) with your own API key. The app keeps the last forecast and shows it when you are offline.

### Places

Search by city, postal code, coordinates or Plus Code. The web app also accepts a map link in the search box. A place that you search for shows for 12 hours, then the app goes back to your location. Tap the heart to save it. When you have saved places, tap the place name to open the list of places: your location first, then the saved places, nearest first, each with its cached temperature, weather icon and age (minutes, or hours and minutes) when less than 4 hours old. When the list opens, the places whose weather is 2 hours old or missing load again. The pin goes back to your location. Hold the name of a saved place to rename it. You can also share a map link or coordinates to the app.

For a place in another time zone, the header shows its local time. When the app uses an old location, the header says so. On Android, this is a location fix more than 30 minutes old. The grid icon shows the coordinates and the Plus Code: tap one to open a map, or hold it to copy it.

### Display

- Tap a value to put the other unit first.
- 8 languages: Malagasy, Arabic, English, Spanish, French, Hindi, Nepali and Chinese. Arabic, Hindi and Nepali use their own digits, and Arabic reads right to left. Tap the flag in the footer to change the language, or hold it for a list. On the first start, the app uses the language of the device or browser when it has it, else English.
- 23 font choices. Tap the font name in the footer to change, or hold it for a list.
- Share a card as an image. The image file has no GPS data.
- Pull down, or tap the update time, to refresh. The app also refreshes when you come back to it and the data is more than 30 minutes old.
- Help, About and Licenses pages. About has QR codes, so you can give the app to another person.
- Settings lets you choose a 12-hour or 24-hour clock (or follow the system). Advanced mode adds the choice of weather source, Open-Meteo model, alert sources and (on Android) geocoder.

On Android, two home-screen widgets (4x1 and 4x2) refresh every 30 minutes. In the web app, the About page has an "Add to Home screen" badge. On iPhone and iPad, the Help page also shows how to add the app to the Home Screen.

### Android TV

The same APK runs on Android TV, with screens made for the remote: the current weather, the hourly and 10-day forecasts, hourly and daily charts, alerts, air quality, details, places and settings. A screensaver shows the time and the weather. The TV has no weather source choice and no Advanced mode.

## Get the App

[<img src="https://fdroid.gitlab.io/artwork/badge/get-it-on.png"
     alt="Get it on F-Droid"
     height="80">](https://f-droid.org/packages/orinasa.njarasoa.maripanatokana/)

F-Droid builds each release itself, so a new version can take some days to appear there.

[<img src="https://raw.githubusercontent.com/ImranR98/Obtainium/main/assets/graphics/badge_obtainium.png"
     alt="Get it on Obtainium"
     height="80">](https://apps.obtainium.imranr.dev/redirect?r=obtainium%3A%2F%2Fapp%2F%257B%2522id%2522%253A%2522orinasa.njarasoa.maripanatokana%2522%252C%2522url%2522%253A%2522https%253A%252F%252Fgithub.com%252Fmpilasy%252FmaripanaTokana%2522%252C%2522author%2522%253A%2522mpilasy%2522%252C%2522name%2522%253A%2522marip%25C3%25A0naTokana%2522%252C%2522additionalSettings%2522%253A%2522%257B%255C%2522apkFilterRegEx%255C%2522%253A%255C%2522%255EmaripanaTokana-v.*%255C%255C%255C%255C.apk%2524%255C%2522%257D%2522%257D)

Obtainium installs each release from GitHub as soon as it is out.

For the web version, open [maripana.njarasoa.org](https://maripana.njarasoa.org) in any browser. You can add it to the home screen.

Each [GitHub release](https://github.com/mpilasy/maripanaTokana/releases) has two APKs. `maripanaTokana-vX.apk` is the one that F-Droid publishes: it uses the Android `LocationManager`, with no Google Play Services, and Nominatim for place names by default. `maripanaTokana-standard-vX.apk` uses Google Play Services for location and the system geocoder by default. In Advanced mode, you can change the geocoder in both APKs. Both have the same app ID and signing key, so a phone can have only one of them; install the other APK over it to change. The Obtainium badge picks the F-Droid APK. To get the Standard APK, change the APK filter in the app's settings in Obtainium.

The Android app needs Android 7.0 or later. It does not support Wear OS or Android Auto.

## Build and Run

You need JDK 21. The app uses Gradle 9.8.2 through the wrapper.

```bash
# F-Droid flavor (no Google Play Services)
./gradlew assembleFdroidDebug
./gradlew assembleFdroidRelease

# Standard flavor (with Google Play Services)
./gradlew assembleStandardDebug
./gradlew assembleStandardRelease

# Unit tests
./gradlew testFdroidDebugUnitTest testStandardDebugUnitTest
```

Release builds are signed only when `keystore.properties` exists or the `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` environment variables are set. Otherwise the release APK is unsigned.

To build and run the web app, see [web/README.md](web/README.md).

For the F-Droid build rules, see [docs/FDROID.md](docs/FDROID.md). For the release process, see [docs/RELEASES.md](docs/RELEASES.md).

## Translations

All texts for both platforms are in `shared/i18n/locales/{ar,en,es,fr,hi,mg,ne,zh}.json`. Keys under `android_only` or `web_only` are used by one platform only. After a change:

```bash
node shared/i18n/generate-android-strings.js   # writes app/src/main/res/values*/strings.xml
node scripts/check_i18n_parity.js              # every language must have the same keys
```

Do not edit the Android `strings.xml` files directly.

## Project Structure

```
app/            Android app (Kotlin, Jetpack Compose)
web/            Web app (SvelteKit), see web/README.md
shared/i18n/    Texts for both platforms
metadata/       Local copy of the F-Droid metadata
fastlane/       Store texts, changelogs and screenshots for 8 languages
scripts/        Build, release, test and screenshot scripts
docs/           Design, F-Droid, testing and screenshot guides
```

The packages and the architecture are in [docs/DESIGN.md](docs/DESIGN.md). The dependency versions are in `gradle/libs.versions.toml` and `web/package.json`.

## Permissions

- `INTERNET`: get the weather data, air quality, place names and alerts.
- `ACCESS_FINE_LOCATION`: precise location.
- `ACCESS_COARSE_LOCATION`: approximate location, if you do not allow precise location.

The app asks for location access at run time. The permission screen shows the app language and, when it is different, the system language. Without location access, you can still search for places and save them.

WorkManager adds the permissions it needs to refresh the widgets: `WAKE_LOCK`, `ACCESS_NETWORK_STATE`, `RECEIVE_BOOT_COMPLETED` and `FOREGROUND_SERVICE`.

## Documentation

- [CHANGELOG.md](CHANGELOG.md): the changes in each version.
- [CONTRIBUTING.md](CONTRIBUTING.md): how to contribute.
- [CODE_OF_CONDUCT.md](.github/CODE_OF_CONDUCT.md): the rules of behavior in the project.
- [SECURITY.md](.github/SECURITY.md): how to report a security problem.
- [docs/DESIGN.md](docs/DESIGN.md): the design of the Android and web apps.
- [docs/FDROID.md](docs/FDROID.md): F-Droid build rules and metadata.
- [docs/RELEASES.md](docs/RELEASES.md): version names, release steps, betas and release workflow.
- [docs/TESTING.md](docs/TESTING.md): how to test the Android and web apps.
- [docs/SCREENSHOTS.md](docs/SCREENSHOTS.md): how to take the store screenshots.
- [web/README.md](web/README.md): how to build and run the web app.

## License

(c) Orinasa Njarasoa

This program is free software: you can redistribute it and/or modify it under the terms of the GNU Affero General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version. See [LICENSE](LICENSE).

If you run a changed copy of the web app as a service, the AGPL tells you to give its users the source code of your copy.

Versions up to and including 1.5.24 were released under the MIT License. Versions 1.5.25 to 1.7.20261116171218 were released under the GNU GPL, version 3 or later.

### Additional permission for Google Play services

Additional permission under GNU AGPL version 3 section 7: if you modify this program, or any covered work, by linking or combining it with the Google Play services libraries (or a modified version of those libraries), containing parts covered by the terms of the Android Software Development Kit License Agreement, the licensors of this program grant you additional permission to convey the resulting work.

Only the Standard APK uses Google Play services. The F-Droid APK does not use it and does not need this permission.

### Third-party notices

The [REUSE.toml](REUSE.toml) file and the [LICENSES](LICENSES) folder give the copyright and license of each file. To contribute, see [CONTRIBUTING.md](CONTRIBUTING.md).

The weather icons are [Meteocons](https://github.com/basmilius/weather-icons) by Bas Milius (MIT). Some interface icons are Material Design icons by Google (Apache 2.0), and the web refresh and share icons are [Feather](https://feathericons.com) icons (MIT). The moon formulas follow [SunCalc](https://github.com/mourner/suncalc) by Volodymyr Agafonkin (BSD 2-Clause). The fonts are under the SIL Open Font License 1.1.

The About page of the app shows all the license texts. In the repository, they are in `app/src/main/res/raw/`, `web/static/icons/weather/`, `web/static/fonts/` and `web/static/licenses/third-party.txt`.
