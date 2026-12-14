package com.itmecasey.arcdriller;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class AllocationTest {
    @Test
    void takesAcrossStacks() {
        assertArrayEquals(new int[] {5, 3}, Allocation.plan(new int[] {8}, new int[] {5, 6}, (i, s) -> true));
    }

    @Test
    void refusesWhenShort() {
        assertNull(Allocation.plan(new int[] {8}, new int[] {5, 2}, (i, s) -> true));
    }

    @Test
    void movesAClaimWhenTwoIngredientsWantTheSameItem() {
        // the first takes either slot, the second only the first slot
        assertArrayEquals(new int[] {1, 1}, Allocation.plan(new int[] {1, 1}, new int[] {1, 1}, (i, s) -> i == 0 || s == 0));
    }
}
