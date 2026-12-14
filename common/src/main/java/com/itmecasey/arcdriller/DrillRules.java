package com.itmecasey.arcdriller;

/** The drill's and charging station's numbers. Plain Java, shared by every build. */
public final class DrillRules {
    public static final int DRILL_CAPACITY = 100_000;
    public static final int FE_PER_BLOCK = 200;
    /** How far the drill reaches, in blocks. */
    public static final double RANGE = 6.0;
    public static final int STATION_CAPACITY = 200_000;
    public static final int STATION_INPUT = 2_000;
    public static final int CHARGE_RATE = 500;

    private static final int MIN_TICKS = 4;
    private static final int MAX_TICKS = 40;

    private DrillRules() {
    }

    /** Ticks of drilling a block of this hardness takes; -1 for a block that cannot be broken. */
    public static int breakTicks(float hardness) {
        if (hardness < 0) {
            return -1;
        }
        return Math.clamp(Math.round(hardness * 6.0F), MIN_TICKS, MAX_TICKS);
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
