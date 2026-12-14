// SPDX-FileCopyrightText: Orinasa Njarasoa
// SPDX-License-Identifier: AGPL-3.0-or-later

export class Pressure {
	private constructor(readonly hPa: number) {}

	get inHg(): number {
		return this.hPa * 0.02953;
	}

	displayHPa(): string {
		return Number.isFinite(this.hPa) ? `${Math.round(this.hPa)} hPa` : '-- hPa';
	}

	displayInHg(): string {
		return Number.isFinite(this.inHg) ? `${this.inHg.toFixed(2)} inHg` : '-- inHg';
	}

	displayDual(metricPrimary: boolean): [string, string] {
		return metricPrimary
			? [this.displayHPa(), this.displayInHg()]
			: [this.displayInHg(), this.displayHPa()];
	}

	static fromHPa(hPa: number): Pressure {
		return new Pressure(hPa);
	}

	static fromInHg(inHg: number): Pressure {
		return new Pressure(inHg / 0.02953);
	}
}

export type PressureTrend = 'rising' | 'steady' | 'falling';

export const PRESSURE_TREND_THRESHOLD_HPA = 1.5;
export const PRESSURE_TREND_HOUR_INDEX = 2;

/** Barometric tendency comparing current pressure with the forecast ~3 hours ahead. */
export function pressureTrend(current: Pressure, future: Pressure | null | undefined): PressureTrend | null {
	let result: PressureTrend | null = null;
	if (future != null && Number.isFinite(current.hPa) && Number.isFinite(future.hPa)) {
		const delta = future.hPa - current.hPa;
		if (delta >= PRESSURE_TREND_THRESHOLD_HPA) {
			result = 'rising';
		} else if (delta <= -PRESSURE_TREND_THRESHOLD_HPA) {
			result = 'falling';
		} else {
			result = 'steady';
		}
	}
	return result;
}
