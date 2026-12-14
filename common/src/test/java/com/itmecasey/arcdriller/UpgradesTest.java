package com.itmecasey.arcdriller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Map;
import org.junit.jupiter.api.Test;

class UpgradesTest {
    private static Upgrades with(String augment, int tier) {
        return new Upgrades(Map.of(augment, tier));
    }

    @Test
    void bareDrillKeepsItsNumbers() {
        Upgrades none = Upgrades.NONE;
        assertEquals(DrillRules.DRILL_CAPACITY, none.capacity());
        assertEquals(DrillRules.FE_PER_BLOCK, none.energyPerBlock());
        assertEquals(DrillRules.breakTicks(1.5F), none.breakTicks(1.5F, 1));
        assertEquals(DrillRules.breakTicks(50.0F), none.breakTicks(50.0F, 1));
        assertEquals(6, none.range());
        assertEquals(1, none.cut().size());
        assertEquals(0.0, none.power());
        assertEquals(5 / 42.0, with("speed", 5).power());
    }

    @Test
    void tiers() {
        assertEquals(50_000_000, with("capacity", 5).capacity());
        assertEquals(20, with("range", 5).range());
        assertEquals(400, with("speed", 5).energyPerBlock());
        assertEquals(100, with("efficiency", 5).energyPerBlock());
        assertEquals(400, with("fortune", 5).energyPerBlock());
        assertEquals(300, with("silk_touch", 1).energyPerBlock());
        assertEquals(300, with("auto_smelt", 1).energyPerBlock());
        assertEquals(3, with("speed", 5).breakTicks(1.5F, 1));
        assertEquals(2, with("speed", 5).breakTicks(0.0F, 1));
        assertEquals(-1, with("speed", 5).breakTicks(-1.0F, 1));
    }

    @Test
    void silkTouchBeatsFortune() {
        assertEquals(0, new Upgrades(Map.of("silk_touch", 1, "fortune", 5)).fortune());
    }

    @Test
    void cutStartsAtTheTargetAndGrows() {
        Upgrades all = new Upgrades(Map.of("width", 5, "height", 5, "depth", 5));
        assertEquals(392, all.cut().size());
        assertEquals(392, new HashSet<>(all.cut()).size());
        assertEquals(new Upgrades.Offset(0, 0, 0), all.cut().get(0));
        // an even width takes its extra block to the right
        assertTrue(with("width", 1).cut().contains(new Upgrades.Offset(1, 0, 0)));
        // the biggest cut takes about six seconds in stone
        assertEquals(119, all.breakTicks(1.5F, 392));
    }
}
