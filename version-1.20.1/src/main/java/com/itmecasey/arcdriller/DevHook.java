package com.itmecasey.arcdriller;

/** Lets a loader start the dev checks when the build carries them (-PdevTools); release jars have none. */
public final class DevHook {
    private DevHook() {
    }

    public static void install(boolean client) {
        try {
            Class.forName("com.itmecasey.arcdriller.dev.DevEntry").getMethod("install", boolean.class).invoke(null, client);
        } catch (ClassNotFoundException absent) {
            // a release build has no dev tools
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("The dev checks failed to start", e);
        }
    }
}
