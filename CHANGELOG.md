# Changelog

## 1.2.0

- Added Forge, NeoForge and Quilt builds for Minecraft 1.21.9–1.21.11 and 26.1–26.4.1.
- Editor labels fall back to English on Quilt, which does not load mod resources without QSL.

## 1.1.0

- Added Fabric builds for Minecraft 1.19.4, 1.21.9–1.21.11 and 26.1–26.4.1.
- Moved the Properties button to Multiplayer Options in 26.2 and World Options in 26.3+.
- Applied `server-port` immediately on 26.2+ and preserved ports typed directly in the LAN screen.
- Fixed the missing Mixin bootstrap when running Forge 1.12.2 without other mods.
- Preserved world difficulty and refreshed parsed server properties when closing the editor on older releases.
- Fixed invalid numeric input crashing the editor and stopped logging property values while typing.
- Kept singleplayer behaviour (flying, player limit, operator level, chat keys, world name) for new worlds.
- Fixed `white-list` locking the host out on 1.21.9+, and hid settings that have no effect there.
- Fixed hardcore and difficulty being overridden on 1.12.2, and buttons hidden behind the list on 1.19.4–1.20.2.
- Made `max-players` and `white-list` work on every version since 1.19.4. The whitelist is read from `whitelist.json` in the game directory.
- Fixed hybrid mode, `server-port` and the server list `motd` on 1.12.2.
- Fixed players sometimes being disconnected while joining a LAN world on Forge 1.12.2 when the host is under load.
- Preserved manually entered LAN ports when returning from Properties on 1.19.4–1.21.8.
- An invalid number in the editor now keeps the previous value.
- Corrected loader metadata and restored Forge, NeoForge and Quilt builds for 1.20.4.

## 1.0.1

Added support for 1.21.6
