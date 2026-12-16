package xyz.duckycash.ssk;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Biome;
import org.bukkit.block.BlockState;
import org.bukkit.World;

import java.util.Locale;

final class SafeLocationValidator {
    boolean isSafe(World world, Block floor, SpawnSettings settings) {
        Block feet = floor.getRelative(BlockFace.UP);
        Block head = feet.getRelative(BlockFace.UP);

        if (!floor.getType().isSolid() || !feet.isPassable() || !head.isPassable()) return false;
        if (floor.getY() < settings.minY() || floor.getY() > settings.maxY()) return false;

        if (settings.avoidWater() && (isWater(floor.getType()) || isWater(feet.getType()) || isWater(head.getType()))) return false;
        if (settings.avoidLava() && (floor.isLiquid() || feet.isLiquid() || head.isLiquid())) return false;
        if (settings.avoidFire() && (isFire(floor.getType()) || isFire(feet.getType()) || isFire(head.getType()))) return false;
        if (settings.avoidDamagingBlocks() && (isDamaging(floor.getType()) || isDamaging(feet.getType()) || isDamaging(head.getType()))) return false;
        if (settings.avoidLeaves() && (isLeaves(floor.getType()) || isLeaves(feet.getType()) || isLeaves(head.getType()))) return false;

        if (isBlocked(settings, floor.getType()) || isBlocked(settings, feet.getType()) || isBlocked(settings, head.getType())) return false;
        String biome = world.getBiome(floor.getLocation()).name();
        if (settings.blockedBiomes().contains(biome)) return false;

        if (settings.requireSkyAccess()) {
            for (int y = floor.getY() + 1; y < world.getMaxHeight(); y++) {
                if (!world.getBlockAt(floor.getX(), y, floor.getZ()).isPassable()) return false;
            }
        }
        return true;
    }

    private boolean isBlocked(SpawnSettings settings, Material material) {
        return settings.blockedBlocks().contains(material.name());
    }

    private boolean isWater(Material material) {
        return material == Material.WATER;
    }

    private boolean isFire(Material material) {
        return material == Material.FIRE || material == Material.SOUL_FIRE;
    }

    private boolean isLeaves(Material material) {
        return material.name().endsWith("_LEAVES") || material == Material.MANGROVE_ROOTS;
    }

    private boolean isDamaging(Material material) {
        return switch (material) {
            case CACTUS, SWEET_BERRY_BUSH, MAGMA_BLOCK, CAMPFIRE, SOUL_CAMPFIRE,
                    WITHER_ROSE, POWDER_SNOW, POINTED_DRIPSTONE -> true;
            default -> false;
        };
    }
}
