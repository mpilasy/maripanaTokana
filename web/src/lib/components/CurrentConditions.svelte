<!-- SPDX-FileCopyrightText: Orinasa Njarasoa -->
<!-- SPDX-License-Identifier: AGPL-3.0-or-later -->
<script lang="ts">
	import { heatIndex, windChill } from '#lib/domain/thermalIndices.js';
	import { HEAT_COLOR, CHILL_COLOR } from '#lib/utils/feltColors.js';
	import { equalRowTitles } from '#lib/utils/equalRowTitles.js';
	import WeatherIcon from './WeatherIcon.svelte';
	import { _, json } from 'svelte-i18n';
	import { isDaytime, type WeatherData } from '#lib/domain/weatherData.js';
	import { precipIconCode } from '#lib/domain/precipOutlook.js';
	import { getCardinalDirection, WindSpeed } from '#lib/domain/windSpeed.js';
	import { Pressure, PRESSURE_TREND_HOUR_INDEX, pressureTrend } from '#lib/domain/pressure.js';
	import { AQI_TIER_COLORS, aqiDialPosition, type AirQualityIndex } from '#lib/domain/airQuality.js';
	import { UV_TIER_COLORS, uvColorFor, uvDialPosition, type UvTier } from '#lib/domain/uv.js';
	import DetailCard from './DetailCard.svelte';
	import { formatDayMonth, formatTimeAtLocation } from '#lib/utils/date.js';
	import { localeIndex } from '#lib/stores/preferences.js';
	import { SUPPORTED_LOCALES } from '#lib/i18n/index.js';
	import Gauge from './Gauge.svelte';
	import SunArc from './SunArc.svelte';
	import SkyArc from './SkyArc.svelte';
	import MoonPhaseIcon from './MoonPhaseIcon.svelte';
	import DialValue from './DialValue.svelte';
	import DialEnds from './DialEnds.svelte';
	import CompassDial from './CompassDial.svelte';
	import LabeledValue from './LabeledValue.svelte';
	import AqiTierBadge from './AqiTierBadge.svelte';
	import { civilTwilight, daylightDeltaSeconds, moonArcProgress, moonIllumination, moonPhaseIndex, moonPosition, moonTimes, nextMoonPhase, polarPeriod, sunPosition } from '#lib/domain/moon.js';
	import { moonLitPath } from '#lib/utils/moonPath.js';
	import { daysUntil, declination, MAX_DECLINATION, noonOffset, noonRange, seasonNameIndex, seasonsAround } from '#lib/domain/seasons.js';

	interface Props {
		data: WeatherData;
		metricPrimary: boolean;
		loc: (s: string) => string;
		onToggleUnits: () => void;
		onOpenAirQuality: () => void;
		/** 'now': temperature, rain, wind, pressure, humidity; 'sky': sun, moon, air quality, UV, cloud cover, visibility. */
		part: 'now' | 'sky';
	}

	let { data, metricPrimary, loc, onToggleUnits, onOpenAirQuality, part }: Props = $props();

	const UV_TIERS: UvTier[] = ['low', 'moderate', 'high', 'veryHigh', 'extreme'];
	const AQI_TIERS = ['good', 'moderate', 'unhealthy', 'very_unhealthy', 'hazardous'];
	// Gauge scales: sea-level pressure rarely leaves 960-1050 hPa; AQI tops out at "hazardous"
	const PRESSURE_MIN_HPA = 960;
	const PRESSURE_MAX_HPA = 1050;
	// Gusts rarely pass 30 m/s; visibility on a log scale from 100 m to 20 km
	const GUST_MAX_MS = 30;
	const VISIBILITY_MIN_M = 100;
	const VISIBILITY_MAX_M = 20_000;

	// Sunrise and sunset in the place's own time, like the hourly cards and its clock
	function formatTime(epochSec: number): string {
		return formatTimeAtLocation(epochSec * 1000, data.utcOffsetSeconds, SUPPORTED_LOCALES[$localeIndex].tag);
	}


	function getUvLabel(uv: number): string {
		const labels: string[] = $json('uv_labels') as string[];
		if (!Array.isArray(labels)) return '';
		if (uv < 3) return labels[0];
		if (uv < 6) return labels[1];
		if (uv < 8) return labels[2];
		if (uv < 11) return labels[3];
		return labels[4];
	}

	function visibilityDisplay(meters: number | null, metric: boolean): [string, string] {
		if (meters == null) return ['--', '--'];
		const km = (meters / 1000).toFixed(1);
		const mi = (meters / 1609.34).toFixed(2);
		return metric
			? [`${km} km`, `${mi} mi`]
			: [`${mi} mi`, `${km} km`];
	}

	let tempDual = $derived(data.temperature.displayDual(metricPrimary));
	// The heat index or the wind chill when one applies; the hero shows the plain "feels like"
	let heat = $derived(heatIndex(data.temperature, data.humidity));
	let felt = $derived(heat ?? windChill(data.temperature, data.windSpeed));
	let feltDual = $derived(felt?.displayDual(metricPrimary));
	let windDual = $derived(data.windSpeed.displayDual(metricPrimary));
	let gustDual = $derived(data.windGust?.displayDual(metricPrimary));
	let pressDual = $derived(data.pressure.displayDual(metricPrimary));
	let pressTrend = $derived(pressureTrend(data.pressure, data.hourlyForecast[PRESSURE_TREND_HOUR_INDEX]?.pressure));
	let pressTrendText = $derived(
		pressTrend === 'rising' ? `↗ ${$_('pressure_trend_rising')}`
		: pressTrend === 'steady' ? `→ ${$_('pressure_trend_steady')}`
		: pressTrend === 'falling' ? `↘ ${$_('pressure_trend_falling')}`
		: null
	);
	let dewDual = $derived(data.dewPoint.displayDual(metricPrimary));
	let visDual = $derived(visibilityDisplay(data.visibility, metricPrimary));
	let precipDual = $derived((data.snow ?? data.rain)?.displayDual(metricPrimary));
	// Rain and snow at once: the snow shows, and a line gives the rain
	let rainAlso = $derived(data.snow ? data.rain?.displayDual(metricPrimary) : undefined);
	let nowSec = $derived(Date.now() / 1000);

	/** The numbers of a dual reading ("960 hPa", "28.35 inHg") for one end of a dial's scale, localized, with no ".0" ("30", not "30.0"). */
	function dialEnd([primary, secondary]: [string, string]): [string, string] {
		const number = (text: string) => loc(splitUnit(text)[0].replace(/\.0$/, ''));
		return [number(primary), number(secondary)];
	}

	/** "2.9 m/s" -> ["2.9", "m/s"]: the number for the middle of a dial and its unit under it. */
	function splitUnit(text: string): [string, string] {
		const i = text.lastIndexOf(' ');
		return [text.slice(0, i), text.slice(i + 1)];
	}

	// Polar night (the sun stays down all day) or midnight sun (up all day): no rise or set, as for the moon
	let polarNight = $derived(data.sunset <= data.sunrise);
	let midnightSun = $derived(data.sunset - data.sunrise >= 86_400);
	let polar = $derived(polarNight || midnightSun);
	// Then the tile shows the first and last day of that period in place of the arc's times
	let period = $derived(polar ? polarPeriod(Date.now(), data.latitude, midnightSun) : null);
	// In a midnight sun, where the sun is now: it goes round the sky, so its direction changes all day
	let sunAzimuth = $derived(midnightSun ? Math.round(sunPosition(Date.now(), data.latitude, data.longitude).azimuth) % 360 : null);
	const dayMonth = (ms: number) => loc(formatDayMonth(ms, SUPPORTED_LOCALES[$localeIndex].tag, data.utcOffsetSeconds, $json('month_names') as string[] | undefined));
	// The length of the day (hours and minutes) in the middle of the sun's arc, or the polar night or midnight sun
	let daylight = $derived.by(() => {
		if (polarNight) return $_('polar_night');
		if (midnightSun) return $_('midnight_sun');
		return duration(data.sunset - data.sunrise);
	});

	/** A time of `seconds` in hours and minutes, on two lines. */
	function duration(seconds: number): string {
		const minutes = Math.floor(seconds / 60);
		const h = Math.floor(minutes / 60);
		const m = minutes % 60;
		return $_('daylight_duration', {
			values: {
				hours: $_(h === 1 ? 'daylight_hours_one' : 'daylight_hours_other', { values: { count: h } }),
				minutes: $_(m === 1 ? 'daylight_minutes_one' : 'daylight_minutes_other', { values: { count: m } }),
			},
		});
	}

	/** "Rises in 7 hours 49 minutes" until `riseMs`, on one line, with no zero part ("Rises in 31 minutes"). */
	function risesIn(riseMs: number): string {
		const seconds = Math.max(0, (riseMs - Date.now()) / 1000);
		const minutes = Math.floor(seconds / 60);
		const h = Math.floor(minutes / 60);
		const m = minutes % 60;
		const text = h === 0 ? $_(m === 1 ? 'daylight_minutes_one' : 'daylight_minutes_other', { values: { count: m } })
			: m === 0 ? $_(h === 1 ? 'daylight_hours_one' : 'daylight_hours_other', { values: { count: h } })
			: duration(seconds).replace(/\n/g, ' ');
		// Lower case: the duration is in the middle of a sentence (Malagasy "Hiposaka afaka adiny 7")
		return loc($_('rises_in', { values: { duration: text.charAt(0).toLowerCase() + text.slice(1) } }));
	}

	// The sun below the horizon (not in a polar night or midnight sun), and its next rise when the data has it
	let sunDown = $derived(!polar && (nowSec < data.sunrise || nowSec > data.sunset));
	let nextSunrise = $derived(
		!sunDown ? null : nowSec < data.sunrise ? data.sunrise * 1000 : (data.dailySunrise.find((ms) => ms > Date.now()) ?? null)
	);
	let solarNoonMs = $derived(Math.trunc(((data.sunrise + data.sunset) / 2) * 1000));
	let twilight = $derived(!polar ? civilTwilight(solarNoonMs, data.latitude, data.longitude) : null);
	let daylightDeltaText = $derived.by(() => {
		let text: string | null = null;
		if (!polar) {
			const delta = daylightDeltaSeconds(solarNoonMs, data.latitude, data.longitude);
			const absSec = Math.abs(delta);
			if (absSec >= 1) {
				let amount: string;
				if (absSec >= 60) {
					const m = Math.round(absSec / 60);
					amount = $_(m === 1 ? 'daylight_minutes_one' : 'daylight_minutes_other', { values: { count: m } });
				} else {
					amount = $_(absSec === 1 ? 'daylight_seconds_one' : 'daylight_seconds_other', { values: { count: absSec } });
				}
				text = loc($_(delta > 0 ? 'daylight_longer' : 'daylight_shorter', { values: { delta: amount } }));
			}
		}
		return text;
	});

	// The moon at the place now; today runs from its midnight
	let moon = $derived.by(() => {
		const now = Date.now();
		const offsetMs = data.utcOffsetSeconds * 1000;
		const dayStart = Math.floor((now + offsetMs) / 86_400_000) * 86_400_000 - offsetMs;
		const days = [-1, 0, 1].map((d) => moonTimes(dayStart + d * 86_400_000, data.latitude, data.longitude));
		const illumination = moonIllumination(now);
		const position = moonPosition(now, data.latitude, data.longitude);
		// The next moonrise in the three days, for the moon below the horizon
		const nextRise = days.map((d) => d.rise).find((t): t is number => t != null && t > now) ?? null;
		// The next new or full moon, whichever comes first, and its index in moon_phases
		const [newMoon, fullMoon] = [nextMoonPhase(now, 0), nextMoonPhase(now, 0.5)];
		const nextMoon = newMoon < fullMoon ? { time: newMoon, index: 0 } : { time: fullMoon, index: 4 };
		return { illumination, position, today: days[1], arcT: moonArcProgress(now, days), southern: data.latitude < 0, nextRise, nextMoon };
	});
	// Unicode left-to-right isolate and its end
	const LRI = String.fromCharCode(0x2066);
	const PDI = String.fromCharCode(0x2069);
	/** A latitude ("17° S"), isolated left to right, so the degrees and the letter keep their order in an Arabic sentence. */
	function latitudeText(lat: number): string {
		const directions = $json('cardinal_directions') as string[] | undefined;
		const r = Math.round(Math.abs(lat));
		return LRI + loc(r === 0 ? '0°' : `${r}° ${directions?.[lat > 0 ? 0 : 8] ?? ''}`) + PDI;
	}
	// The noon sun from overhead today ("62° S") and in a year; an offset to the south is positive, a latitude negative
	let noon = $derived.by(() => {
		// Today's solar noon is half way between sunrise and sunset
		const ms = polar ? Date.now() : ((data.sunrise + data.sunset) / 2) * 1000;
		const [min, max] = noonRange(data.latitude);
		return {
			value: latitudeText(-noonOffset(data.latitude, ms)),
			range: $_('noon_range', { values: { min: latitudeText(-min), max: latitudeText(-max) } }),
		};
	});
	// Where on Earth the sun is straight overhead now (the declination), and the next solstice or equinox: its name and
	// the days until it
	let season = $derived.by(() => {
		const now = Date.now();
		const { next } = seasonsAround(now);
		const days = daysUntil(now, next.time, data.utcOffsetSeconds);
		const dec = declination(now);
		return {
			declination: latitudeText(dec),
			// On the dial from 23° S to 23° N
			fraction: (dec + MAX_DECLINATION) / (2 * MAX_DECLINATION),
			name: ($json('season_events') as string[] | undefined)?.[seasonNameIndex(next.kind, data.latitude)] ?? '',
			days: days === 0 ? $_('season_today') : `${loc(String(days))} ${$_(days === 1 ? 'day_unit_one' : 'day_unit_other')}`,
			date: dayMonth(next.time),
		};
	});
	let moonAzimuth = $derived(Math.round(moon.position.azimuth) % 360);
	let moonDown = $derived(moon.position.altitude < 0);
