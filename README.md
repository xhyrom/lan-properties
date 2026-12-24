<h1 align="center">
  <img src=".github/logo.png" alt="lan properties thumbnail" width="300">
</h1>

<div align="center">

[![modrinth](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/available/modrinth_vector.svg)](https://modrinth.com/mod/lan-properties)
[![curseforge](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/available/curseforge_vector.svg)](https://curseforge.com/minecraft/mc-mods/lan-properties)
[![github](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/available/github_vector.svg)](https://github.com/xhyrom/lan-properties)

![fabric](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/supported/fabric_vector.svg)
![forge](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/supported/forge_vector.svg)
![neoforge](https://raw.githubusercontent.com/Hyperbole-Devs/vectors/8494ec1ac495cfb481dc7e458356325510933eb0/assets/cozy/supported/neoforge_vector.svg)
![quilt](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/supported/quilt_vector.svg)

[![ko-fi](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/kofi-singular-alt_vector.svg)](https://ko-fi.com/xhyrom)

</div>

**LAN Properties** enhances the vanilla "Open to LAN" interface to provide full control over all server settings, just like in server.properties on a dedicated server.

## What is LAN Properties?

LAN Properties is a mod that gives you access to all server.properties settings when opening your world to LAN, just like on a dedicated server.

## How do I use it?

Install the mod on the client hosting the world. Open **Open to LAN** and click **Properties**. In Minecraft 26.2 the button is in **Multiplayer Options**, and from 26.3 it is in **World Options**. Each world has its own `server.properties` in its save folder. Close the editor to save, then share the world. Some settings take effect the next time you load the world.

`white-list` lets in only the players listed in `whitelist.json` in the game directory, in the same format a dedicated server uses. The host can always join.

### Minecraft versions

- **Fabric:** 1.19.4, 1.20–1.20.6, 1.21–1.21.11, 25w14craftmine, 26.1–26.4.1.
- **Forge:** 1.12–1.12.2, 1.20–1.20.4, 1.21–1.21.11, 26.1–26.4.1.
- **NeoForge:** 1.20.2–1.20.4, 1.21–1.21.11, 26.1–26.4.1.
- **Quilt:** 1.20–1.20.6, 1.21–1.21.11, 26.1–26.4.1.

Choose the jar whose version range includes your game. Fabric builds need Fabric API; those for 1.21.9 and newer also require Fabric Loader 0.20.1 or later. Quilt builds for 1.21.9 and newer need Quilt Loader 0.30.1 or later. Minecraft 26.x uses Java 25. NeoForge builds for 26.4.1 are beta builds of NeoForge.

### Hybrid Mode

LAN Properties introduces an additional property called **`hybrid-mode`**.

When `online-mode` is disabled but `hybrid-mode` is enabled, the server attempts to authenticate players in a "best of both worlds" approach:

- **If an account with the player’s username exists** → The server fetches the official UUID from Mojang’s session servers.
- **If the session servers are unreachable or the username does not belong to a valid account** → The server falls back to using an offline UUID.

This ensures that premium (online) players always keep their correct UUID, while still allowing offline players to join when needed.

## Building

Run the Gradle wrapper with JDK 21. Gradle selects the compilation toolchain for each target (8, 17, 21 or 25). Build a single version group to avoid downloading every loader:

```sh
./gradlew -Ptargets=v26_4 build collectMods
./gradlew -Ptargets=v1_19_4,v1_21_9,v1_21_11 -Ploaders=fabric build collectMods
./gradlew -Ptargets=v1_12 -Ploaders=forge build collectMods
```

`settings.gradle.kts` lists the target keys and loaders. Omit both filters to build the full matrix. `collectMods` replaces `build/distributions/` with the installable jars from the selected targets and checks their mixin resources.

See the [end-to-end test](e2e/README.md) to run a real LAN host and guest on a private display.
