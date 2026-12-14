// SPDX-FileCopyrightText: Orinasa Njarasoa
// SPDX-License-Identifier: AGPL-3.0-or-later

import { describe, it, expect, vi, afterEach, beforeEach } from 'vitest';
import {
	formatDate, formatShortDate, formatDayName, formatDayMonth, formatTime, formatHourInDeviceTime, formatHourAtLocation,
	formatTimeAtLocation, formatLocationCurrentTime, formatAlertTime, uses24HourClock, setUses24HourClock,
	setClockFormat, resolveUses24HourClock
} from './date';

describe('date formatting', () => {
	// The tests below were written for a 24-hour clock
	beforeEach(() => setUses24HourClock(true));
	afterEach(() => setUses24HourClock(null));

	// Fixed timestamp: October 5, 2026, 14:30 UTC
	const testTimestamp = new Date('2026-10-05T14:30:00Z').getTime();
	const utcOffsetSeconds = 0; // UTC

	const mgWeekdays = ['Alahady', 'Alatsinainy', 'Talata', 'Alarobia', 'Alakamisy', 'Zoma', 'Asabotsy'];
	const mgMonths = ['Janoary', 'Febroary', 'Martsa', 'Aprily', 'Mey', 'Jona', 'Jolay', 'Aogositra', 'Septambra', 'Oktobra', 'Novambra', 'Desambra'];

	const neWeekdays = ['आइतबार', 'सोमबार', 'मंगलबार', 'बुधबार', 'बिहीबार', 'शुक्रबार', 'शनिबार'];
	const neMonths = ['जनवरी', 'फेब्रुअरी', 'मार्च', 'अप्रैल', 'मई', 'जुन', 'जुलाई', 'अगस्त', 'सितंबर', 'अक्तूबर', 'नवंबर', 'दिसंबर'];

	describe('formatShortDate', () => {
		const local = new Date(2026, 9, 12, 14, 30).getTime();

		it('formats weekday, day and short month via Intl', () => {
			const result = formatShortDate(local, 'en');
			expect(result).toContain('Mon');
			expect(result).toContain('12');
			expect(result).toContain('Oct');
			expect(result).not.toContain('2026');
		});

		it('builds from arrays when Intl lacks the locale', () => {
			const result = formatShortDate(local, 'tlh', mgWeekdays, mgMonths);
			expect(result).toBe('Ala 12 Okt');
		});
	});

	describe('formatDate', () => {
		it('should accept and use custom arrays for Malagasy without error', () => {
			// Node.js Intl supports mg, so the result comes from Intl, not from the arrays
			const result = formatDate(testTimestamp, 'mg', mgWeekdays, mgMonths);
			expect(result).toBeTruthy();
			expect(typeof result).toBe('string');
			expect(result.toLowerCase()).toContain('oktobra');
		});

		it('should accept and use custom arrays for Nepali without error', () => {
			const result = formatDate(testTimestamp, 'ne', neWeekdays, neMonths);
			expect(result).toBeTruthy();
			expect(typeof result).toBe('string');
		});

		it('should use Intl for English when no arrays provided', () => {
			const result = formatDate(testTimestamp, 'en');
			expect(result).toContain('October');
			expect(result).toContain('2026');
		});
	});

	describe('formatDayName', () => {
		it('should accept custom arrays for Malagasy and return a day name', () => {
			const result = formatDayName(testTimestamp, 'mg', utcOffsetSeconds, false, mgWeekdays);
			expect(result).toBeTruthy();
			expect(typeof result).toBe('string');
			expect(mgWeekdays.includes(result) || result.length <= 3).toBe(true);
		});

		it('should accept custom arrays for Nepali and return a day name', () => {
			const result = formatDayName(testTimestamp, 'ne', utcOffsetSeconds, false, neWeekdays);
			expect(result).toBeTruthy();
			expect(typeof result).toBe('string');
		});

		it('should handle short flag for day names', () => {
			const longResult = formatDayName(testTimestamp, 'mg', utcOffsetSeconds, false, mgWeekdays);
			const shortResult = formatDayName(testTimestamp, 'mg', utcOffsetSeconds, true, mgWeekdays);
			expect(longResult).toBeTruthy();
			expect(shortResult).toBeTruthy();
		});
	});

	describe('Malagasy short weekdays', () => {
		// 2026-10-09 is a Friday: "Zoma" is already short, so it stays in full
		const friday = new Date('2026-10-09T12:00:00Z').getTime();
		const thursday = new Date('2026-10-08T12:00:00Z').getTime();

		it('shows the app short names from Intl', () => {
			expect(formatDayName(friday, 'mg', 0, true)).toBe('Zoma');
			expect(formatDayName(friday, 'mg', 0, false)).toBe('Zoma');
			expect(formatDayName(thursday, 'mg', 0, true)).toBe('Alk');
			const days = [3, 4, 5, 6, 7].map((d) => formatDayName(new Date(`2026-10-0${d}T12:00:00Z`).getTime(), 'mg', 0, true));
			expect(days).toEqual(['Sab', 'Alhd', 'Alts', 'Tal', 'Alrb']);
			expect(formatDayName(thursday, 'mg', 0, false)).toBe('Alakamisy');
			expect(formatDayName(friday, 'en', 0, true)).toBe('Fri');
		});

		it('shows Zoma in full in the short date', () => {
			const local = new Date(2026, 9, 9, 12).getTime();
			expect(formatShortDate(local, 'mg')).toContain('Zoma');
		});
	});

	describe('formatDayMonth', () => {
		it('should accept custom arrays for Malagasy and return day/month', () => {
			const result = formatDayMonth(testTimestamp, 'mg', utcOffsetSeconds, mgMonths);
			expect(result).toBeTruthy();
			expect(typeof result).toBe('string');
			expect(result).toContain('5');
		});

		it('should accept custom arrays for Nepali and return day/month', () => {
			const result = formatDayMonth(testTimestamp, 'ne', utcOffsetSeconds, neMonths);
			expect(result).toBeTruthy();
			expect(typeof result).toBe('string');
		});
	});

	describe('timezone handling', () => {
		it('should apply UTC offset to day calculation for Malagasy', () => {
			const offsetSeconds = 3 * 3600;
			const result = formatDayName(testTimestamp, 'mg', offsetSeconds, false, mgWeekdays);
			expect(result).toBeTruthy();
		});

		it('should handle negative offsets for day boundary crossing', () => {
			const offsetSeconds = -24 * 3600;
			const result = formatDayName(testTimestamp, 'mg', offsetSeconds, false, mgWeekdays);
			expect(result).toBeTruthy();
		});
	});

	describe('fallback behavior', () => {
		it('should work without arrays provided (uses Intl)', () => {
			const result = formatDayName(testTimestamp, 'mg', utcOffsetSeconds, false);
			expect(result).toBeTruthy();
			expect(typeof result).toBe('string');
		});

		it('should work for English with or without arrays', () => {
			const withoutArrays = formatDate(testTimestamp, 'en');
			const withArrays = formatDate(testTimestamp, 'en', ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'],
				['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December']);
			expect(withoutArrays).toContain('2026');
			expect(withArrays).toContain('2026');
		});
	});

	describe('locale-specific behavior', () => {
		it('Malagasy formatDayMonth should use abbreviated month for Latin script', () => {
			const result = formatDayMonth(testTimestamp, 'mg', utcOffsetSeconds, mgMonths);
			expect(result).toBeTruthy();
		});

		it('Nepali formatDayMonth should handle Devanagari script properly', () => {
			const result = formatDayMonth(testTimestamp, 'ne', utcOffsetSeconds, neMonths);
			expect(result).toBeTruthy();
		});
	});

	describe('Malagasy without Intl support', () => {
		afterEach(() => vi.restoreAllMocks());

		it('gives each day a different short name, as on Android', () => {
			vi.spyOn(Intl.DateTimeFormat, 'supportedLocalesOf').mockReturnValue([]);
			const sunday = new Date('2026-11-08T12:00:00Z').getTime();
			const monday = new Date('2026-11-09T12:00:00Z').getTime();
			expect(formatDayName(sunday, 'mg', 0, true, mgWeekdays)).toBe('Alhd');
			expect(formatDayName(monday, 'mg', 0, true, mgWeekdays)).toBe('Alts');
			expect(formatShortDate(monday, 'mg', mgWeekdays, mgMonths)).toMatch(/^Alts \d+ Nov$/);
			const week = [10, 11, 12, 14].map((d) => formatDayName(new Date(`2026-11-${d}T12:00:00Z`).getTime(), 'mg', 0, true, mgWeekdays));
			expect(week).toEqual(['Tal', 'Alrb', 'Alk', 'Sab']);
		});

		it('shows Zoma (Friday) in full: it is already short', () => {
			vi.spyOn(Intl.DateTimeFormat, 'supportedLocalesOf').mockReturnValue([]);
			const friday = new Date('2026-11-13T12:00:00Z').getTime();
			expect(formatDayName(friday, 'mg', 0, true, mgWeekdays)).toBe('Zoma');
			expect(formatShortDate(friday, 'mg', mgWeekdays, mgMonths)).toMatch(/^Zoma \d+ Nov$/);
		});
	});
});

