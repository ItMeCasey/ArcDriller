package com.itmecasey.arcdriller;

import java.util.function.BiPredicate;

/** Works out what to take from which slot for a recipe of counted ingredients, even when two of them accept the same item. */
public final class Allocation {
    private Allocation() {
    }

    /**
     * How many to take from each slot, or null if the slots cannot cover every ingredient.
     *
     * @param need    how many each ingredient wants
     * @param have    how many each slot holds
     * @param accepts whether an ingredient (first) takes what is in a slot (second)
     */
    public static int[] plan(int[] need, int[] have, BiPredicate<Integer, Integer> accepts) {
        int[][] taken = new int[need.length][have.length];
        int[] used = new int[have.length];
        for (int ingredient = 0; ingredient < need.length; ingredient++) {
            for (int unit = 0; unit < need[ingredient]; unit++) {
                if (!claim(ingredient, taken, used, have, accepts, new boolean[have.length])) {
                    return null;
                }
            }
        }
        return used;
    }

    /** Finds one more item for an ingredient, moving an earlier claim to another slot if that frees one up. */
    private static boolean claim(int ingredient, int[][] taken, int[] used, int[] have, BiPredicate<Integer, Integer> accepts,
            boolean[] tried) {
        for (int slot = 0; slot < have.length; slot++) {
            if (tried[slot] || have[slot] == 0 || !accepts.test(ingredient, slot)) {
                continue;
            }
            tried[slot] = true;
            if (used[slot] < have[slot]) {
                used[slot]++;
                taken[ingredient][slot]++;
                return true;
            }
            for (int other = 0; other < taken.length; other++) {
                if (taken[other][slot] > 0 && claim(other, taken, used, have, accepts, tried)) {
                    taken[other][slot]--;
                    taken[ingredient][slot]++;
                    return true;
                }
            }
        }
        return false;
    }
}
