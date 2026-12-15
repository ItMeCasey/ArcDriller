package com.itmecasey.arcdriller;

import java.util.Map;

/** The Arc Generator's numbers, by the level of each chip fitted to it. Plain Java. */
public final class GeneratorRules {
    /** The most FE it hands to the blocks around it in one tick. */
    public static final int OUTPUT = 100_000;

    private static final int[] RATE = {500, 1_000, 2_000, 3_000, 4_000, 5_000};

    private GeneratorRules() {
    }

    /** FE made a tick. */
    public static int rate(int speed) {
        return RATE[Math.clamp(speed, 0, 5)];
    }

    /** FE from each tick a fuel would burn in a furnace: coal is 1600 of them. */
    public static int energyPerBurnTick(int efficiency) {
        return 100 + 20 * Math.clamp(efficiency, 0, 5);
    }

    /** FE it stores: what a drill with the same Capacity chips holds. */
    public static int capacity(int capacity) {
        return capacity <= 0 ? DrillRules.DRILL_CAPACITY : new Upgrades(Map.of("capacity", capacity)).capacity();
    }

    /** FE one piece of fuel gives in all. */
    public static int energyFrom(int burnTicks, int efficiency) {
        return (int) Math.min(Integer.MAX_VALUE, (long) Math.max(0, burnTicks) * energyPerBurnTick(efficiency));
    }
}
