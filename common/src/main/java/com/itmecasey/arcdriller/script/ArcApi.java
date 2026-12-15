package com.itmecasey.arcdriller.script;

import com.itmecasey.arcdriller.DrillRules;
import com.itmecasey.arcdriller.Upgrades;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * What scripts see as {@code ArcDriller}: events and read-only values. Recipes are datapack JSON of type
 * {@code arcdriller:assembly}, so scripts add and remove them with their own recipe events.
 */
public final class ArcApi {
    /** Reads the running world; the game code installs it while a server runs. */
    public interface Reader {
        Map<String, Object> dockAt(String dimension, int x, int y, int z);

        Map<String, Object> heldDrill(String player);

        Map<String, Object> generatorAt(String dimension, int x, int y, int z);
    }

    private static volatile Reader reader;

    /** Which scripts this object was handed to; their listeners are dropped together on reload. */
    private final String owner;

    ArcApi(String owner) {
        this.owner = owner;
    }

    public static void read(Reader r) {
        reader = r;
    }

    public void on(String event, Consumer<ScriptEvents.Event> listener) {
        ScriptEvents.on(owner, event, listener);
    }

    /** Drops the listeners these scripts registered. */
    public void clearListeners() {
        ScriptEvents.clear(owner);
    }

    /** Every augment and the highest level it goes to. */
    public Map<String, Integer> augments() {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (String name : new String[] {"speed", "capacity", "efficiency", "fortune", "width", "height", "depth", "range"}) {
            out.put(name, 5);
        }
        out.put("silk_touch", 1);
        out.put("auto_smelt", 1);
        return out;
    }

    /** What a drill with these augment levels does: capacity, range, width, height, depth, fortune, energyPerBlock. */
    public Map<String, Object> statsFor(Map<String, ? extends Number> augments) {
        Map<String, Integer> levels = new LinkedHashMap<>();
        augments.forEach((name, level) -> levels.put(name, level.intValue()));
        return stats(new Upgrades(levels));
    }

    public static Map<String, Object> stats(Upgrades upgrades) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("capacity", upgrades.capacity());
        out.put("range", upgrades.range());
        out.put("width", upgrades.width());
        out.put("height", upgrades.height());
        out.put("depth", upgrades.depth());
        out.put("fortune", upgrades.fortune());
        out.put("energyPerBlock", upgrades.energyPerBlock());
        return out;
    }

    public int stationCapacity() {
        return DrillRules.STATION_CAPACITY;
    }

    /** The Charging Station at a position: energy, item, itemEnergy, itemCapacity. Null when there is none loaded there. */
    public Map<String, Object> dockAt(String dimension, int x, int y, int z) {
        Reader r = reader;
        return r == null ? null : r.dockAt(dimension, x, y, z);
    }

    /** The Arc Generator at a position: energy, capacity, rate (FE a tick), burning. Null when there is none loaded there. */
    public Map<String, Object> generatorAt(String dimension, int x, int y, int z) {
        Reader r = reader;
        return r == null ? null : r.generatorAt(dimension, x, y, z);
    }

    /** The drill a player holds: energy, augments, safeMining, volume, filter, and the stats. Null when they hold none. */
    public Map<String, Object> heldDrill(String player) {
        Reader r = reader;
        return r == null ? null : r.heldDrill(player);
    }
}
