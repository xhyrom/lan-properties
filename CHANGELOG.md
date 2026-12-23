# Changelog

## 1.1.0

- Added a Fabric build for Minecraft 1.19.4.
- Fixed the missing Mixin bootstrap when running Forge 1.12.2 without other mods.
- Preserved world difficulty and refreshed parsed server properties when closing the editor on older releases.
- Fixed invalid numeric input crashing the editor and stopped logging property values while typing.
- Kept singleplayer behaviour (flying, player limit, operator level, chat keys, world name) for new worlds.
- Fixed hardcore and difficulty being overridden on 1.12.2, and buttons hidden behind the list on 1.19.4–1.20.2.
- Made `max-players` and `white-list` work on 1.19.4–1.21.8. The whitelist is read from `whitelist.json` in the game directory.
- Fixed hybrid mode, `server-port` and the server list `motd` on 1.12.2.
- Fixed players sometimes being disconnected while joining a LAN world on Forge 1.12.2 when the host is under load.
- Preserved manually entered LAN ports when returning from Properties on 1.19.4–1.21.8.
- An invalid number in the editor now keeps the previous value.
- Corrected loader metadata and restored Forge, NeoForge and Quilt builds for 1.20.4.

## 1.0.1

Added support for 1.21.6
