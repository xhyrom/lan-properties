# LAN end-to-end test

HeadlessMC runs two real Minecraft clients with offline accounts on a private Xvfb
display. The host creates a world, checks defaults and manual LAN port input,
edits properties (including an invalid number) and publishes the world. The test
checks the port, server list, offline and hybrid UUIDs, joins with an unmodded
guest, then restarts the host and checks persistence and whitelist enforcement.
Minecraft 1.12.2 lacks the LAN port field, player limit and whitelist.
Quilt is launched through HeadlessMC's Quilt plugin.

On Linux, install Python 3 (standard library only), Xvfb, xdotool, ImageMagick,
Mesa software rendering with EGL (used by Minecraft 26.3+) and x11-xserver-utils. Use Java 25 for HeadlessMC and
pass the game's JDK with `--game-java /path/to/jdk` (repeatable; `JAVA_HOME_*`
is detected automatically). Downloads and the hybrid UUID check need internet
access. Run one test at a time with ports 25601 and 25602 free.

```sh
# Build with JDK 21, then run with Java 25 on PATH.
./gradlew -Ptargets=v26_4 -Ploaders=fabric build collectMods
python3 e2e/run.py --loader fabric --minecraft 26.4.1 --jar build/distributions
python3 e2e/run.py --loader quilt --minecraft 26.4.1 --jar build/distributions
```

`--jar` also accepts an exact jar path. `build/e2e/` (override with `--work`)
holds cached downloads, `screenshots/<loader>-<minecraft>/`, launcher `logs/`
and `players/*/logs/latest.log`. Each run recreates the test player directories.

To cover another release, run its jar locally and add its target, loader and
quoted Minecraft version to the `e2e` matrix in `.github/workflows/build.yml`.
Check the English button labels in `run.py` and login packet format in `protocol.py`
when Minecraft changes them.
