# maripànaTokana Web App

**maripànaTokana** (Malagasy for "a single thermometer") is a weather app. This folder holds its web version, built with SvelteKit. It has the same features as the [Android app](../README.md), except the widgets, the TV screens and the geocoder choice. It always shows metric and imperial units side by side, and it has 8 languages and 23 font choices.

A hosted copy is at **[maripana.njarasoa.org](https://maripana.njarasoa.org)**.

## Features

The web app has the features in the [main README](../README.md#features). Only the web version has these:

- An "Add to Home screen" badge on the About page, when the app is not open from the Home Screen. In Chromium browsers it opens the browser's install dialog. In other browsers it shows the steps.
- On iPhone and iPad, an Install part on the Help page. iOS browsers never offer to install a web app, so it shows the two steps (Share, then Add to Home Screen) when the app is not open from the Home Screen.
- Shared places come in as URL parameters (`text`, `url`, `q`, `loc` or `title`). The app reads the first one that is not empty. The manifest `share_target` sends `title`, `text` and `url`, so on Android you can share a map link to the installed web app.
- The last forecast stays in `localStorage`, and the service worker keeps the last API responses. Offline, the app shows them with their real age.
- If the browser cannot share files, a shared card is downloaded as a PNG.
- The fonts are served by the app itself, from `static/fonts`.

The widgets, the TV screens and the choice of geocoder are Android only.

## Build and Run

```bash
npm install          # Install dependencies
npm run dev          # Dev server at localhost:5173
npm run build        # Production build: a Node.js server in build/
npm run preview      # Preview the production build
npm run check        # Type-check with svelte-check
npm test             # Unit tests (Vitest)
```

The build makes a Node.js server (adapter-node). The dependency versions are in `package.json`. Run the server with:

```bash
node build/index.js            # Port 3000
PORT=8080 node build/index.js  # Another port
```

The app reads no environment variables of its own at run time. adapter-node reads `PORT`, `HOST` and some others, for example `ORIGIN`.

CI runs `npm ci`, `npm run check`, `npm test` and `npm run build` on each push to `main` and on each pull request.

## Deployment (Docker)

The Dockerfile has two stages, both on `node:24-alpine`: one builds the app and one runs it. The build context is the repository root, because the build copies `shared/i18n/locales/` into the image in place of the `src/lib/i18n/locales` symlink. Run `docker compose` from the `web/` folder:

```bash
docker compose up -d --build             # Port 3080 (default)
PORT=8080 docker compose up -d --build   # Another port
```

The container `maripanaTokana.web` serves port 3000, mapped to host port `$PORT` (default 3080). It runs as the user `node`, with a health check.

```
Dockerfile          # Two stages: build, then serve (node:24-alpine)
docker-compose.yml  # Container and port
../.dockerignore    # Sends only web/ and shared/i18n/ to the build
```

### Alert proxy routes

Four alert sources do not send `Access-Control-Allow-Origin` headers, so the browser cannot call them. SvelteKit server routes call them instead:

| Route | Upstream |
|---|---|
| `/api/alerts/meteoalarm?country=XX` | feeds.meteoalarm.org |
| `/api/alerts/bom` | api.weather.bom.gov.au |
| `/api/alerts/nhc` | www.nhc.noaa.gov |
| `/api/alerts/eccc?bbox=...` | api.weather.gc.ca |

The server keeps each response for 5 minutes (`src/lib/server/proxy.ts`) and sends it with `Cache-Control: public, max-age=300`. If the upstream fails, the route returns status 502.

NWS, GDACS and JMA send CORS headers, so the browser calls them directly.

### Security

- `vite.config.ts` sets a Content Security Policy. The browser blocks what it does not allow and reports it to `/api/csp-report`.
- `src/hooks.server.ts` sets `X-Content-Type-Options`, `Referrer-Policy`, `Permissions-Policy` (location for this site only) and `X-Frame-Options: DENY`. It does not show server error details.

### Service worker

`src/service-worker/index.ts` caches nothing at install. It caches at run time:
- Open-Meteo forecast and air-quality calls and Nominatim calls: network first, then the cache. Each cached response has its cache time, so the app can show the real age of the data.
- Pages and the app's own files: network first, then the cache.

It does not cache the geocoding search, Pirate Weather or alert calls.

## Structure

```
web/
├── src/
│   ├── lib/
│   │   ├── actions/          # Svelte actions (dragScroll, longPress)
│   │   ├── api/              # Open-Meteo (forecast, air quality, marine, archive) and Pirate Weather clients, geocoding, mapper, WMO codes
│   │   │   └── alerts/       # The 7 alert sources, index.ts (combines them) and shared.ts
│   │   ├── components/       # Svelte UI components
│   │   ├── domain/           # Value classes (Temperature, Pressure, ...), air quality, UV, activity indices
│   │   ├── i18n/             # Locale settings, localizeDigits(); locales/ links to shared/i18n/locales
│   │   ├── server/           # Server-only code for the alert proxy routes (proxy, cache)
│   │   ├── stores/           # Weather, preferences, location, saved places, Advanced Mode, offline snapshot
│   │   ├── utils/            # Date and chart path helpers
│   │   ├── credits.ts        # Credits on the About page
│   │   ├── deviceInfo.ts     # Device information on the About page
│   │   ├── fonts.ts          # The 23 font choices and their CSS files
│   │   ├── installHint.ts    # iOS Install link: when to show it
│   │   └── share.ts          # html2canvas capture, Web Share API or download
│   ├── routes/               # +page.svelte, +layout.svelte, +error.svelte
│   │   └── api/              # alerts/{meteoalarm,bom,nhc,eccc} proxies, csp-report
│   ├── hooks.server.ts       # Security headers
│   ├── service-worker/       # Service worker and its tsconfig
│   └── app.html
├── static/                   # PWA manifest, icons, background, fonts
├── vite.config.ts            # SvelteKit (adapter-node, CSP), Vite and Vitest config
└── package.json
```

Unit tests are next to the code, as `*.test.ts` files.

## Internationalization

The texts are in `shared/i18n/locales/*.json`, which both platforms use. `src/lib/i18n/locales` is a symlink to that folder. When the web app loads a language, it adds the keys under `web_only` and drops the keys under `android_only` (`flattenForWeb` in `src/lib/i18n/index.ts`). After a change, run `node scripts/check_i18n_parity.js` from the repository root.

| Language | Tag | Digits | Decimal separator |
|----------|-----|---------------|-------------|
| Malagasy | mg | — | `,` |
| Arabic | ar | Eastern Arabic (٠١٢٣٤٥٦٧٨٩) | `٫` |
| English | en | — | `.` |
| Spanish | es | — | `,` |
| French | fr | — | `,` |
| Hindi | hi | Devanagari (०१२३४५६७८९) | `.` |
| Nepali | ne | Devanagari (०१२३४५६७८९) | `.` |
| Chinese | zh | — | `.` |

All number formatting uses ASCII digits. `localizeDigits()` changes them to native digits for display, as the Android app does.

## Font pairings

| # | Name | Display Font | Body Font |
|---|------|-------------|-----------|
| 0 | Default | system-ui | system-ui |
| 1 | Orbitron + Outfit | Orbitron | Outfit |
| 2 | Rajdhani + Inter | Rajdhani | Inter |
| 3 | Oxanium + Nunito | Oxanium | Nunito |
| 4 | Space Grotesk + DM Sans | Space Grotesk | DM Sans |
| 5 | Sora + Source Sans | Sora | Source Sans 3 |
| 6 | Manrope + Rubik | Manrope | Rubik |
| 7 | Josefin Sans + Lato | Josefin Sans | Lato |
| 8 | Cormorant + Fira Sans | Cormorant Garamond | Fira Sans |
| 9 | Playfair + Work Sans | Playfair Display | Work Sans |
| 10 | Quicksand + Nunito Sans | Quicksand | Nunito Sans |
| 11 | Comfortaa + Karla | Comfortaa | Karla |
| 12 | Baloo 2 + Poppins | Baloo 2 | Poppins |
| 13 | Exo 2 + Barlow | Exo 2 | Barlow |
| 14 | Michroma + Saira | Michroma | Saira |
| 15 | Jost + Atkinson | Jost | Atkinson Hyperlegible |
| 16 | Roboto + Fira Code | system-ui | Fira Code |
| 17 | Montserrat + Open Sans | Montserrat | Open Sans |
| 18 | Space Grotesk + Space Mono | Space Grotesk | Space Mono |
| 19 | Plus Jakarta Sans + Inter | Plus Jakarta Sans | Inter |
| 20 | Archivo + Archivo Narrow | Archivo | Archivo Narrow |
| 21 | Roboto + Lora | system-ui | Lora |
| 22 | Allo | Allo | Allo |

Pairings 16 to 20 and 22 use tabular numbers (`font-feature-settings: "tnum"`) in the body font.

## Documentation

- [docs/DESIGN.md](../docs/DESIGN.md): the design of the Android and web apps.
- [docs/TESTING.md](../docs/TESTING.md): how to test the Android and web apps.

## License

AGPL-3.0-or-later. (c) Orinasa Njarasoa. See [LICENSE](../LICENSE). If you run a changed copy of the web app as a service, give its users the source code of your copy (the About page links to the source). Versions up to and including 1.5.24 were released under the MIT License. Versions 1.5.25 to 1.7.20261116171218 were released under GPL-3.0-or-later.