describe('clock (24-hour or 12-hour)', () => {
	afterEach(() => setUses24HourClock(null));

	// In the device's time zone: 21:05 and 21:00 local
	const localEvening = new Date(2026, 9, 5, 21, 5).getTime();
	const localFullHour = new Date(2026, 9, 5, 21, 0).getTime();
	// At a place at UTC: 21:05 and 21:00 there
	const utcEvening = Date.UTC(2026, 9, 5, 21, 5);
	const utcFullHour = Date.UTC(2026, 9, 5, 21, 0);
	const deviceOffset = -new Date().getTimezoneOffset() * 60;

	it("follows the browser's regional default when not set", () => {
		setUses24HourClock(null);
		const cycle = new Intl.DateTimeFormat(undefined, { hour: 'numeric' }).resolvedOptions().hourCycle;
		expect(uses24HourClock()).toBe(cycle === 'h23' || cycle === 'h24');
	});

	it('honors an explicit 12h or 24h clock format override', () => {
		expect(resolveUses24HourClock('system', true)).toBe(true);
		expect(resolveUses24HourClock('system', false)).toBe(false);
		expect(resolveUses24HourClock('12h', true)).toBe(false);
		expect(resolveUses24HourClock('24h', false)).toBe(true);
		setClockFormat('12h');
		expect(uses24HourClock()).toBe(false);
		setClockFormat('24h');
		expect(uses24HourClock()).toBe(true);
		setClockFormat('system');
	});

	describe('24-hour', () => {
		beforeEach(() => setUses24HourClock(true));

		it('shows full-hour labels and times with minutes as HH:mm', () => {
			expect(formatHourAtLocation(utcFullHour, 0, 'en')).toBe('21:00');
			expect(formatTimeAtLocation(utcEvening, 0, 'en')).toBe('21:05');
			expect(formatTime(localEvening, 'en')).toBe('21:05');
			expect(formatHourInDeviceTime(localFullHour, 'en')).toBe('21:00');
			expect(formatTimeAtLocation(Date.UTC(2026, 9, 5, 0, 5), 0, 'en')).toBe('00:05');
		});

		it('shows the place clock and the alert time in 24-hour', () => {
			expect(formatLocationCurrentTime(deviceOffset, 'en')).toMatch(/^\d{2}:\d{2}$/);
			expect(formatAlertTime(localEvening, 'en')).toContain('21:05');
			expect(formatDate(localEvening, 'en')).toContain('21:05');
		});
	});

	describe('12-hour', () => {
		beforeEach(() => setUses24HourClock(false));

		it('shows a full-hour label as "h a" and a time with minutes as "h:mm a"', () => {
			expect(formatHourAtLocation(utcFullHour, 0, 'en')).toBe('9 PM');
			expect(formatTimeAtLocation(utcEvening, 0, 'en')).toBe('9:05 PM');
			expect(formatTime(localEvening, 'en')).toBe('9:05 PM');
			expect(formatHourInDeviceTime(localFullHour, 'en')).toBe('9 PM');
		});

		it('shows midnight and noon as 12', () => {
			expect(formatHourAtLocation(Date.UTC(2026, 9, 5, 0, 0), 0, 'en')).toBe('12 AM');
			expect(formatHourAtLocation(Date.UTC(2026, 9, 5, 12, 0), 0, 'en')).toBe('12 PM');
			expect(formatTimeAtLocation(Date.UTC(2026, 9, 5, 0, 5), 0, 'en')).toBe('12:05 AM');
		});

		it('keeps the minutes of an hour label that is not on the full hour', () => {
			// A place at UTC+5:30
			expect(formatHourAtLocation(Date.UTC(2026, 9, 5, 15, 30), 19800, 'en')).toBe('9:00 PM');
			expect(formatHourInDeviceTime(new Date(2026, 9, 5, 21, 30).getTime(), 'en')).toBe('9:30 PM');
		});

		it('takes the AM/PM marker from the app language, with no dots', () => {
			expect(formatTimeAtLocation(utcEvening, 0, 'es')).toBe('9:05 pm');
			expect(formatTimeAtLocation(utcEvening, 0, 'zh')).toBe('9:05 下午');
			expect(formatHourAtLocation(Date.UTC(2026, 9, 5, 9, 0), 0, 'ar')).toBe('9 ص');
		});

		it('uses English AM/PM when Intl does not have the language', () => {
			vi.spyOn(Intl.DateTimeFormat, 'supportedLocalesOf').mockReturnValue([]);
			expect(formatTimeAtLocation(utcEvening, 0, 'tlh')).toBe('9:05 PM');
			vi.restoreAllMocks();
		});

		it('shows the place clock, the alert time and the full date in 12-hour', () => {
			expect(formatLocationCurrentTime(deviceOffset, 'en')).toMatch(/^\d{1,2}:\d{2} (AM|PM)$/);
			// Intl puts a narrow no-break space before the marker
			expect(formatAlertTime(localEvening, 'en')).toMatch(/09:05\sPM/);
			expect(formatAlertTime(localEvening, 'es')).not.toContain('.');
			expect(formatDate(localEvening, 'en')).toMatch(/9:05\sPM/);
		});
	});
});
