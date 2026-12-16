package xyz.duckycash.ssk;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/** Reports configuration mistakes without preventing the plugin from starting. */
final class WorldConfigValidator {
    private final JavaPlugin plugin;

    WorldConfigValidator(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    void validate() {
        ConfigurationSection worlds = plugin.getConfig().getConfigurationSection("worlds");
        if (worlds == null) {
            plugin.getLogger().warning("No 'worlds' section exists. SSK will not affect any worlds.");
            return;
        }

        Set<String> biomeNames = Arrays.stream(Biome.values())
                .map(biome -> biome.name().toUpperCase(Locale.ROOT))
                .collect(Collectors.toSet());

        for (String worldName : worlds.getKeys(false)) {
            String path = "worlds." + worldName + ".";
            if (!plugin.getConfig().getBoolean(path + "enabled", false)) continue;

            int minRadius = plugin.getConfig().getInt(path + "min-radius", 0);
            int maxRadius = plugin.getConfig().getInt(path + "max-radius", 0);
            if (minRadius < 0 || maxRadius < minRadius) {
                plugin.getLogger().warning("Invalid radius range for world '" + worldName + "'. max-radius must be >= min-radius >= 0.");
            }

            String shape = plugin.getConfig().getString(path + "shape", "CIRCLE");
            if (SpawnShape.from(shape).name().equals("CIRCLE") && shape != null
                    && !shape.equalsIgnoreCase("CIRCLE") && !shape.equalsIgnoreCase("SQUARE")) {
                plugin.getLogger().warning("Unknown shape '" + shape + "' in world '" + worldName + "'. Using CIRCLE.");
            }

            ConfigurationSection safe = plugin.getConfig().getConfigurationSection(path + "safe-location");
            if (safe == null) continue;

            World loadedWorld = plugin.getServer().getWorld(worldName);
            int minY = safe.getInt("min-y", loadedWorld == null ? -64 : loadedWorld.getMinHeight());
            int maxY = safe.getInt("max-y", loadedWorld == null ? 320 : loadedWorld.getMaxHeight() - 1);
            if (minY > maxY) {
                plugin.getLogger().warning("Invalid safe-location Y range for world '" + worldName + "': min-y exceeds max-y.");
            }

            for (String block : safe.getStringList("blocked-blocks")) {
                if (Material.matchMaterial(block) == null) {
                    plugin.getLogger().warning("Unknown blocked block '" + block + "' in world '" + worldName + "'.");
                }
            }
            for (String biome : safe.getStringList("blocked-biomes")) {
                if (!biomeNames.contains(biome.toUpperCase(Locale.ROOT))) {
                    plugin.getLogger().warning("Unknown blocked biome '" + biome + "' in world '" + worldName + "'.");
                }
            }
        }
    }
}
