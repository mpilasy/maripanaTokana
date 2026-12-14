// SPDX-FileCopyrightText: Orinasa Njarasoa
// SPDX-License-Identifier: AGPL-3.0-or-later

package orinasa.njarasoa.maripanatokana.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PressureTest {

    @Test
    fun pressureTrend_classifiesRisingSteadyFalling() {
        val current = Pressure.fromHPa(1013.0)
        assertEquals(PressureTrend.RISING, pressureTrend(current, Pressure.fromHPa(1014.5)))
        assertEquals(PressureTrend.RISING, pressureTrend(current, Pressure.fromHPa(1018.0)))
        assertEquals(PressureTrend.STEADY, pressureTrend(current, Pressure.fromHPa(1014.4)))
        assertEquals(PressureTrend.STEADY, pressureTrend(current, Pressure.fromHPa(1013.0)))
        assertEquals(PressureTrend.STEADY, pressureTrend(current, Pressure.fromHPa(1011.6)))
        assertEquals(PressureTrend.FALLING, pressureTrend(current, Pressure.fromHPa(1011.5)))
        assertEquals(PressureTrend.FALLING, pressureTrend(current, Pressure.fromHPa(1008.0)))
    }

    @Test
    fun pressureTrend_returnsNullForMissingOrNonFinite() {
        val current = Pressure.fromHPa(1013.0)
        assertNull(pressureTrend(current, null))
        assertNull(pressureTrend(current, Pressure.fromHPa(Double.NaN)))
        assertNull(pressureTrend(Pressure.fromHPa(Double.NaN), current))
        assertNull(pressureTrend(current, Pressure.fromHPa(Double.POSITIVE_INFINITY)))
    }
}
