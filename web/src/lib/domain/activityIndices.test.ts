// SPDX-FileCopyrightText: Orinasa Njarasoa
// SPDX-License-Identifier: AGPL-3.0-or-later

import { describe, expect, it } from 'vitest';
import { computeActivityIndices } from './activityIndices';
import type { WeatherData } from './weatherData';

const NEW_MOON_MS = Date.parse('2024-01-11T12:00:00Z');
const QUARTER_MOON_MS = Date.parse('2013-03-05T00:00:00Z');
const FULL_MOON_MS = Date.parse('2024-01-25T18:00:00Z');

// Only the fields the indices read; the same cases as ActivityIndicesTest.kt
function weather(tempC = 15, humidity = 50, windMs = 3, rainMm = 0, uvIndex = 2,
	more: { dewC?: number; weatherCode?: number; visibility?: number | null; gustMs?: number | null; cloudCover?: number | null; timestamp?: number; dailyChances?: number[] } = {}): WeatherData {
	return {
		temperature: { celsius: tempC },
		humidity,
		windSpeed: { metersPerSecond: windMs },
		rain: rainMm > 0 ? { mm: rainMm } : null,
		snow: null,
		uvIndex,
		cloudCover: more.cloudCover === undefined ? 10 : more.cloudCover,
		dewPoint: { celsius: more.dewC ?? tempC - 2 },
		weatherCode: more.weatherCode ?? 0,
		visibility: more.visibility === undefined ? 10000 : more.visibility,
		windGust: more.gustMs != null ? { metersPerSecond: more.gustMs } : null,
		timestamp: more.timestamp ?? NEW_MOON_MS,
		// The chance of rain or snow (%) of today, tomorrow and the day after
		dailyForecast: (more.dailyChances ?? []).map((chance) => ({ precipProbability: chance, precipitation: { mm: 0 } }))
	} as unknown as WeatherData;
}