</script>

<div class="conditions-grid" use:equalRowTitles>
	{#if part === 'now'}{@render nowTiles()}{:else}{@render skyTiles()}{/if}
</div>

<!-- Every card: the title, one graphic in the middle with the values in it, labels in the bottom row -->
{#snippet nowTiles()}
	{@render temperatureTile()}
	{@render precipitationTile()}
	{@render windTile()}
	{@render gustTile()}
	{@render pressureTile()}
	{@render humidityTile()}
{/snippet}

<!-- The temperature on a dial between today's low and high, and the heat index or the wind chill when one applies -->
{#snippet temperatureTile()}
	<DetailCard title={$_('detail_temperature')} value={loc(tempDual[0])} {onToggleUnits} footerSnippet={feltDual ? temperatureFooter : undefined}>
		{#snippet centerDialSnippet()}
			<!-- Where now is between today's low and high -->
			{@const low = data.tempMin.celsius}
			{@const high = data.tempMax.celsius}
			{@const lowDual = data.tempMin.displayDual(metricPrimary)}
			{@const highDual = data.tempMax.displayDual(metricPrimary)}
			<Gauge fraction={high > low ? (data.temperature.celsius - low) / (high - low) : 0.5} color="#FFB74D">
				<DialValue value={loc(tempDual[0])} secondary={loc(tempDual[1])} />
				<!-- The readings with their units: the middle of this dial has no unit row -->
				<DialEnds min={[loc(lowDual[0]), loc(lowDual[1])]} max={[loc(highDual[0]), loc(highDual[1])]} />
			</Gauge>
		{/snippet}
	</DetailCard>
{/snippet}

{#snippet temperatureFooter()}
	{#if feltDual}
		<LabeledValue label={$_(heat ? 'detail_heat_index' : 'detail_wind_chill')} value={loc(feltDual[0])} secondary={loc(feltDual[1])} centered ltr icon={heat ? { kind: 'heat', color: HEAT_COLOR } : { kind: 'cold', color: CHILL_COLOR }} />
	{/if}
{/snippet}

<!-- The rain or snow now, and the chance of precipitation in the next hour -->
{#snippet precipitationTile()}
	<DetailCard title={$_('detail_precipitation')} value={precipDual ? loc(precipDual[0]) : $_('no_precip')} onToggleUnits={precipDual ? onToggleUnits : undefined}>
		{#snippet centerDialSnippet()}
			<div class="precip-center">
				<WeatherIcon code={precipIconCode(data.weatherCode, data.rain != null, data.snow != null)} night={!isDaytime(nowSec, data.sunrise, data.sunset)} size={56} />
				{#if precipDual}
					<DialValue value={loc(precipDual[0])} secondary={loc(precipDual[1])} fill={false} />
				{:else}
					<DialValue value={$_('no_precip')} fill={false} />
				{/if}
			</div>
		{/snippet}
		{#snippet footerSnippet()}
			{#if rainAlso}
				<span class="precip-chance">{$_('precip_rain_also', { values: { value: loc(`${rainAlso[0]} · ${rainAlso[1]}`) } })}</span>
			{/if}
			<!-- The chance of precipitation in the next hour, as on the forecast cards -->
			<span class="precip-chance">
				{#if (data.hourlyForecast[0]?.precipProbability ?? 0) > 0}
					<svg viewBox="0 0 24 24" width="11" height="11" fill="currentColor" aria-hidden="true"><path d="M12 2c-5.33 4.55-8 8.48-8 11.8 0 4.98 3.8 8.2 8 8.2s8-3.22 8-8.2c0-3.32-2.67-7.25-8-11.8z"/></svg>{$_('precip_chance', { values: { value: loc(`${data.hourlyForecast[0].precipProbability}%`) } })}
				{/if}
			</span>
		{/snippet}
	</DetailCard>
{/snippet}

<!-- The wind speed on a compass that shows where it comes from -->
{#snippet windTile()}
	<DetailCard title={$_('detail_wind')} value={loc(windDual[0])} {onToggleUnits}>
		{#snippet centerDialSnippet()}
			{@const [n, u] = splitUnit(windDual[0])}
			{#if data.windDeg != null}
				<CompassDial degrees={data.windDeg}><DialValue value={loc(n)} unit={u} secondary={loc(windDual[1])} /></CompassDial>
			{:else}
				<div class="square"><DialValue value={loc(n)} unit={u} secondary={loc(windDual[1])} /></div>
			{/if}
		{/snippet}
		{#snippet footerSnippet()}
			{#if data.windDeg != null}
				<span class="footer-center">{loc(`${getCardinalDirection(data.windDeg, $json('cardinal_directions'))} (${data.windDeg}°)`)}</span>
			{/if}
		{/snippet}
	</DetailCard>
{/snippet}

<!-- The wind gusts on a dial -->
{#snippet gustTile()}
	<DetailCard title={$_('detail_wind_gust')} value={gustDual ? loc(gustDual[0]) : '--'} {onToggleUnits}>
		{#snippet centerDialSnippet()}
			{#if data.windGust && gustDual}
				{@const [n, u] = splitUnit(gustDual[0])}
				<!-- Gusts rarely pass 30 m/s -->
				<Gauge fraction={data.windGust.metersPerSecond / GUST_MAX_MS} color="#64B5F6">
					<DialValue value={loc(n)} unit={u} secondary={loc(gustDual[1])} />
					<DialEnds min={dialEnd(WindSpeed.fromMetersPerSecond(0).displayDual(metricPrimary))}
						max={dialEnd(WindSpeed.fromMetersPerSecond(GUST_MAX_MS).displayDual(metricPrimary))} />
				</Gauge>
			{/if}
		{/snippet}
	</DetailCard>
{/snippet}

<!-- The sea-level pressure on a dial, and the 3-hour barometric trend -->
{#snippet pressureTile()}
	<DetailCard title={$_('detail_pressure')} value={loc(pressDual[0])} {onToggleUnits}
		footerSnippet={pressTrendText ? pressureTrendFooter : undefined}>
		{#snippet centerDialSnippet()}
			{@const [n, u] = splitUnit(pressDual[0])}
			<Gauge fraction={(data.pressure.hPa - PRESSURE_MIN_HPA) / (PRESSURE_MAX_HPA - PRESSURE_MIN_HPA)} color="#9B8FFF">
				<DialValue value={loc(n)} unit={u} secondary={loc(pressDual[1])} />
				<DialEnds min={dialEnd(Pressure.fromHPa(PRESSURE_MIN_HPA).displayDual(metricPrimary))}
					max={dialEnd(Pressure.fromHPa(PRESSURE_MAX_HPA).displayDual(metricPrimary))} />
			</Gauge>
		{/snippet}
	</DetailCard>
{/snippet}

{#snippet pressureTrendFooter()}
	{#if pressTrendText}
		<LabeledValue label={$_('detail_pressure_trend')} value={pressTrendText} centered />
	{/if}
{/snippet}

<!-- The humidity on a dial, and the dew point -->
{#snippet humidityTile()}
	<DetailCard title={$_('detail_humidity')} value={data.humidity != null ? loc(`${data.humidity}%`) : '--'} {onToggleUnits}>
		{#snippet centerDialSnippet()}
			{#if data.humidity != null}
				<Gauge fraction={data.humidity / 100} color="#64B5F6">
					<DialValue value={loc(`${data.humidity}%`)} />
				</Gauge>
			{/if}
		{/snippet}
		{#snippet footerSnippet()}
			<LabeledValue label={$_('detail_dewpoint')} value={loc(dewDual[0])} secondary={loc(dewDual[1])} centered ltr />
		{/snippet}
	</DetailCard>
{/snippet}

<!-- Sun / Moon, declination / air quality, UV / cloud cover, then visibility (without air quality: declination / UV, cloud cover / visibility) -->
{#snippet skyTiles()}
	{@render sunTile()}
	{@render moonTile()}
	{@render declinationTile()}
	{#if data.airQuality}
		{@render airQualityTile(data.airQuality)}
		{@render uvTile()}
		{@render cloudCoverTile()}
		<div class="wide">{@render visibilityTile()}</div>
	{:else}
		{@render uvTile()}
		{@render cloudCoverTile()}
		{@render visibilityTile()}
	{/if}
{/snippet}

<!-- The declination (where on Earth the sun is straight overhead) on a dial from 23° S to 23° N, the days until the
     next solstice or equinox, and its name and date -->
{#snippet declinationTile()}
	<DetailCard title={$_('detail_declination')} value={season.declination}>
		{#snippet centerDialSnippet()}
			<Gauge fraction={season.fraction} color="#FFD54F">
				<DialValue value={season.declination} secondary={season.days} />
				<DialEnds min={[latitudeText(-MAX_DECLINATION)]} max={[latitudeText(MAX_DECLINATION)]} />
			</Gauge>
		{/snippet}
		{#snippet footerSnippet()}
			<span class="footer-center">{season.name}&nbsp;·&nbsp;{season.date}</span>
		{/snippet}
	</DetailCard>
{/snippet}

<!-- The sun's arc and times, or the polar night or midnight sun with its dates -->
{#snippet sunTile()}
	<div class="sky-tile">
		<span class="tile-title">{$_('detail_sun')}</span>
		<!-- The arc right under the title, then the times, so the sun's and moon's arcs and times line up -->
		<div class="sky-content" class:polar>
		<div class="arc-box">
			<!-- No arc in a polar night or midnight sun: the sun does not cross the horizon -->
			{#if !polar}<SunArc sunrise={data.sunrise} sunset={data.sunset} now={Date.now() / 1000} />{/if}
			{#if daylight}<span class="under-arc mid-arc" class:polar>{loc(daylight)}</span>{/if}
		</div>
		{#if daylightDeltaText != null}<span class="rises-in">{daylightDeltaText}</span>{/if}
		{#if nextSunrise != null}<span class="rises-in">{risesIn(nextSunrise)}</span>{/if}
		<div class="sky-times">
			{#if period}
				<span><span class="sky-label">{$_('polar_since')}</span> {dayMonth(period.since)}</span>
				<span><span class="sky-label">{$_('polar_until')}</span> {dayMonth(period.until)}</span>
			{:else}
				<span><span class="sky-label">{$_('detail_sunrise')}</span> {loc(formatTime(data.sunrise))}</span>
				<span><span class="sky-label">{$_('detail_sunset')}</span> {loc(formatTime(data.sunset))}</span>
			{/if}
		</div>
		{#if !polar && twilight?.rise != null && twilight?.set != null}
			<div class="sky-times">
				<span><span class="sky-label">{$_('detail_first_light')}</span> {loc(formatTimeAtLocation(twilight.rise, data.utcOffsetSeconds, SUPPORTED_LOCALES[$localeIndex].tag))}</span>
				<span><span class="sky-label">{$_('detail_last_light')}</span> {loc(formatTimeAtLocation(twilight.set, data.utcOffsetSeconds, SUPPORTED_LOCALES[$localeIndex].tag))}</span>
			</div>
		{/if}
		{#if sunAzimuth != null}
			<LabeledValue label={$_('detail_azimuth')} value={loc(`${getCardinalDirection(sunAzimuth, $json('cardinal_directions'))} (${sunAzimuth}°)`)} centered />
		{/if}
		<!-- At the bottom, centred: the noon sun from overhead today, and in a year -->
		<div class="noon">
			<span class="sky-label">{$_('noon_from_overhead')}</span>
			<span class="noon-value">{noon.value}</span>
			<span class="noon-range">{noon.range}</span>
		</div>
		</div>
	</div>
{/snippet}

<!-- The moon, laid out like the sun: its arc, the part lit, rise and set today, the date of the next new or full moon,
     phase and direction -->
{#snippet moonTile()}
	<div class="sky-tile">
		<span class="tile-title">{$_('detail_moon')}</span>
		<div class="sky-content">
		<div class="arc-box">
			<SkyArc t={moon.arcT} progressColor="#CFC8E8" belowColor={moonDown ? '#F2EBD3' : undefined}>
				{#snippet body(x, y)}
					<circle cx={x} cy={y} r="7" fill="#3A3570" />
					<path d={moonLitPath(moon.illumination.phase, moon.southern, x, y, 7)} fill="#F2EBD3" />
				{/snippet}
			</SkyArc>
			<!-- The phase icon only while the moon is off the arc: on the arc, the moon already shows the phase. Twin: MoonTile in WeatherContent.kt -->
			<span class="under-arc mid-arc moon-arc-phase">
				{#if !(moon.arcT >= 0 && moon.arcT <= 1)}<MoonPhaseIcon phase={moon.illumination.phase} southern={moon.southern} size={20} />{/if}
				{($json('moon_phases') as string[])?.[moonPhaseIndex(moon.illumination.phase)] ?? ''}
			</span>
		</div>
		{#if moonDown && moon.nextRise != null}<span class="rises-in">{risesIn(moon.nextRise)}</span>{/if}
		<div class="sky-times">
			<span><span class="sky-label">{$_('detail_moonrise')}</span> {moon.today.rise != null ? loc(formatTimeAtLocation(moon.today.rise, data.utcOffsetSeconds, SUPPORTED_LOCALES[$localeIndex].tag)) : '--'}</span>
			<span><span class="sky-label">{$_('detail_moonset')}</span> {moon.today.set != null ? loc(formatTimeAtLocation(moon.today.set, data.utcOffsetSeconds, SUPPORTED_LOCALES[$localeIndex].tag)) : '--'}</span>
		</div>
		<!-- The next new or full moon: the name at the start, the date at the end -->
		<div class="moon-next">
			<span class="sky-label">{($json('moon_phases') as string[])?.[moon.nextMoon.index] ?? ''}</span>{dayMonth(moon.nextMoon.time)}
		</div>
		<!-- The direction as a labelled value, like the times -->
		<div class="moon-bottom">
			<LabeledValue label={$_('detail_azimuth')} value={loc(`${getCardinalDirection(moonAzimuth, $json('cardinal_directions'))} (${moonAzimuth}°)`)} />
		</div>
		</div>
	</div>
{/snippet}

<!-- The air quality on a five-level dial; a tap opens its details -->
{#snippet airQualityTile(aqi: AirQualityIndex)}
	{@const [aqiP, aqiS] = aqi.displayDual()}
	{@const us = $_('air_quality_us_aqi')}
	{@const eu = $_('air_quality_eu_aqi')}
	{@const european = aqi.primaryStandard === 'EUROPEAN'}
	<DetailCard title={$_('detail_air_quality')} value={loc(aqiP)} onClick={onOpenAirQuality}>
		{#snippet centerDialSnippet()}
			<Gauge fraction={aqiDialPosition(european ? aqi.europeanValue : aqi.usValue, aqi.primaryStandard)} color={AQI_TIER_COLORS[aqi.primaryTier]}
				segments={AQI_TIERS.map((t) => AQI_TIER_COLORS[t as keyof typeof AQI_TIER_COLORS])}>
				<DialValue value={loc(aqiP)} unit={european ? eu : us} secondary={loc(`${aqiS} ${european ? us : eu}`)}>
					{#snippet badge()}
						<AqiTierBadge tier={aqi.primaryTier} label={($json('aqi_tier_labels') as string[])?.[AQI_TIERS.indexOf(aqi.primaryTier)] ?? ''} />
					{/snippet}
				</DialValue>
			</Gauge>
		{/snippet}
	</DetailCard>
{/snippet}

<!-- The UV index on the same five-level dial as air quality -->
{#snippet uvTile()}
	<DetailCard title={$_('detail_uv_index')} value={data.uvIndex != null ? loc(data.uvIndex.toFixed(1)) : '--'}>
		{#snippet centerDialSnippet()}
			{#if data.uvIndex != null}
				<!-- Same five-level dial as air quality, the dot at the reading's place in its level -->
				<Gauge fraction={uvDialPosition(data.uvIndex)} color={uvColorFor(data.uvIndex)} segments={UV_TIERS.map((t) => UV_TIER_COLORS[t])}>
					<DialValue value={loc(data.uvIndex.toFixed(1))}>
						{#snippet badge()}<AqiTierBadge color={uvColorFor(data.uvIndex!)} label={getUvLabel(data.uvIndex!)} />{/snippet}
					</DialValue>
				</Gauge>
			{/if}
		{/snippet}
	</DetailCard>
{/snippet}

<!-- The cloud cover on a dial -->
{#snippet cloudCoverTile()}
	<DetailCard title={$_('detail_cloud_cover')} value={data.cloudCover != null ? loc(`${data.cloudCover}%`) : '--'}>
		{#snippet centerDialSnippet()}
			{#if data.cloudCover != null}
				<Gauge fraction={data.cloudCover / 100} color="#B0BEC5">
					<DialValue value={loc(`${data.cloudCover}%`)} />
					<DialEnds min={[loc('0%')]} max={[loc('100%')]} />
				</Gauge>
			{/if}
		{/snippet}
	</DetailCard>
{/snippet}

<!-- The visibility on a log-scale dial -->
{#snippet visibilityTile()}
	<DetailCard title={$_('detail_visibility')} value={loc(visDual[0])} {onToggleUnits}>
		{#snippet centerDialSnippet()}
			{#if data.visibility != null}
				{@const [n, u] = splitUnit(visDual[0])}
				<!-- On a log scale, 100 m to 20 km: each step down matters more than one up -->
				<Gauge fraction={Math.log10(Math.max(VISIBILITY_MIN_M, data.visibility) / VISIBILITY_MIN_M) / Math.log10(VISIBILITY_MAX_M / VISIBILITY_MIN_M)} color="#80DEEA">
					<DialValue value={loc(n)} unit={u} secondary={loc(visDual[1])} />
					<DialEnds min={dialEnd(visibilityDisplay(VISIBILITY_MIN_M, metricPrimary))} max={dialEnd(visibilityDisplay(VISIBILITY_MAX_M, metricPrimary))} />
				</Gauge>
			{/if}
		{/snippet}
	</DetailCard>
{/snippet}

<style>
	.conditions-grid {
		display: grid;
		grid-template-columns: 1fr 1fr;
		grid-auto-rows: auto;
		gap: 10px;
	}

	.sky-tile {
		position: relative;
		background: var(--surface-tile);
		border-radius: 16px;
		padding: 16px;
		display: flex;
		flex-direction: column;
		gap: 6px;
		min-width: 0;
	}

	.wide {
		grid-column: span 2;
		display: flex;
	}

	/* Under the arc, just above the horizon line */
	.sky-content {
		flex: 1;
		display: flex;
		flex-direction: column;
		align-items: center;
		gap: 6px;
	}

	.moon-bottom {
		margin-top: auto;
		align-self: stretch;
		display: flex;
		justify-content: space-between;
		align-items: flex-end;
		gap: 6px;
	}

	.precip-center {
		width: 100%;
		aspect-ratio: 1;
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		gap: 6px;
	}

	.square {
		position: relative;
		width: 100%;
		aspect-ratio: 1;
	}

	.precip-chance {
		display: flex;
		align-items: center;
		justify-content: center;
		gap: 2px;
		min-height: 17px;
		font-size: 0.8125rem;
		color: #64B5F6;
		font-feature-settings: var(--font-features);
	}

	.footer-center {
		display: block;
		text-align: center;
		font-size: 0.8125rem;
		color: rgba(255, 255, 255, 0.7);
	}

	.sky-content > .arc-box,
	.sky-content > .sky-times {
		align-self: stretch;
	}

	.arc-box {
		position: relative;
	}

	/* Polar night or midnight sun: the text and the dates in the middle of the tile */
	/* Over the whole tile, so the block is in its middle and not only under the title */
	.sky-content.polar {
		position: absolute;
		inset: 0;
		padding: 16px;
		justify-content: center;
		gap: 12px;
	}

	.sky-content.polar > .arc-box {
		align-self: stretch;
	}

	.sky-content.polar .mid-arc {
		position: static;
		display: block;
		transform: none;
	}

	/* The dates side by side when they fit, else one under the other */
	.sky-content.polar > .sky-times {
		justify-content: center;
		flex-wrap: wrap;
		gap: 6px 16px;
	}

	.sky-content.polar > .sky-times > span {
		align-items: center;
	}

	.under-arc {
		position: absolute;
		/* Long texts (Malagasy) take more than one line inside the arc */
		left: 20%;
		right: 20%;
		bottom: 15%;
		text-align: center;
		line-height: 1.15;
		white-space: pre-line;
		font-family: var(--font-display);
		font-size: 0.8125rem;
		font-weight: 700;
		color: rgba(255, 255, 255, 0.8);
		font-feature-settings: var(--font-features);
	}

	/* The length of the day and the moon's phase, in the middle of the arc */
	.mid-arc {
		bottom: auto;
		top: 50%;
		transform: translateY(-50%);
	}

	/* Polar night or midnight sun: the text alone, larger */
	.mid-arc.polar {
		font-size: 1rem;
	}

	/* The time until the sun or moon rises, under the horizon */
	.rises-in {
		align-self: stretch;
		text-align: center;
		font-size: 0.6875rem;
		line-height: 0.8125rem;
		color: rgba(255, 255, 255, 0.7);
		font-feature-settings: var(--font-features);
	}

	/* The moon's phase in the middle of its arc: the icon over the name */
	.moon-arc-phase {
		/* Wider than the sun's text, so a long phase name (Malagasy "Volan-tandrony") stays on one line */
		left: 10%;
		right: 10%;
		display: flex;
		flex-direction: column;
		align-items: center;
		gap: 2px;
		font-size: 0.75rem;
	}

	.tile-title {
		font-size: 0.8125rem;
		color: rgba(255, 255, 255, 0.6);
	}

	.sky-times {
		display: flex;
		justify-content: space-between;
		gap: 8px;
		font-family: var(--font-display);
		font-size: 0.9375rem;
		font-weight: 700;
		color: white;
		font-feature-settings: var(--font-features);
	}

	.sky-times > span {
		display: flex;
		flex-direction: column;
	}

	.sky-times > span:last-child {
		text-align: end;
	}

	.moon-next {
		align-self: stretch;
		display: flex;
		align-items: baseline;
		justify-content: space-between;
		gap: 6px;
		font-family: var(--font-display);
		font-size: 0.8125rem;
		font-weight: 700;
		color: white;
		font-feature-settings: var(--font-features);
	}

	.sky-label {
		font-family: var(--font-body, inherit);
		font-size: 0.6875rem;
		font-weight: 400;
		color: rgba(255, 255, 255, 0.5);
	}

	/* The noon sun from overhead: at the bottom of the sun tile, centred */
	.noon {
		margin-top: auto;
		align-self: stretch;
		display: flex;
		flex-direction: column;
		align-items: center;
		text-align: center;
	}

	.noon > .sky-label {
		line-height: 0.8125rem;
	}

	.noon-value {
		font-family: var(--font-display);
		font-size: 0.9375rem;
		font-weight: 700;
		color: white;
		font-feature-settings: var(--font-features);
	}

	/* The values in a year: a long text (Malagasy) wraps */
	.noon-range {
		font-size: 0.6875rem;
		line-height: 0.8125rem;
		color: rgba(255, 255, 255, 0.7);
		font-feature-settings: var(--font-features);
	}

</style>
