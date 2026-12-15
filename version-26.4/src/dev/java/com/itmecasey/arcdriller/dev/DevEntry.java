package com.itmecasey.arcdriller.dev;

/** Starts the dev checks when the build has them (-PdevTools) and they were asked for. Every loader calls this by reflection. */
public final class DevEntry {
    private DevEntry() {
    }

    public static void install(boolean client) throws ReflectiveOperationException {
        if (Boolean.getBoolean("arcdriller.selftest")) {
            SelfTest.install();
        }
        if (client && System.getenv("ARCDRILLER_SHOTS") != null) {
            ShotTour.install();
        }
        if (client && System.getenv("ARCDRILLER_PLAY") != null) {
            PlayWorld.install();
        }
        if (client && System.getenv("ARCDRILLER_VIEWER") != null) {
            PlayWorld.install();
            if ("ui".equals(System.getenv("ARCDRILLER_VIEWER"))) {
                ScreenShot.install();
            } else {
                ViewerShot.install();
            }
        }
    }
}
