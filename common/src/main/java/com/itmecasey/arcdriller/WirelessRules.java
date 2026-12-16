package com.itmecasey.arcdriller;

/** The Arc Wireless Charger's numbers. Each takes the level of the chip that changes it, 0 without one. */
public final class WirelessRules {
    /** FE a tick the charger takes in. */
    public static final int INPUT = 100_000;

    private static final int[] RANGE = {8, 12, 16, 24, 32, 48};
    private static final int[] CAPACITY = {5_000_000, 10_000_000, 25_000_000, 50_000_000, 100_000_000, 250_000_000};
    private static final int[] RATE = {5_000, 10_000, 25_000, 50_000, 75_000, 100_000};
    private static final int[] LOSS_PERCENT = {25, 20, 15, 10, 5, 0};
    public static final int MAX_PARALLEL_CHIPS = 4;

    private WirelessRules() {
    }

    private static int at(int[] values, int level) {
        return values[Math.max(0, Math.min(level, values.length - 1))];
    }

    /** Blocks. */
    public static int range(int level) {
        return at(RANGE, level);
    }

    public static int capacity(int level) {
        return at(CAPACITY, level);
    }

    /** FE a tick into each item being charged. */
    public static int rate(int level) {
        return at(RATE, level);
    }

    public static int lossPercent(int level) {
        return at(LOSS_PERCENT, level);
    }

    /** How many of a player's items charge at once. */
    public static int parallel(int level) {
        return 1 + Math.max(0, Math.min(level, MAX_PARALLEL_CHIPS));
    }

    /** What the buffer pays to put {@code delivered} FE into an item. */
    public static int cost(int delivered, int efficiencyLevel) {
        int kept = 100 - lossPercent(efficiencyLevel);
        return (int) (((long) delivered * 100 + kept - 1) / kept);
    }

    /** The most that can be delivered for {@code energy} FE in the buffer. */
    public static int affordable(int energy, int efficiencyLevel) {
        return (int) ((long) energy * (100 - lossPercent(efficiencyLevel)) / 100);
    }
}
