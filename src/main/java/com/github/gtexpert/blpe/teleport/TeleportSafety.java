package com.github.gtexpert.blpe.teleport;

import java.util.Locale;

import javax.annotation.Nullable;

import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.border.WorldBorder;

import com.github.gtexpert.blpc.api.util.ClaimQueryUtil;

/**
 * Server-side landing safety checks and random destination search.
 */
public final class TeleportSafety {

    private static final int MIN_Y = 1;
    private static final int MAX_Y = 254;

    private TeleportSafety() {}

    public static boolean isSafeStanding(World world, int bx, int y, int bz) {
        if (y < MIN_Y || y > MAX_Y) return false;
        IBlockState feet = world.getBlockState(new BlockPos(bx, y, bz));
        IBlockState head = world.getBlockState(new BlockPos(bx, y + 1, bz));
        IBlockState below = world.getBlockState(new BlockPos(bx, y - 1, bz));
        return isPassable(feet) && isPassable(head) && isSafeSupport(below);
    }

    private static boolean isPassable(IBlockState state) {
        Material material = state.getMaterial();
        return !material.blocksMovement() && !material.isLiquid() &&
                material != Material.FIRE && material != Material.CACTUS;
    }

    private static boolean isSafeSupport(IBlockState state) {
        Material material = state.getMaterial();
        return material.blocksMovement() && !material.isLiquid() &&
                material != Material.FIRE && material != Material.CACTUS &&
                material != Material.WEB && material != Material.LEAVES;
    }

    /**
     * Resolves a safe standing position near the given destination. The exact
     * point is used when it is already safe; otherwise the nearest safe spot
     * above (then below) is returned centered on the block. Returns {@code null}
     * if no safe spot can be found.
     */
    @Nullable
    public static TeleportPoint findSafeLanding(World world, TeleportPoint destination) {
        if (world == null || destination == null || !destination.isValid()) return null;
        int bx = floor(destination.getX());
        int by = floor(destination.getY());
        int bz = floor(destination.getZ());

        if (isSafeStanding(world, bx, by, bz)) {
            return destination;
        }
        for (int y = by + 1; y <= MAX_Y; y++) {
            if (isSafeStanding(world, bx, y, bz)) {
                return centeredDestination(destination, bx, y, bz);
            }
        }
        for (int y = Math.min(by - 1, MAX_Y); y >= MIN_Y; y--) {
            if (isSafeStanding(world, bx, y, bz)) {
                return centeredDestination(destination, bx, y, bz);
            }
        }
        return null;
    }

    private static TeleportPoint centeredDestination(TeleportPoint original, int bx, int y, int bz) {
        return new TeleportPoint(original.getDimension(), bx + 0.5D, y, bz + 0.5D,
                original.getYaw(), original.getPitch());
    }

    /**
     * Builds the configured spawn point destination for a dimension.
     */
    @Nullable
    public static TeleportPoint getSpawnPoint(MinecraftServer server, int dimension) {
        if (server == null) return null;
        World world = server.getWorld(dimension);
        if (world == null) return null;
        BlockPos spawn = world.getSpawnPoint();
        return new TeleportPoint(dimension, spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D, 0.0F, 0.0F);
    }

    /**
     * Searches for a safe random landing spot in the given world around the
     * world spawn. Avoids the world border outside, optionally skips claimed
     * chunks and water-like biomes, liquid columns and hazardous blocks.
     */
    @Nullable
    public static TeleportPoint findRandomDestination(World world, int minDistance, int maxDistance,
                                                      int maxTries, boolean avoidWaterBiomes,
                                                      boolean avoidClaimedChunks) {
        if (world == null) return null;
        int min = Math.max(0, minDistance);
        int max = Math.max(1, maxDistance);
        if (max < min) max = min;
        int tries = Math.max(1, maxTries);

        int dimension = world.provider.getDimension();
        BlockPos spawn = world.getSpawnPoint();
        double centerX = spawn.getX() + 0.5D;
        double centerZ = spawn.getZ() + 0.5D;
        WorldBorder border = world.getWorldBorder();

        for (int attempt = 0; attempt < tries; attempt++) {
            double angle = world.rand.nextDouble() * Math.PI * 2.0D;
            double distance = min + world.rand.nextDouble() * (max - min);
            double x = centerX + Math.cos(angle) * distance;
            double z = centerZ + Math.sin(angle) * distance;
            if (!isFinite(x) || !isFinite(z)) continue;
            if (Math.abs(x) > TeleportPoint.MAX_HORIZONTAL_COORDINATE ||
                    Math.abs(z) > TeleportPoint.MAX_HORIZONTAL_COORDINATE) {
                continue;
            }

            int bx = floor(x);
            int bz = floor(z);
            if (!border.contains(new BlockPos(bx, 64, bz))) continue;

            int chunkX = bx >> 4;
            int chunkZ = bz >> 4;
            if (avoidClaimedChunks && ClaimQueryUtil.isClaimed(chunkX, chunkZ, dimension)) continue;

            BlockPos columnBase = new BlockPos(bx, 0, bz);
            if (avoidWaterBiomes && isWaterBiome(world.getBiome(columnBase))) continue;

            // Ensure the chunk is loaded/generated for the scan.
            world.getChunk(chunkX, chunkZ);

            TeleportPoint candidate = findSurfaceDestination(world, dimension, bx, bz);
            if (candidate != null) {
                return new TeleportPoint(dimension, candidate.getX(), candidate.getY(), candidate.getZ(),
                        world.rand.nextFloat() * 360.0F, 0.0F);
            }
        }
        return null;
    }

    @Nullable
    private static TeleportPoint findSurfaceDestination(World world, int dimension, int bx, int bz) {
        for (int y = MAX_Y; y >= MIN_Y; y--) {
            IBlockState state = world.getBlockState(new BlockPos(bx, y, bz));
            Material material = state.getMaterial();
            if (material == Material.WATER || material == Material.LAVA) {
                // Top of the column is liquid: skip the whole column.
                return null;
            }
            if (!material.blocksMovement()) {
                continue;
            }
            if (!isSafeSupport(state)) {
                // Do not land on fire/cactus/web/leaves; check the block below instead.
                if (material == Material.LEAVES) continue;
                return null;
            }
            int standingY = y + 1;
            if (standingY <= MAX_Y && isSafeStanding(world, bx, standingY, bz)) {
                return new TeleportPoint(dimension, bx + 0.5D, standingY, bz + 0.5D, 0.0F, 0.0F);
            }
            return null;
        }
        return null;
    }

    private static boolean isWaterBiome(@Nullable Biome biome) {
        if (biome == null) return false;
        String name = biome.getRegistryName() != null ? biome.getRegistryName().getPath() : "";
        name = name.toLowerCase(Locale.ROOT);
        return name.contains("ocean") || name.contains("river") || name.contains("beach") ||
                name.contains("swamp");
    }

    private static boolean isFinite(double value) {
        return !Double.isNaN(value) && !Double.isInfinite(value);
    }

    private static int floor(double value) {
        int i = (int) value;
        return value < i ? i - 1 : i;
    }
}
