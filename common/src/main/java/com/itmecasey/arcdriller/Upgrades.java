package com.itmecasey.arcdriller;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** What the augments fitted to a drill do, tier by tier. Plain Java; the numbers are written up in UPGRADES.md. */
public record Upgrades(Map<String, Integer> fitted, int maxWidth, int maxHeight, int maxDepth) {
    public static final Upgrades NONE = new Upgrades(Map.of());

    /** With the cut as big as the chips make it. */
    public Upgrades(Map<String, Integer> fitted) {
        this(fitted, DrillSettings.NO_LIMIT, DrillSettings.NO_LIMIT, DrillSettings.NO_LIMIT);
    }

    // index 0 is the bare drill
    private static final double[] SPEED_TIME = {1.0, 0.8, 0.65, 0.5, 0.4, 0.3};
    private static final double[] SPEED_ENERGY = {0.0, 0.1, 0.25, 0.45, 0.7, 1.0};
    private static final int[] CAPACITY = {DrillRules.DRILL_CAPACITY, 2_500_000, 5_000_000, 10_000_000, 25_000_000, 50_000_000};
    private static final int[] RANGE = {(int) DrillRules.RANGE, 8, 10, 12, 16, 20};
    private static final int[] SIDE = {1, 2, 3, 4, 5, 7};
    private static final int[] DEPTH = {1, 2, 3, 4, 6, 8};
    private static final int MIN_TICKS = 2;

    /** A block of the cut, counted from the targeted block: to the right, up, and away from the player. */
    public record Offset(int right, int up, int forward) {
    }

    private int tier(String augment) {
        return Math.clamp(fitted.getOrDefault(augment, 0), 0, 5);
    }

    public boolean silkTouch() {
        return tier("silk_touch") > 0;
    }

    public boolean autoSmelt() {
        return tier("auto_smelt") > 0;
    }

    /** The Fortune level the drill mines with. Silk Touch wins if a drill somehow has both. */
    public int fortune() {
        return silkTouch() ? 0 : tier("fortune");
    }

    public int capacity() {
        return CAPACITY[tier("capacity")];
    }

    public int range() {
        return RANGE[tier("range")];
    }

    public int width() {
        return Math.min(SIDE[tier("width")], maxWidth);
    }

    public int height() {
        return Math.min(SIDE[tier("height")], maxHeight);
    }

    public int depth() {
        return Math.min(DEPTH[tier("depth")], maxDepth);
    }

    /** How far up the tiers the whole drill is, 0 bare to 1 with everything fitted. The beam grows with it. */
    public double power() {
        int total = 0;
        for (String augment : fitted.keySet()) {
            total += tier(augment);
        }
        // eight augments of five tiers, and two of one
        return Math.min(1.0, total / 42.0);
    }

    /** FE taken for each block broken. */
    public int energyPerBlock() {
        double cost = DrillRules.FE_PER_BLOCK
                * (1.0 + SPEED_ENERGY[tier("speed")])
                * (1.0 + 0.2 * fortune())
                * (1.0 - 0.1 * tier("efficiency"))
                * (silkTouch() ? 1.5 : 1.0)
                * (autoSmelt() ? 1.5 : 1.0);
        return (int) Math.round(cost);
    }

    /** Ticks a cut takes, from the targeted block's hardness and the blocks it will break; -1 if unbreakable. */
    public int breakTicks(float hardness, int blocks) {
        int bare = DrillRules.breakTicks(hardness);
        if (bare < 0) {
            return -1;
        }
        double size = 1.0 + Math.max(0, blocks - 1) / 32.0;
        return (int) Math.max(MIN_TICKS, Math.round(bare * size * SPEED_TIME[tier("speed")]));
    }

    /** Every block of the cut, nearest the targeted block first. An even size has its extra block right, or above. */
    public List<Offset> cut() {
        List<Offset> offsets = new ArrayList<>();
        for (int forward = 0; forward < depth(); forward++) {
            for (int up = -(height() - 1) / 2; up <= height() / 2; up++) {
                for (int right = -(width() - 1) / 2; right <= width() / 2; right++) {
                    offsets.add(new Offset(right, up, forward));
                }
            }
        }
        offsets.sort(Comparator.comparingInt(o -> o.right() * o.right() + o.up() * o.up() + o.forward() * o.forward()));
        return offsets;
    }
}
