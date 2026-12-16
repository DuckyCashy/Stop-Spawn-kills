package xyz.duckycash.ssk;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.block.Block;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

/**
 * Searches for a safe spawn without assuming a single server thread.
 * Global metadata is read on the global scheduler; candidate block data is
 * inspected on the region that owns each candidate.
 */
final class RandomSpawnService {
    private final SSKPlugin plugin;
    private final SafeLocationValidator validator = new SafeLocationValidator();

    RandomSpawnService(SSKPlugin plugin) {
        this.plugin = plugin;
    }

    void findSafeLocation(World world, Consumer<Location> callback) {
        SpawnSettings settings = SpawnSettings.load(plugin, world.getName());
        plugin.getServer().getGlobalRegionScheduler().execute(plugin, () -> {
            Location spawn = world.getSpawnLocation();
            WorldBorder border = world.getWorldBorder();
            Location borderCenter = border.getCenter();
            new Search(world, settings, spawn.getBlockX(), spawn.getBlockZ(),
                    borderCenter.getX(), borderCenter.getZ(), border.getSize(), callback).next();
        });
    }

    private final class Search {
        private final World world;
        private final SpawnSettings settings;
        private final int spawnX;
        private final int spawnZ;
        private final double borderCenterX;
        private final double borderCenterZ;
        private final double borderSize;
        private final Consumer<Location> callback;
        private int attempts;

        private Search(World world, SpawnSettings settings, int spawnX, int spawnZ,
                       double borderCenterX, double borderCenterZ, double borderSize,
                       Consumer<Location> callback) {
            this.world = world;
            this.settings = settings;
            this.spawnX = spawnX;
            this.spawnZ = spawnZ;
            this.borderCenterX = borderCenterX;
            this.borderCenterZ = borderCenterZ;
            this.borderSize = borderSize;
            this.callback = callback;
        }

        private void next() {
            ThreadLocalRandom random = ThreadLocalRandom.current();
            int x;
            int z;
            while (true) {
                if (attempts++ >= settings.maxAttempts()) {
                    callback.accept(null);
                    return;
                }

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

                double halfBorder = borderSize / 2.0;
                double blockCenterX = x + 0.5;
                double blockCenterZ = z + 0.5;
                if (blockCenterX < borderCenterX - halfBorder || blockCenterX > borderCenterX + halfBorder
                        || blockCenterZ < borderCenterZ - halfBorder || blockCenterZ > borderCenterZ + halfBorder) continue;

                if (settings.minSpawnDistance() > 0
                        && Math.hypot(x - spawnX, z - spawnZ) < settings.minSpawnDistance()) continue;

                break;
            }

            Location candidate = new Location(world, x + 0.5, world.getMinHeight(), z + 0.5);
            int candidateX = x;
            int candidateZ = z;
            plugin.getServer().getRegionScheduler().execute(plugin, candidate, () -> inspect(candidateX, candidateZ));
        }

        private void inspect(int x, int z) {
            ThreadLocalRandom random = ThreadLocalRandom.current();
            Block floor = world.getHighestBlockAt(x, z);
            if (!validator.isSafe(world, floor, settings)) {
                next();
                return;
            }

            Location result = new Location(world, x + 0.5, floor.getY() + 1.0, z + 0.5);
            result.setYaw(settings.randomizeYaw() ? random.nextFloat() * 360.0f : 0.0f);
            result.setPitch(0.0f);
            callback.accept(result);
        }
    }
}
