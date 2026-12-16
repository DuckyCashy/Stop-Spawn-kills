<div align="center">

# Stop Spawn Kills

**A configurable, per-world randomized first-spawn plugin for Paper.**

[![Platform](https://img.shields.io/badge/platform-Paper-2ea44f)](https://papermc.io/)
[![Minecraft](https://img.shields.io/badge/Minecraft-26.4-blue)](https://papermc.io/)
[![License](https://img.shields.io/badge/license-GPL--3.0-blue)](LICENSE)

</div>

Stop Spawn Kills (SSK) prevents predictable first-spawn locations by assigning players a random, safe surface location the first time they enter each configured world.

## Features

- Random first spawn tracked independently for every world.
- Circle or square spawn distributions with configurable minimum and maximum radii.
- Safe surface checks for player space, liquids, fire, and common damaging blocks.
- Explicit per-world allow-list: worlds not enabled are untouched.
- Persistent player/world history using UUIDs, so world renames do not reset history.
- Admin commands to reload, inspect, enable, and test random spawning.
- Existing players are not moved again after their first successful random spawn in a world.

## Requirements

- Paper 26.4
- Java 25

## Installation

1. Build with `gradle build`.
2. Put `build/libs/StopSpawnKills-1.0.0.jar` in the server's `plugins` folder.
3. Start the server once to generate `plugins/StopSpawnKills/config.yml`.
4. Edit the `worlds` section to choose which worlds SSK should manage.
5. Restart or run `/ssk reload`.

## Configuration

Only configured worlds are affected. The default enables random first spawns in a world named `world`; lobby and hub worlds remain untouched unless explicitly enabled.

```yaml
worlds:
  world:
    enabled: true
    min-radius: 1000
    max-radius: 10000
    shape: CIRCLE # CIRCLE or SQUARE
    safe-location:
      max-attempts: 80
      avoid-water: true
      avoid-lava: true
      avoid-fire: true
      avoid-damaging-blocks: true
```

`CIRCLE` chooses locations uniformly by area inside a circular ring around X=0, Z=0. `SQUARE` chooses X/Z within a square whose half-width is `max-radius`, while respecting the minimum radial distance.

To enable the current world in-game, run `/ssk setworld`. This adds it to the configuration with safe defaults.

## Commands

| Command | Description | Permission |
| --- | --- | --- |
| `/ssk` | Show help | `ssk.admin` |
| `/ssk reload` | Reload configuration | `ssk.admin` |
| `/ssk info` | Show settings for your current world | `ssk.admin` |
| `/ssk setworld` | Enable random first spawns in your current world | `ssk.admin` |
| `/ssk test [player]` | Test a random location without changing first-entry history | `ssk.admin` |

`ssk.admin` defaults to operators.

## Compatibility

SSK uses an explicit per-world allow-list. It does not replace the server's global spawn point, change respawn locations, or act in disabled worlds. First-entry checks are deferred by one server tick so other plugins can complete immediate join/world-change handling first. Leave the lobby world disabled and enable only the survival/resource worlds that should use random first spawns.

## Data

Successful first entries are stored in `plugins/StopSpawnKills/player-data.yml`, keyed by player UUID and world UUID. Keep this file when updating the plugin.

## Links

- [GitHub](https://github.com/DuckyCashy/Stop-Spawn-kills)
- [Modrinth](https://modrinth.com/project/stopspawnkills)
