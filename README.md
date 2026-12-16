<div align="center">

# Stop Spawn Kills

**Highly configurable, per-world randomized first-spawn protection for Paper and Folia.**

[![Platforms](https://img.shields.io/badge/platform-Paper%20%7C%20Folia-2ea44f)](https://papermc.io/)
[![Minecraft](https://img.shields.io/badge/Minecraft-26.4-blue)](https://papermc.io/)
[![License](https://img.shields.io/badge/license-GPL--3.0-blue)](LICENSE)

</div>

Stop Spawn Kills (SSK) assigns players a configurable, random surface location the first time they enter each enabled world. It never globally replaces world spawn or overrides death respawns.

## Features

- Independent first-entry history for every player and world.
- Circle and square distributions with configurable center and radius.
- Per-world search attempts, vertical limits, and spawn exclusion radius.
- Configurable hazard, fluid, leaf, biome, and block filters.
- Optional sky-access requirement and randomized player facing direction.
- Configurable join/world-change processing delay.
- Per-world message overrides.
- Persistent UUID-based history and an admin reset command.
- Startup/reload configuration validation warns about invalid materials, biomes, radius ranges, and Y limits.
- Explicit world allow-list keeps lobbies and hubs untouched by default.

## Requirements

- Paper 26.4
- Java 25

## Installation

1. On Windows, double-click `build.bat` or run `./gradlew.bat clean build` in PowerShell. On Linux/macOS, run `./gradlew clean build`.
2. Place `build/libs/StopSpawnKills-1.0.0.jar` in the backend server's `plugins` directory.
3. Start the server once.
4. Edit `plugins/StopSpawnKills/config.yml`.
5. Restart or run `/ssk reload`.

## Configuration

All options are per world unless noted otherwise. Worlds absent from `worlds` or set to `enabled: false` are ignored.

```yaml
worlds:
  world:
    enabled: true
    center:
      x: 0
      z: 0
    shape: CIRCLE
    min-radius: 1000
    max-radius: 10000
    min-distance-from-world-spawn: 0
    randomize-yaw: true
    safe-location:
      max-attempts: 120
      min-y: -64
      max-y: 320
      avoid-water: true
      avoid-lava: true
      avoid-fire: true
      avoid-damaging-blocks: true
      avoid-leaves: false
      require-sky-access: false
      blocked-blocks: []
      blocked-biomes: []

teleport-delay-ticks: 2

messages:
  prefix: '&8[&6SSK&8] &r'
  randomized: '&aYou have been placed at a random location.'
  no-safe-location: '&cCould not find a safe spawn location.'
```

### Option reference

| Option | Description |
| --- | --- |
| `center.x / center.z` | Center of the random search area. |
| `shape` | `CIRCLE` or `SQUARE`. |
| `min-radius / max-radius` | Inner and outer search radius in blocks. |
| `min-distance-from-world-spawn` | Reject candidates too close to the world's vanilla spawn. |
| `randomize-yaw` | Randomize the direction the player faces. |
| `safe-location.max-attempts` | Maximum candidates checked per spawn request. |
| `safe-location.min-y / max-y` | Allowed surface height range. |
| `avoid-water / avoid-lava / avoid-fire` | Reject these hazards in the floor/player space. |
| `avoid-damaging-blocks` | Reject common damaging blocks. |
| `avoid-leaves` | Reject leaf blocks around the spawn position. |
| `require-sky-access` | Reject locations with a non-passable block above them. |
| `blocked-blocks` | Additional Bukkit Material names to reject. |
| `blocked-biomes` | Bukkit Biome names to reject. |
| `teleport-delay-ticks` | Global delay before first-entry checks (1–200 ticks). |

Circle sampling is uniform by area in an annulus. Square sampling uses `max-radius` as the half-width and still enforces `min-radius`.

### Per-world messages

Override either message for an individual world:

```yaml
worlds:
  world:
    messages:
      randomized: '&aWelcome! Your protected starting point is ready.'
      no-safe-location: '&cNo safe location was found in this world.'
```

Colors use the legacy `&` color codes.

## Commands

| Command | Description |
| --- | --- |
| `/ssk` | Show command help. |
| `/ssk reload` | Reload configuration. |
| `/ssk info` | Show settings for your current world. |
| `/ssk setworld` | Add and enable the current world with safe defaults. |
| `/ssk test [player]` | Teleport a player to a test location without changing history. |
| `/ssk reset <player> [world]` | Reset first-entry history for an online player. |

All commands require `ssk.admin`, which defaults to operators.

## Compatibility

Only explicitly enabled worlds are affected. Keep lobby, hub, minigame, and event worlds disabled. SSK does not change global spawn or death respawn behavior. First-entry checks are delayed to allow other plugins to finish immediate world-management teleports.

## Platform compatibility

| Platform | Support | Installation |
| --- | --- | --- |
| Paper | Supported | Install the SSK JAR in `plugins/`. |
| Folia | Folia-aware scheduler and region access implementation | Install the same SSK JAR in `plugins/`. Test on your exact Folia build before production use. |
| Purpur / Pufferfish and other Paper API forks | Expected to work where the matching Paper API is preserved | Install the same SSK JAR and check the fork's compatibility notes. |\n| Spigot / Bukkit | Not supported | SSK uses Paper scheduler and teleport APIs. |
| Velocity | Not a standalone target | Install SSK on the Paper/Folia backend server(s) behind Velocity. |

### Why Velocity needs a backend plugin

Velocity is a proxy. It manages player connections and server routing, but it does not own Minecraft worlds, chunks, block states, or surface locations. Random safe-spawn selection must therefore run on the backend Paper/Folia server. SSK works behind Velocity when installed on the backend; installing the Bukkit/Paper JAR into the Velocity proxy itself will not work.

The Folia implementation uses entity scheduling for player tasks, region scheduling for candidate block inspection, global scheduling for world-wide metadata, and asynchronous teleports. The `folia-supported: true` declaration is included because the code has been adapted for those execution contexts. Runtime testing on a real Folia server is still required before treating a particular build as production-verified.

## Data

First-entry history is stored in `plugins/StopSpawnKills/player-data.yml`, keyed by player UUID and world UUID. Keep this file when updating the plugin.

## Links

- [GitHub](https://github.com/DuckyCashy/Stop-Spawn-kills)
- [Modrinth](https://modrinth.com/project/stopspawnkills)
