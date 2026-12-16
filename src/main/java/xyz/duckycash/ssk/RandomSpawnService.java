package xyz.duckycash.ssk;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.ConfigurationSection;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

final class RandomSpawnService {
    private final SSKPlugin plugin;

    RandomSpawnService(SSKPlugin plugin) {
        this.plugin = plugin;
    }

    Location findSafeLocation(World world) {
        String base = "worlds." + world.getName() + ".";
        int minRadius = Math.max(0, plugin.getConfig().getInt(base + "min-radius", 1000));
        int maxRadius = Math.max(minRadius, plugin.getConfig().getInt(base + "max-radius", 10000));
        int attempts = Math.max(1, Math.min(1000, plugin.getConfig().getInt(base + "safe-location.max-attempts", 80)));
        String shape = plugin.getConfig().getString(base + "shape", "CIRCLE").toUpperCase(Locale.ROOT);

        for (int attempt = 0; attempt < attempts; attempt++) {
            int x;
            int z;
            if (shape.equals("SQUARE")) {
                x = ThreadLocalRandom.current().nextInt(-maxRadius, maxRadius + 1);
                z = ThreadLocalRandom.current().nextInt(-maxRadius, maxRadius + 1);
                if (Math.hypot(x, z) < minRadius) continue;
            } else {
                double angle = ThreadLocalRandom.current().nextDouble(0.0, Math.PI * 2.0);
                double radius = Math.sqrt(ThreadLocalRandom.current().nextDouble(
                        (double) minRadius * minRadius, (double) maxRadius * maxRadius + 1.0));
                x = (int) Math.round(Math.cos(angle) * radius);
                z = (int) Math.round(Math.sin(angle) * radius);
            }

            Location borderCheck = new Location(world, x + 0.5, world.getMinHeight(), z + 0.5);
            if (!world.getWorldBorder().isInside(borderCheck)) continue;

            Block floor = world.getHighestBlockAt(x, z);
            Block feet = floor.getRelative(BlockFace.UP);
            Block head = feet.getRelative(BlockFace.UP);
            if (!isSafe(floor, feet, head, base)) continue;

            Location result = new Location(world, x + 0.5, floor.getY() + 1.0, z + 0.5);
            result.setYaw(ThreadLocalRandom.current().nextFloat() * 360.0f);
            result.setPitch(0.0f);
            return result;
        }
        return null;
    }

    private boolean isSafe(Block floor, Block feet, Block head, String base) {
        if (!floor.getType().isSolid() || !feet.isPassable() || !head.isPassable()) return false;

        ConfigurationSection settings = plugin.getConfig().getConfigurationSection(base + "safe-location");
        boolean avoidWater = settings == null || settings.getBoolean("avoid-water", true);
        boolean avoidLava = settings == null || settings.getBoolean("avoid-lava", true);
        boolean avoidFire = settings == null || settings.getBoolean("avoid-fire", true);
        boolean avoidDamaging = settings == null || settings.getBoolean("avoid-damaging-blocks", true);

        if (avoidWater && (isWater(floor.getType()) || isWater(feet.getType()) || isWater(head.getType()))) return false;
        if (avoidLava && (floor.isLiquid() || feet.isLiquid() || head.isLiquid())) return false;
        if (avoidFire && (isFire(floor.getType()) || isFire(feet.getType()) || isFire(head.getType()))) return false;
        if (avoidDamaging && (isDamaging(floor.getType()) || isDamaging(feet.getType()) || isDamaging(head.getType()))) return false;
        return true;
    }

    private boolean isWater(Material material) {
        return material == Material.WATER;
    }

    private boolean isFire(Material material) {
        return material == Material.FIRE || material == Material.SOUL_FIRE;
    }

    private boolean isDamaging(Material material) {
        return switch (material) {
            case CACTUS, SWEET_BERRY_BUSH, MAGMA_BLOCK, CAMPFIRE, SOUL_CAMPFIRE,
                    WITHER_ROSE, POWDER_SNOW -> true;
            default -> false;
        };
    }
}
