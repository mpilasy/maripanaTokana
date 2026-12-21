// SPDX-FileCopyrightText: Orinasa Njarasoa
// SPDX-License-Identifier: AGPL-3.0-or-later

import { writable } from 'svelte/store';
import { isDaytime, type WeatherData } from '#lib/domain/weatherData.js';
import { Temperature } from '#lib/domain/temperature.js';
import { WindSpeed } from '#lib/domain/windSpeed.js';
import { Pressure } from '#lib/domain/pressure.js';
import { Precipitation } from '#lib/domain/precipitation.js';
import { AirQualityIndex } from '#lib/domain/airQuality.js';

const STORAGE_KEY = 'weather_snapshot_v2';
// v1 tagged instances by constructor.name, which is minified in production builds.
const OLD_STORAGE_KEY = 'weather_snapshot';
const SUMMARIES_STORAGE_KEY = 'place_weather_summaries_v1';
const MAX_STORED_SUMMARIES = 50;
export const PLACE_SUMMARY_MAX_AGE_MS = 4 * 3_600_000;
/** The list of places loads again a place that is this old, or has no summary. */
export const PLACE_SUMMARY_REFRESH_AGE_MS = 2 * 3_600_000;
/** Counts the saved summaries, so that a list on screen reads them again. */
export const placeSummariesVersion = writable(0);

export interface PlaceWeatherSummary {
	temperature: Temperature;
	weatherCode: number;
	isNight: boolean;
	timestamp: number;
}

interface StoredPlaceSummary {
	tempC: number;
	weatherCode: number;
	isNight: boolean;
	timestamp: number;
}

// Domain value objects are class instances with private constructors, so JSON drops their
// prototype. Tag them on write and restore the prototype on read. Tags are string literals
// matched with instanceof, so they survive minification (unlike constructor.name).
const CLASSES: [string, { prototype: object }][] = [
	['Temperature', Temperature],
	['WindSpeed', WindSpeed],
	['Pressure', Pressure],
	['Precipitation', Precipitation],
	['AirQualityIndex', AirQualityIndex],
];

function replacer(this: Record<string, unknown>, key: string, value: unknown) {
	const original = this[key];
	if (original && typeof original === 'object') {
		for (const [tag, cls] of CLASSES) {
			if (original instanceof (cls as unknown as new (...a: never[]) => object)) {
				return { __class: tag, ...(original as object) };
			}
		}
	}
	return value;
}

function reviver(_key: string, value: unknown) {
	if (value && typeof value === 'object' && typeof (value as { __class?: unknown }).__class === 'string') {
		const { __class, ...props } = value as { __class: string } & Record<string, unknown>;
		const entry = CLASSES.find(([tag]) => tag === __class);
		if (entry) return Object.assign(Object.create(entry[1].prototype), props);
	}
	return value;
}

function readStoredSummaries(): Record<string, StoredPlaceSummary> {
	let parsed: Record<string, StoredPlaceSummary> = {};
	try {
		const raw = localStorage.getItem(SUMMARIES_STORAGE_KEY);
		if (raw) {
			const obj = JSON.parse(raw);
			if (obj && typeof obj === 'object') {
				parsed = obj as Record<string, StoredPlaceSummary>;
			}
		}
	} catch {
		// storage unavailable or corrupt
	}
	return parsed;
}

export function savePlaceSummary(key: string, data: WeatherData): void {
	if (key !== 'preview' && Number.isFinite(data.temperature.celsius)) {
		try {
			const map = readStoredSummaries();
			map[key] = {
				tempC: data.temperature.celsius,
				weatherCode: data.weatherCode,
				isNight: !isDaytime(data.timestamp / 1000, data.sunrise, data.sunset),
				timestamp: data.timestamp,
			};
			const entries = Object.entries(map)
				.sort((a, b) => b[1].timestamp - a[1].timestamp)
				.slice(0, MAX_STORED_SUMMARIES);
			localStorage.setItem(SUMMARIES_STORAGE_KEY, JSON.stringify(Object.fromEntries(entries)));
			placeSummariesVersion.update((n) => n + 1);
		} catch {
			// storage unavailable or full
		}
	}
}

export function loadPlaceSummaries(nowMs = Date.now()): Record<string, PlaceWeatherSummary> {
	const result: Record<string, PlaceWeatherSummary> = {};
	const stored = readStoredSummaries();
	for (const [key, entry] of Object.entries(stored)) {
		if (
			entry &&
			typeof entry.tempC === 'number' &&
			Number.isFinite(entry.tempC) &&
			typeof entry.weatherCode === 'number' &&
			typeof entry.timestamp === 'number' &&
			nowMs - entry.timestamp < PLACE_SUMMARY_MAX_AGE_MS
		) {
			result[key] = {
				temperature: Temperature.fromCelsius(entry.tempC),
				weatherCode: entry.weatherCode,
				isNight: Boolean(entry.isNight),
				timestamp: entry.timestamp,
			};
		}
	}
	return result;
}

export function clearPlaceSummaries(): void {
	try {
		localStorage.removeItem(SUMMARIES_STORAGE_KEY);
	} catch {
		// storage unavailable
	}
}

export function saveSnapshot(key: string, data: WeatherData): void {
	try {
		localStorage.setItem(STORAGE_KEY, JSON.stringify({ key, data }, replacer));
		localStorage.removeItem(OLD_STORAGE_KEY);
	} catch {
		// storage unavailable or full
	}
	savePlaceSummary(key, data);
}

export function loadSnapshot(key: string): WeatherData | null {
	try {
		const raw = localStorage.getItem(STORAGE_KEY);
		if (!raw) return null;
		const parsed = JSON.parse(raw, reviver);
		if (parsed?.key !== key || typeof parsed.data?.timestamp !== 'number') return null;
		if (typeof parsed.data.temperature?.displayDual !== 'function') return null;
		return parsed.data as WeatherData;
	} catch {
		return null;
	}
}
