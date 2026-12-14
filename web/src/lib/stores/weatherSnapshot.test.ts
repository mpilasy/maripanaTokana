// SPDX-FileCopyrightText: Orinasa Njarasoa
// SPDX-License-Identifier: AGPL-3.0-or-later

import { beforeEach, describe, expect, it } from 'vitest';
import { saveSnapshot, loadSnapshot, loadPlaceSummaries, clearPlaceSummaries, PLACE_SUMMARY_MAX_AGE_MS } from './weatherSnapshot';
import { Temperature } from '#lib/domain/temperature.js';
import { WindSpeed } from '#lib/domain/windSpeed.js';
import { Pressure } from '#lib/domain/pressure.js';
import { Precipitation } from '#lib/domain/precipitation.js';
import type { WeatherData } from '#lib/domain/weatherData.js';

const store = new Map<string, string>();
(globalThis as any).localStorage = {
	getItem: (k: string) => store.get(k) ?? null,
	setItem: (k: string, v: string) => void store.set(k, v),
	removeItem: (k: string) => void store.delete(k),
};

const sample = {
	temperature: Temperature.fromCelsius(21.5),
	windSpeed: WindSpeed.fromMetersPerSecond(3),
	pressure: Pressure.fromHPa(1012),
	rain: Precipitation.fromMm(1.2),
	snow: null,
	locationName: 'Paris',
	alerts: [],
	timestamp: 1_700_000_000_000,
	hourlyForecast: [{ time: 1, temperature: Temperature.fromCelsius(5) }],
	chartHourly: [{ time: 1, temperature: Temperature.fromCelsius(5), windGust: WindSpeed.fromMetersPerSecond(8), dewPoint: null, isNight: true }],
} as unknown as WeatherData;

describe('weather snapshot', () => {
	beforeEach(() => store.clear());

	it('round-trips value objects and timestamp', () => {
		saveSnapshot('gps', sample);
		const out = loadSnapshot('gps')!;
		expect(out.timestamp).toBe(1_700_000_000_000);
		expect(out.temperature).toBeInstanceOf(Temperature);
		expect(out.temperature.fahrenheit).toBeCloseTo(70.7);
		expect(out.windSpeed.mph).toBeGreaterThan(6);
		expect(out.rain!.mm).toBe(1.2);
		expect(out.snow).toBeNull();
		expect(out.hourlyForecast[0].temperature).toBeInstanceOf(Temperature);
		expect(out.chartHourly![0].temperature).toBeInstanceOf(Temperature);
		expect(out.chartHourly![0].windGust!.mph).toBeCloseTo(17.9);
		expect(out.chartHourly![0].dewPoint).toBeNull();
		expect(out.chartHourly![0].isNight).toBe(true);
	});

	it('returns null for a different key or corrupt data', () => {
		saveSnapshot('gps', sample);
		expect(loadSnapshot('preview')).toBeNull();
		store.set('weather_snapshot_v2', '{bad');
		expect(loadSnapshot('gps')).toBeNull();
	});

	it('survives minified (renamed) class names', () => {
		const original = Object.getOwnPropertyDescriptor(Temperature, 'name')!;
		Object.defineProperty(Temperature, 'name', { value: 'ie', configurable: true });
		try {
			saveSnapshot('gps', sample);
			const out = loadSnapshot('gps')!;
			expect(out.temperature.displayCelsius()).toBe('22\u00b0C');
			expect(out.hourlyForecast[0].temperature.displayDual(true)).toEqual(['5\u00b0C', '41\u00b0F']);
		} finally {
			Object.defineProperty(Temperature, 'name', original);
		}
	});

	it('ignores a snapshot whose temperature is a plain object', () => {
		store.set('weather_snapshot_v2', JSON.stringify({ key: 'gps', data: { timestamp: 1, temperature: { celsius: 1 } } }));
		expect(loadSnapshot('gps')).toBeNull();
	});

	it('stores per-place summaries on saveSnapshot, drops entries 4h or older, and skips previews', () => {
		const now = 1_700_000_000_000;
		const fresh = { ...sample, weatherCode: 2, sunrise: (now - 10_000_000) / 1000, sunset: (now + 10_000_000) / 1000, timestamp: now - 3_600_000 } as unknown as WeatherData;
		const boundary = { ...sample, weatherCode: 3, sunrise: 0, sunset: 0, timestamp: now - PLACE_SUMMARY_MAX_AGE_MS } as unknown as WeatherData;
		const stale = { ...sample, weatherCode: 61, sunrise: 0, sunset: 0, timestamp: now - PLACE_SUMMARY_MAX_AGE_MS - 1_000 } as unknown as WeatherData;
		saveSnapshot('gps', fresh);
		saveSnapshot('place-boundary', boundary);
		saveSnapshot('place-stale', stale);
		saveSnapshot('preview', fresh);

		const summaries = loadPlaceSummaries(now);
		expect(Object.keys(summaries)).toEqual(['gps']);
		expect(summaries.gps.temperature.celsius).toBe(21.5);
		expect(summaries.gps.weatherCode).toBe(2);
		expect(summaries.gps.isNight).toBe(false);

		clearPlaceSummaries();
		expect(loadPlaceSummaries(now)).toEqual({});
	});
});
