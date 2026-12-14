package com.itmecasey.arcdriller;

/** The drill's and charging station's numbers. Plain Java, shared by every build. */
public final class DrillRules {
    public static final int DRILL_CAPACITY = 1_000_000;
    public static final int BATTERY_CAPACITY = 25_000_000;
    public static final int BATTERY_TIERS = 4;
    /** The most a drill takes from carried batteries in one tick of drilling. */
    public static final int BATTERY_RATE = 100_000;
    public static final int FE_PER_BLOCK = 200;
    /** How far the drill reaches, in blocks. */
    public static final double RANGE = 6.0;
    public static final int STATION_CAPACITY = 10_000_000;
    public static final int STATION_INPUT = 100_000;
    public static final int CHARGE_RATE = 100_000;

    private static final int MIN_TICKS = 4;
    private static final int MAX_TICKS = 40;
    private static final int MAX_POPS = 8;
    private static final int[] BATTERY_CAPACITIES = {BATTERY_CAPACITY, 75_000_000, 200_000_000, 500_000_000};

    private DrillRules() {
    }

    /** Ticks of drilling a block of this hardness takes; -1 for a block that cannot be broken. */
    public static int breakTicks(float hardness) {
        if (hardness < 0) {
            return -1;
        }
        return Math.clamp(Math.round(hardness * 6.0F), MIN_TICKS, MAX_TICKS);
    }

    /** FE a battery pack of this tier holds, 1 to {@link #BATTERY_TIERS}. */
    public static int batteryCapacity(int tier) {
        return BATTERY_CAPACITIES[tier - 1];
    }

    /** Pops heard for a cut: one for one block, and only slowly more as the cut grows. */
    public static int pops(int blocks) {
        return Math.min(MAX_POPS, (int) Math.ceil(Math.sqrt(blocks)));
    }

    /** Bars lit on the dock's battery gauge, 0 to 4. All four only when the drill is full. */
    public static int gauge(int drillStored, int drillCapacity) {
        return Math.clamp(drillStored * 4L / drillCapacity, 0, 4);
    }

    /** How much energy moves from the station into the drill in one tick. */
    public static int chargeAmount(int stationStored, int drillStored, int drillCapacity) {
        return Math.max(0, Math.min(CHARGE_RATE, Math.min(stationStored, drillCapacity - drillStored)));
    }
}
