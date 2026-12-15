package com.itmecasey.arcdriller;

import java.util.ArrayList;
import java.util.List;

/**
 * What the player has chosen on a drill's settings page. The cut sizes are upper limits in blocks, so a large upgrade
 * can be turned down without taking its chips out.
 */
public record DrillSettings(boolean safeMining, int volume, int width, int height, int depth, Filter filter, List<String> items) {
    /** What the item list does: nothing, throw the listed items away, or keep only them. */
    public enum Filter {
        OFF, VOID, KEEP
    }

    public static final int SLOTS = 9;
    public static final int NO_LIMIT = 8;
    public static final DrillSettings DEFAULT = new DrillSettings(true, 100, NO_LIMIT, NO_LIMIT, NO_LIMIT, Filter.OFF, List.of());

    public DrillSettings {
        volume = Math.clamp(volume, 0, 100);
        width = Math.clamp(width, 1, NO_LIMIT);
        height = Math.clamp(height, 1, NO_LIMIT);
        depth = Math.clamp(depth, 1, NO_LIMIT);
        // always nine entries, "" for an empty slot
        List<String> padded = new ArrayList<>(items.subList(0, Math.min(items.size(), SLOTS)));
        while (padded.size() < SLOTS) {
            padded.add("");
        }
        items = List.copyOf(padded);
    }

    /** Whether a drop with this item id goes to the player. */
    public boolean keeps(String item) {
        return switch (filter) {
            case OFF -> true;
            case VOID -> !items.contains(item);
            case KEEP -> items.contains(item);
        };
    }

    public DrillSettings withSafeMining(boolean on) {
        return new DrillSettings(on, volume, width, height, depth, filter, items);
    }

    public DrillSettings withVolume(int to) {
        return new DrillSettings(safeMining, to, width, height, depth, filter, items);
    }

    public DrillSettings withSize(int newWidth, int newHeight, int newDepth) {
        return new DrillSettings(safeMining, volume, newWidth, newHeight, newDepth, filter, items);
    }

    public DrillSettings withFilter(Filter to) {
        return new DrillSettings(safeMining, volume, width, height, depth, to, items);
    }

    public DrillSettings withItem(int slot, String item) {
        List<String> next = new ArrayList<>(items);
        next.set(slot, item);
        return new DrillSettings(safeMining, volume, width, height, depth, filter, next);
    }
}
