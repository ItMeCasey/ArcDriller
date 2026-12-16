package com.itmecasey.arcdriller;

import java.util.ArrayList;
import java.util.List;

/**
 * What the mod registers, by name. Kept apart from {@link ModContent} because it must be readable while the mod starts,
 * before blocks and items may be built. The self test checks that the two agree.
 */
public final class Names {
    public static final List<String> SOUNDS = List.of("beam_hum", "dock_hum", "block_pop", "assembly_table");
    public static final List<String> BLOCKS = List.of("charging_station", "assembly_table", "generator", "wireless_charger");
    public static final List<String> PARTS = List.of("copper_coil", "quartz_lens", "insulated_casing", "arc_exciter", "flux_resonator",
            "capacitor_bank_cell", "singularity_lens", "cryo_coil", "drill_chassis", "pistol_grip", "trigger_assembly", "power_conduit",
            "control_board", "emitter_barrel", "focusing_prongs", "emitter_head", "grip_assembly", "power_pack");
    public static final List<String> TIERED_AUGMENTS = List.of("speed", "fortune", "capacity", "range", "width", "height", "depth",
            "efficiency");
    public static final List<String> SINGLE_AUGMENTS = List.of("silk_touch", "auto_smelt");
    /** Every augment, in the order the item model reads their tiers. */
    public static final List<String> AUGMENTS = augments();
    public static final List<String> ITEMS = items();

    private Names() {
    }

    private static List<String> augments() {
        List<String> names = new ArrayList<>(TIERED_AUGMENTS);
        names.addAll(SINGLE_AUGMENTS);
        return List.copyOf(names);
    }

    private static List<String> items() {
        List<String> names = new ArrayList<>(List.of("arc_drill"));
        for (int tier = 1; tier <= DrillRules.BATTERY_TIERS; tier++) {
            names.add(tier == 1 ? "battery_pack" : "battery_pack_" + tier);
        }
        names.addAll(BLOCKS);
        names.addAll(PARTS);
        TIERED_AUGMENTS.forEach(augment -> names.add(augment + "_upgrade"));
        SINGLE_AUGMENTS.forEach(augment -> names.add(augment + "_upgrade"));
        names.add("parallel_upgrade");
        return List.copyOf(names);
    }
}
