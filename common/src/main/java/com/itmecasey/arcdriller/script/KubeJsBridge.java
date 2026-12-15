package com.itmecasey.arcdriller.script;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.logging.Logger;

/**
 * KubeJS support without compiling against any KubeJS version: when KubeJS is installed, a small startup script puts the API in
 * {@code global.ArcDriller}. An existing file is never overwritten.
 */
public final class KubeJsBridge {
    /** The object KubeJS scripts load. */
    public static final ArcApi API = new ArcApi("KUBEJS");

    static final String SCRIPT = "// Written by Arc Driller. An existing file is never overwritten.\n"
            + "global.ArcDriller = Java.loadClass('com.itmecasey.arcdriller.script.KubeJsBridge').API\n";

    private static final Logger LOG = Logger.getLogger("arcdriller");

    private KubeJsBridge() {
    }

    public static boolean install(Path gameDir) {
        try {
            Class.forName("dev.latvian.mods.kubejs.KubeJS", false, KubeJsBridge.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
        return writeHelper(gameDir);
    }

    static boolean writeHelper(Path gameDir) {
        Path file = gameDir.resolve("kubejs").resolve("startup_scripts").resolve("arcdriller.js");
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, SCRIPT, StandardOpenOption.CREATE_NEW);
        } catch (FileAlreadyExistsException e) {
            return true;
        } catch (IOException e) {
            LOG.warning("Arc Driller: could not write the KubeJS helper script: " + e);
            return false;
        }
        return true;
    }
}
