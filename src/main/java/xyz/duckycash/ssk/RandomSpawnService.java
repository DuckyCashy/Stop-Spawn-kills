package xyz.duckycash.ssk;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;

import java.util.concurrent.ThreadLocalRandom;

final class RandomSpawnService {
    private final SSKPlugin plugin;
    private final SafeLocationValidator validator = new SafeLocationValidator();

    RandomSpawnService(SSKPlugin plugin) {
        this.plugin = plugin;
    }

    Location findSafeLocation(World world) {
        SpawnSettings settings = SpawnSettings.load(plugin, world.getName());
        ThreadLocalRandom random = ThreadLocalRandom.current();

        for (int attempt = 0; attempt < settings.maxAttempts(); attempt++) {
            int x;
            int z;
            if (settings.shape() == SpawnShape.SQUARE) {
                x = settings.centerX() + random.nextInt(-settings.maxRadius(), settings.maxRadius() + 1);
                z = settings.centerZ() + random.nextInt(-settings.maxRadius(), settings.maxRadius() + 1);
                if (Math.hypot(x - settings.centerX(), z - settings.centerZ()) < settings.minRadius()) continue;
            } else {
                double angle = random.nextDouble(0.0, Math.PI * 2.0);
                double radius = Math.sqrt(random.nextDouble(
                        (double) settings.minRadius() * settings.minRadius(),
                        (double) settings.maxRadius() * settings.maxRadius() + 1.0));
                x = settings.centerX() + (int) Math.round(Math.cos(angle) * radius);
                z = settings.centerZ() + (int) Math.round(Math.sin(angle) * radius);
            }

            Location borderCheck = new Location(world, x + 0.5, world.getMinHeight(), z + 0.5);
            if (!world.getWorldBorder().isInside(borderCheck)) continue;

            Location worldSpawn = world.getSpawnLocation();
            if (settings.minSpawnDistance() > 0
                    && Math.hypot(x - worldSpawn.getBlockX(), z - worldSpawn.getBlockZ()) < settings.minSpawnDistance()) continue;

            Block floor = world.getHighestBlockAt(x, z);
            if (!validator.isSafe(world, floor, settings)) continue;

            Location result = new Location(world, x + 0.5, floor.getY() + 1.0, z + 0.5);
            result.setYaw(settings.randomizeYaw() ? random.nextFloat() * 360.0f : 0.0f);
            result.setPitch(0.0f);
            return result;
        }
        return null;
    }
}
