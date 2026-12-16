package xyz.duckycash.ssk;

import org.bukkit.World;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

/** Immutable, validated settings snapshot for one world. */
record SpawnSettings(
        int minRadius,
        int maxRadius,
        int centerX,
        int centerZ,
        SpawnShape shape,
        int maxAttempts,
        int minY,
        int maxY,
        int minSpawnDistance,
        boolean avoidWater,
        boolean avoidLava,
        boolean avoidFire,
        boolean avoidDamagingBlocks,
        boolean avoidLeaves,
        boolean requireSkyAccess,
        boolean randomizeYaw,
        List<String> blockedBiomes,
        List<String> blockedBlocks
) {
    static SpawnSettings load(JavaPlugin plugin, World world) {
        String worldName = world.getName();
        String path = "worlds." + worldName + ".";
        String safePath = path + "safe-location.";

        int minRadius = Math.max(0, Math.min(29_999_984, plugin.getConfig().getInt(path + "min-radius", 1000)));
        int maxRadius = Math.max(minRadius, Math.min(29_999_984, plugin.getConfig().getInt(path + "max-radius", 10000)));
        int centerX = Math.max(-29_999_984, Math.min(29_999_984, plugin.getConfig().getInt(path + "center.x", 0)));
        int centerZ = Math.max(-29_999_984, Math.min(29_999_984, plugin.getConfig().getInt(path + "center.z", 0)));
        return new SpawnSettings(
                minRadius,
                maxRadius,
                centerX,
                centerZ,
                SpawnShape.from(plugin.getConfig().getString(path + "shape", "CIRCLE")),
                Math.max(1, Math.min(5000, plugin.getConfig().getInt(safePath + "max-attempts", 120))),
                plugin.getConfig().getInt(safePath + "min-y", world.getMinHeight()),
                plugin.getConfig().getInt(safePath + "max-y", world.getMaxHeight() - 1),
                Math.max(0, plugin.getConfig().getInt(path + "min-distance-from-world-spawn", 0)),
                plugin.getConfig().getBoolean(safePath + "avoid-water", true),
                plugin.getConfig().getBoolean(safePath + "avoid-lava", true),
                plugin.getConfig().getBoolean(safePath + "avoid-fire", true),
                plugin.getConfig().getBoolean(safePath + "avoid-damaging-blocks", true),
                plugin.getConfig().getBoolean(safePath + "avoid-leaves", false),
                plugin.getConfig().getBoolean(safePath + "require-sky-access", false),
                plugin.getConfig().getBoolean(path + "randomize-yaw", true),
                plugin.getConfig().getStringList(safePath + "blocked-biomes").stream().map(String::toUpperCase).toList(),
                plugin.getConfig().getStringList(safePath + "blocked-blocks").stream().map(String::toUpperCase).toList()
        );
    }
}
