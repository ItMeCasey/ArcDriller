package com.itmecasey.arcdriller.script;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ScriptApiTest {
    @Test
    void listenersHearTheirEventAndReloadDropsOnlyTheirOwn() {
        List<String> heard = new ArrayList<>();
        ArcApi server = new ArcApi("SERVER");
        ArcApi startup = new ArcApi("STARTUP");
        server.on("mined", e -> heard.add("server " + e.count()));
        startup.on("mined", e -> heard.add("startup " + e.count()));
        server.on("mined", e -> {
            throw new IllegalStateException("a broken script");
        });
        ScriptEvents.fire(new ScriptEvents.Event("mined", "Steve", "minecraft:overworld", 0, 0, 0, "", 3, List.of()));
        assertEquals(List.of("server 3", "startup 3"), heard);
        ScriptEvents.clear("SERVER");
        heard.clear();
        ScriptEvents.fire(new ScriptEvents.Event("mined", "Steve", "minecraft:overworld", 0, 0, 0, "", 4, List.of()));
        assertEquals(List.of("startup 4"), heard);
        startup.clearListeners();
        assertFalse(ScriptEvents.heard("mined"));
        assertThrows(IllegalArgumentException.class, () -> server.on("mine", e -> { }));
    }

    @Test
    void statsFollowTheAugments() {
        ArcApi api = new ArcApi("SERVER");
        assertEquals(10, api.augments().size());
        assertEquals(5, api.statsFor(Map.of("width", 4.0)).get("width"));
        assertEquals(1, api.statsFor(Map.of()).get("width"));
    }

    @Test
    void theKubeHelperIsWrittenOnceAndKept(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("kubejs/startup_scripts/arcdriller.js");
        assertTrue(KubeJsBridge.writeHelper(dir));
        assertEquals(KubeJsBridge.SCRIPT, Files.readString(file));
        Files.writeString(file, "mine");
        assertTrue(KubeJsBridge.writeHelper(dir));
        assertEquals("mine", Files.readString(file));
    }

    @Test
    void withoutTheScriptModsNothingInstalls(@TempDir Path dir) {
        assertFalse(ModJsBridge.install());
        assertFalse(KubeJsBridge.install(dir));
    }
}
