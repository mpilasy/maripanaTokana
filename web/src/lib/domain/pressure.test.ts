// SPDX-FileCopyrightText: Orinasa Njarasoa
// SPDX-License-Identifier: AGPL-3.0-or-later

import { describe, expect, it } from 'vitest';
import { Pressure, pressureTrend } from './pressure';

describe('pressureTrend', () => {
	it('classifies rising, steady and falling at the 1.5 hPa threshold', () => {
		const current = Pressure.fromHPa(1013);
		expect(pressureTrend(current, Pressure.fromHPa(1014.5))).toBe('rising');
		expect(pressureTrend(current, Pressure.fromHPa(1018))).toBe('rising');
		expect(pressureTrend(current, Pressure.fromHPa(1014.4))).toBe('steady');
		expect(pressureTrend(current, Pressure.fromHPa(1013))).toBe('steady');
		expect(pressureTrend(current, Pressure.fromHPa(1011.6))).toBe('steady');
		expect(pressureTrend(current, Pressure.fromHPa(1011.5))).toBe('falling');
		expect(pressureTrend(current, Pressure.fromHPa(1008))).toBe('falling');
	});

	it('returns null when either reading is missing or non-finite', () => {
		const current = Pressure.fromHPa(1013);
		expect(pressureTrend(current, null)).toBeNull();
		expect(pressureTrend(current, undefined)).toBeNull();
		expect(pressureTrend(current, Pressure.fromHPa(NaN))).toBeNull();
		expect(pressureTrend(Pressure.fromHPa(NaN), current)).toBeNull();
		expect(pressureTrend(current, Pressure.fromHPa(Infinity))).toBeNull();
	});
});
