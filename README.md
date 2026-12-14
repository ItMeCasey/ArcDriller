# Arc Driller

A Minecraft tech mod: a handheld laser drill that breaks blocks with an electric arc and pulls the drops back in a plasma
stream, and a charging station it docks into.

First target: NeoForge 26.3. License: MIT.

## Build

In `neoforge-26.3` (Java 25):

    ./gradlew build
    ./gradlew test runGameTestServer -PdevTools

The self test ends with `SELFTEST DONE failures=0`. Gradle still reports the run as failed, because the test stops the
GameTest server itself, so read the log line rather than the exit code.

The drill and station textures are placeholders from `scripts/make_assets.py`, which also writes the JSON resources.
