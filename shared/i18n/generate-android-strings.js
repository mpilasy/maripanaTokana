#!/usr/bin/env node
// SPDX-FileCopyrightText: Orinasa Njarasoa
// SPDX-License-Identifier: AGPL-3.0-or-later
/**
 * Generates Android strings.xml files from canonical JSON locale files.
 *
 * Usage: node generate-android-strings.js
 *
 * Reads from:  shared/i18n/locales/*.json
 * Writes to:   app/src/main/res/values[-xx]/strings.xml
 */

import { readFileSync, writeFileSync, readdirSync, mkdirSync } from 'fs';
import { join, dirname } from 'path';
import { fileURLToPath } from 'url';

const __dirname = dirname(fileURLToPath(import.meta.url));
const LOCALES_DIR = join(__dirname, 'locales');
const ANDROID_RES = join(__dirname, '..', '..', 'app', 'src', 'main', 'res');

// Placeholder mappings per key: ordered list of {name} placeholders → %N$s
// Keys with a single placeholder get %1$s, keys with multiple get %1$s, %2$s, etc.
const PLACEHOLDER_ORDER = {
	place_weather_age_hours: ['hours', 'minutes'],
	place_weather_age_whole_hours: ['hours'],
	chart_view_summary: ['hours'],
	high_vs_normal_above: ['delta'],
	high_vs_normal_below: ['delta'],
	change_high_warmer: ['day', 'delta'],
	change_high_cooler: ['day', 'delta'],
	change_rain_now: ['day', 'amount'],
	change_dry_now: ['day'],
	change_rain_more: ['day', 'amount'],
	change_rain_less: ['day', 'amount'],
	change_wind_stronger: ['day', 'speed'],
	change_wind_weaker: ['day', 'speed'],
	tide_high: ['time'],
	tide_low: ['time'],
	sea_period: ['seconds'],
	weather_model_days: ['days'],
	temp_trend_rise: ['delta', 'time'],
	temp_trend_fall: ['delta', 'time'],
	noon_range: ['min', 'max'],
	frostbite_minutes: ['minutes'],
	frostbite_under_minutes: ['minutes'],
	updated_time: ['time'],
	settings_api_error: ['code'],
	widget_today_in: ['location'],
	widget_now_in: ['location'],
	widget_min_max: ['min_val', 'min_unit', 'max_val', 'max_unit'],
	alert_count_title: ['count'],
	nowcast_starts_in: ['minutes'],
	daylight_duration: ['hours', 'minutes'],
	precip_chance: ['value'],
	precip_rain_also: ['value'],
	rises_in: ['duration'],
	daylight_hours_one: ['count'],
	daylight_hours_other: ['count'],
	daylight_minutes_one: ['count'],
	daylight_minutes_other: ['count'],
	daylight_seconds_one: ['count'],
	daylight_seconds_other: ['count'],
	daylight_longer: ['delta'],
	daylight_shorter: ['delta'],
	alert_sources_unavailable: ['sources'],
	refresh_failed: ['time'],
	place_weather_age_minutes: ['minutes'],
	outlook_rain_from: ['time'],
	outlook_rain_until: ['time'],
	outlook_snow_from: ['time'],
	outlook_snow_until: ['time'],
	chart_temperature_summary: ['high', 'low'],
	chart_daily_temperature_summary: ['high', 'low'],
	chart_uv_summary: ['max'],
	chart_air_quality_summary: ['max'],
};

// Keys that use printf-style format specifiers (%.1f etc) — not the {name} placeholders
const FORMATTED_FALSE_KEYS = new Set(['visibility_km', 'visibility_mi']);

/**
 * Escape a string value for Android XML.
 * - Apostrophes → backslash-escaped
 * - Line breaks → \n (aapt turns a raw line break into a space)
 * - XML special chars &, <, > → entities
 * - Non-ASCII supplementary chars (emoji) → numeric XML entities
 */
function escapeXml(s) {
	let result = '';
	for (const ch of s) {
		const cp = ch.codePointAt(0);
		if (ch === '&') result += '&amp;';
		else if (ch === '<') result += '&lt;';
		else if (ch === '>') result += '&gt;';
		else if (ch === "'") result += "\\'";
		else if (ch === '\n') result += '\\n';
		else if (cp > 0xffff) result += `&#x${cp.toString(16)};`;
		else result += ch;
	}
	return result;
}

/**
 * Convert {name} placeholders to Android %N$s format.
 */
function convertPlaceholders(key, value) {
	const order = PLACEHOLDER_ORDER[key] || [];

	let result = value;
	for (let i = 0; i < order.length; i++) {
		result = result.replace(`{${order[i]}}`, `%${i + 1}$s`);
	}
	const leftover = result.match(/\{[a-z_]+\}/);
	if (leftover) {
		throw new Error(`Unconverted placeholder ${leftover[0]} in "${key}" — add it to PLACEHOLDER_ORDER`);
	}
	return result;
}

/**
 * Build a strings.xml from a locale JSON object.
 */
function buildStringsXml(data) {
	const lines = ['<resources>'];

	// Collect the string and array keys: top-level (except web_only) and android_only
	const androidOnly = data.android_only || {};
	const stringKeys = [];
	const arrayKeys = [];

	// Top-level shared keys
	for (const [key, val] of Object.entries(data)) {
		if (key === 'web_only' || key === 'android_only') continue;
		if (Array.isArray(val)) {
			arrayKeys.push([key, val]);
		} else if (typeof val === 'string') {
			stringKeys.push([key, val]);
		}
	}

	// Android-only keys
	for (const [key, val] of Object.entries(androidOnly)) {
		if (Array.isArray(val)) {
			arrayKeys.push([key, val]);
		} else if (typeof val === 'string') {
			stringKeys.push([key, val]);
		}
	}

	// Emit string entries
	for (const [key, val] of stringKeys) {
		let value = convertPlaceholders(key, val);
		value = escapeXml(value);

		if (FORMATTED_FALSE_KEYS.has(key)) {
			lines.push(`    <string name="${key}" formatted="false">${value}</string>`);
		} else {
			lines.push(`    <string name="${key}">${value}</string>`);
		}
	}

	// Emit string-array entries
	for (const [key, items] of arrayKeys) {
		lines.push(`    <string-array name="${key}">`);
		for (const item of items) {
			lines.push(`        <item>${escapeXml(item)}</item>`);
		}
		lines.push('    </string-array>');
	}

	lines.push('</resources>');
	return lines.join('\n') + '\n';
}

// Main
const files = readdirSync(LOCALES_DIR).filter(f => f.endsWith('.json'));

for (const file of files) {
	const tag = file.replace('.json', '');
	const data = JSON.parse(readFileSync(join(LOCALES_DIR, file), 'utf-8'));

	const xml = buildStringsXml(data);

	// Android uses "values" for default (en) and "values-xx" for others
	const dirName = tag === 'en' ? 'values' : `values-${tag}`;
	const outDir = join(ANDROID_RES, dirName);
	mkdirSync(outDir, { recursive: true });
	writeFileSync(join(outDir, 'strings.xml'), xml, 'utf-8');

	console.log(`Generated ${dirName}/strings.xml`);
}
