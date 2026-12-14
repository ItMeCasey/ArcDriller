package com.itmecasey.arcdriller;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DrillRulesTest {
    @Test
    void gaugeIsFullOnlyWhenTheDrillIs() {
        assertEquals(0, DrillRules.gauge(0));
        assertEquals(2, DrillRules.gauge(DrillRules.DRILL_CAPACITY / 2));
        assertEquals(3, DrillRules.gauge(DrillRules.DRILL_CAPACITY - 1));
        assertEquals(4, DrillRules.gauge(DrillRules.DRILL_CAPACITY));
    }

    @Test
    void breakTicksScaleWithHardnessAndStayInBounds() {
        assertEquals(4, DrillRules.breakTicks(0.0F));
        assertEquals(9, DrillRules.breakTicks(1.5F));
        assertEquals(40, DrillRules.breakTicks(50.0F));
        assertEquals(-1, DrillRules.breakTicks(-1.0F));
    }

    @Test
    void chargingNeverOverfillsOrOverdraws() {
        assertEquals(DrillRules.CHARGE_RATE, DrillRules.chargeAmount(10_000, 0));
        assertEquals(30, DrillRules.chargeAmount(30, 0));
        assertEquals(7, DrillRules.chargeAmount(10_000, DrillRules.DRILL_CAPACITY - 7));
        assertEquals(0, DrillRules.chargeAmount(10_000, DrillRules.DRILL_CAPACITY));
    }
}
