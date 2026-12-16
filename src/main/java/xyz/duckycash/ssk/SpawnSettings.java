package xyz.duckycash.ssk;

import org.bukkit.configuration.ConfigurationSection;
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
    static synchronized SpawnSettings load(JavaPlugin plugin, String worldName) {
        String path = "worlds." + worldName + ".";
        ConfigurationSection safe = plugin.getConfig().getConfigurationSection(path + "safe-location");
        if (safe == null) safe = plugin.getConfig().createSection(path + "safe-location");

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
                Math.max(1, Math.min(5000, safe.getInt("max-attempts", 120))),
                safe.getInt("min-y", plugin.getServer().getWorld(worldName) == null ? -64 : plugin.getServer().getWorld(worldName).getMinHeight()),
                safe.getInt("max-y", plugin.getServer().getWorld(worldName) == null ? 320 : plugin.getServer().getWorld(worldName).getMaxHeight() - 1),
                Math.max(0, plugin.getConfig().getInt(path + "min-distance-from-world-spawn", 0)),
                safe.getBoolean("avoid-water", true),
                safe.getBoolean("avoid-lava", true),
                safe.getBoolean("avoid-fire", true),
                safe.getBoolean("avoid-damaging-blocks", true),
                safe.getBoolean("avoid-leaves", false),
                safe.getBoolean("require-sky-access", false),
                plugin.getConfig().getBoolean(path + "randomize-yaw", true),
                safe.getStringList("blocked-biomes").stream().map(String::toUpperCase).toList(),
                safe.getStringList("blocked-blocks").stream().map(String::toUpperCase).toList()
        );
    }
}