describe('computeActivityIndices', () => {
	it('gives excellent tiers in ideal conditions by day and hides stargazing', () => {
		expect(computeActivityIndices(weather(20, 45, 3, 0, 2), true)).toEqual({
			running: 'EXCELLENT', laundry: 'EXCELLENT', uvSafety: 'EXCELLENT', skinComfort: 'EXCELLENT', carWash: 'EXCELLENT', driving: 'EXCELLENT', stargazing: null
		});
	});

	it('gives poor running and laundry tiers in rain', () => {
		const indices = computeActivityIndices(weather(15, 90, 3, 5, 2), true);
		expect(indices.running).toBe('POOR');
		expect(indices.laundry).toBe('POOR');
	});

	it('gives a poor UV tier at a high UV index by day', () => {
		expect(computeActivityIndices(weather(15, 50, 3, 0, 9), true).uvSafety).toBe('POOR');
	});

	it('hides sun protection and laundry at night and shows stargazing', () => {
		const night = computeActivityIndices(weather(20, 45, 3, 0, 9), false);
		expect(night.uvSafety).toBeNull();
		expect(night.laundry).toBeNull();
		expect(night.stargazing).toBe('EXCELLENT');
		expect(night.running).toBe('EXCELLENT');
		expect(night.skinComfort).toBe('EXCELLENT');
		expect(night.carWash).toBe('EXCELLENT');
		expect(night.driving).toBe('EXCELLENT');
	});

	const tiers = (data: WeatherData) => computeActivityIndices(data, true);

	it('gives the skin comfort tier from the dew point and humidity', () => {
		expect(tiers(weather(15, 60, 3, 0, 2, { dewC: 10 })).skinComfort).toBe('EXCELLENT');
		expect(tiers(weather(15, 60, 3, 0, 2, { dewC: 2 })).skinComfort).toBe('GOOD');
		expect(tiers(weather(15, 60, 3, 0, 2, { dewC: -5 })).skinComfort).toBe('FAIR');
		expect(tiers(weather(15, 60, 3, 0, 2, { dewC: -12 })).skinComfort).toBe('POOR');
		// Desert heat: the dew point is not low, but the air is very dry
		expect(tiers(weather(35, 18, 3, 0, 2, { dewC: 6 })).skinComfort).toBe('POOR');
	});

	it('gives the car wash tier from the next days', () => {
		expect(tiers(weather(15, 50, 3, 0, 2, { dailyChances: [0, 10, 10] })).carWash).toBe('EXCELLENT');
		expect(tiers(weather(15, 50, 3, 0, 2, { dailyChances: [0, 10, 25] })).carWash).toBe('GOOD');
		expect(tiers(weather(15, 50, 3, 0, 2, { dailyChances: [0, 10, 60] })).carWash).toBe('FAIR');
		expect(tiers(weather(15, 50, 3, 0, 2, { dailyChances: [0, 35, 0] })).carWash).toBe('FAIR');
		expect(tiers(weather(15, 50, 3, 0, 2, { dailyChances: [0, 70, 0] })).carWash).toBe('POOR');
		// Raining now, or frost (the water freezes)
		expect(tiers(weather(15, 50, 3, 0.5, 2, { dailyChances: [0, 0, 0] })).carWash).toBe('POOR');
		expect(tiers(weather(-3, 50, 3, 0, 2, { dailyChances: [0, 0, 0] })).carWash).toBe('POOR');
	});

	it('gives the driving tier from ice, snow, fog and gusts', () => {
		expect(tiers(weather()).driving).toBe('EXCELLENT');
		expect(tiers(weather(15, 50, 3, 0, 2, { weatherCode: 61 })).driving).toBe('GOOD');
		expect(tiers(weather(15, 50, 3, 0, 2, { weatherCode: 45, visibility: 800 })).driving).toBe('FAIR');
		expect(tiers(weather(15, 50, 3, 0, 2, { weatherCode: 71 })).driving).toBe('FAIR');
		expect(tiers(weather(15, 50, 3, 0, 2, { weatherCode: 66 })).driving).toBe('POOR');
		expect(tiers(weather(15, 50, 3, 0, 2, { gustMs: 27 })).driving).toBe('POOR');
		// Rain at freezing point: black ice
		expect(tiers(weather(0.5, 50, 3, 0.3, 2, { weatherCode: 61 })).driving).toBe('FAIR');
		// No visibility or gust data: the weather code alone decides
		expect(tiers(weather(15, 50, 3, 0, 2, { visibility: null, gustMs: null })).driving).toBe('EXCELLENT');
	});

	it('gives the stargazing tier at night from clouds, visibility, precipitation and moon brightness', () => {
		const night = (data: WeatherData) => computeActivityIndices(data, false);
		expect(tiers(weather(15, 50, 3, 0, 2, { cloudCover: 5, visibility: 15000, timestamp: NEW_MOON_MS })).stargazing).toBeNull();
		expect(night(weather(15, 50, 3, 0, 2, { cloudCover: 5, visibility: 15000, timestamp: NEW_MOON_MS })).stargazing).toBe('EXCELLENT');
		expect(night(weather(15, 50, 3, 0, 2, { cloudCover: 25, visibility: 15000, timestamp: NEW_MOON_MS })).stargazing).toBe('GOOD');
		expect(night(weather(15, 50, 3, 0, 2, { cloudCover: 5, visibility: 15000, timestamp: QUARTER_MOON_MS })).stargazing).toBe('GOOD');
		expect(night(weather(15, 50, 3, 0, 2, { cloudCover: 5, visibility: 15000, timestamp: FULL_MOON_MS })).stargazing).toBe('FAIR');
		expect(night(weather(15, 50, 3, 0, 2, { cloudCover: 55, visibility: 15000, timestamp: NEW_MOON_MS })).stargazing).toBe('FAIR');
		expect(night(weather(15, 50, 3, 0, 2, { cloudCover: 80, visibility: 15000, timestamp: NEW_MOON_MS })).stargazing).toBe('POOR');
		expect(night(weather(15, 50, 3, 0.2, 2, { cloudCover: 5, timestamp: NEW_MOON_MS })).stargazing).toBe('POOR');
		expect(night(weather(15, 50, 3, 0, 2, { cloudCover: 5, visibility: 1500, timestamp: NEW_MOON_MS })).stargazing).toBe('POOR');
	});
});
