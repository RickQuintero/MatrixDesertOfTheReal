package com.desertofthereal.worldgen;

import com.desertofthereal.setup.Registration;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Machine City megastructure generator - V4 redesign.
 * Sparse grid (every 8 chunks), only 30% active cells.
 * Structures are 5x fewer and 10x larger than V3.
 * Three machine-geometry types only: Cylinder, Cone, Ring Tower.
 * No human architecture. No redstone lamps. Dim_light nodes only.
 */
public class MachineCityFeature extends Feature<NoneFeatureConfiguration> {

    private static final int SPACING = 8;
    private static final int MAX_INF = (50 / 16) + 3;

    public MachineCityFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        BlockPos origin = ctx.origin();
        long seed = level.getSeed();
        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;

        for (int gx = chunkX - MAX_INF; gx <= chunkX + MAX_INF; gx++) {
            if (Math.floorMod(gx, SPACING) != 0) continue;
            for (int gz = chunkZ - MAX_INF; gz <= chunkZ + MAX_INF; gz++) {
                if (Math.floorMod(gz, SPACING) != 0) continue;
                if (hash01(seed, gx, gz, 1) > 0.30) continue;

                int wxc = gx * 16 + 8;
                int wzc = gz * 16 + 8;
                int sx = clamp(wxc, chunkX << 4, (chunkX << 4) + 15);
                int sz = clamp(wzc, chunkZ << 4, (chunkZ << 4) + 15);
                int surfY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, sx, sz);

                double typeVal = hash01(seed, gx, gz, 2);
                int baseR = 20 + (int)(hash01(seed, gx, gz, 3) * 30);
                int height = 100 + (int)(hash01(seed, gx, gz, 4) * 150);

                if (typeVal < 0.50) {
                    buildCylinder(level, chunkX, chunkZ, wxc, wzc, surfY, baseR, height);
                } else if (typeVal < 0.75) {
                    buildCone(level, chunkX, chunkZ, wxc, wzc, surfY, baseR);
                } else {
                    buildRingTower(level, chunkX, chunkZ, wxc, wzc, surfY, baseR, height);
                }
            }
        }
        return true;
    }

    private void buildCylinder(WorldGenLevel level, int chunkX, int chunkZ,
            int wxc, int wzc, int surfY, int radius, int height) {
        int startX = chunkX << 4, startZ = chunkZ << 4;
        int maxBld = level.getMaxBuildHeight() - 2, minBld = level.getMinBuildHeight() + 1;
        int topY = Math.min(surfY + height, maxBld), baseY = Math.max(surfY - 4, minBld);
        double sqOuter = (double) radius * radius;
        double sqInner = (double)(radius - 3) * (radius - 3);
        BlockState concrete = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState metal = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();
        BlockState dim = Registration.DIM_LIGHT_BLOCK.get().defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        for (int lx = 0; lx < 16; lx++) {
            int wx = startX + lx; double dx = wx - wxc, dxdx = dx * dx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = startZ + lz; double dz = wz - wzc;
                double h2 = dxdx + dz * dz;
                if (h2 > sqOuter) continue;
                boolean isWall = h2 > sqInner;
                for (int y = baseY; y <= topY; y++) {
                    int relY = y - surfY;
                    if (isWall) {
                        if (relY % 8 == 0 && h2 >= sqOuter * 0.9) {
                            level.setBlock(new BlockPos(wx, y, wz), dim, 2);
                        } else if (relY % 8 == 4) {
                            level.setBlock(new BlockPos(wx, y, wz), metal, 2);
                        } else {
                            level.setBlock(new BlockPos(wx, y, wz), concrete, 2);
                        }
                    } else {
                        level.setBlock(new BlockPos(wx, y, wz), air, 2);
                    }
                }
                for (int y = surfY - 4; y < surfY; y++) {
                    if (y >= minBld) level.setBlock(new BlockPos(wx, y, wz), concrete, 2);
                }
            }
        }
    }

    private void buildCone(WorldGenLevel level, int chunkX, int chunkZ,
            int wxc, int wzc, int surfY, int baseRadius) {
        int startX = chunkX << 4, startZ = chunkZ << 4;
        int height = baseRadius * 2;
        int maxBld = level.getMaxBuildHeight() - 2, minBld = level.getMinBuildHeight() + 1;
        int topY = Math.min(surfY + height, maxBld);
        BlockState metal = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();
        BlockState dim = Registration.DIM_LIGHT_BLOCK.get().defaultBlockState();

        for (int lx = 0; lx < 16; lx++) {
            int wx = startX + lx; double dx = wx - wxc;
            for (int lz = 0; lz < 16; lz++) {
                int wz = startZ + lz; double dz = wz - wzc;
                double h2 = dx * dx + dz * dz;
                for (int y = Math.max(surfY - 2, minBld); y <= topY; y++) {
                    double progress = (double)(y - surfY) / height;
                    double r = baseRadius * (1.0 - progress) + 1.0;
                    if (h2 > r * r) continue;
                    level.setBlock(new BlockPos(wx, y, wz),
                            ((y - surfY) % 15 == 0 && h2 >= (r-2)*(r-2)) ? dim : metal, 2);
                }
            }
        }
    }

    private void buildRingTower(WorldGenLevel level, int chunkX, int chunkZ,
            int wxc, int wzc, int surfY, int shaftRadius, int height) {
        int startX = chunkX << 4, startZ = chunkZ << 4;
        int maxBld = level.getMaxBuildHeight() - 2, minBld = level.getMinBuildHeight() + 1;
        int topY = Math.min(surfY + height, maxBld);
        int ringY = topY - 15, ringOuter = shaftRadius + 20, ringInner = shaftRadius + 2, ringH = 8;
        double sqShaft = (double) shaftRadius * shaftRadius;
        double sqShaftIn = (double)(shaftRadius - 2) * (shaftRadius - 2);
        double sqRingOuter = (double) ringOuter * ringOuter;
        double sqRingInner = (double) ringInner * ringInner;
        BlockState concrete = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState metal = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();
        BlockState dim = Registration.DIM_LIGHT_BLOCK.get().defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        for (int lx = 0; lx < 16; lx++) {
            int wx = startX + lx; double dx = wx - wxc, dxdx = dx * dx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = startZ + lz; double dz = wz - wzc;
                double h2 = dxdx + dz * dz;

                if (h2 <= sqShaft) {
                    boolean isWall = h2 > sqShaftIn;
                    for (int y = Math.max(surfY - 4, minBld); y <= topY; y++) {
                        level.setBlock(new BlockPos(wx, y, wz),
                                isWall ? (((y - surfY) % 12 == 0) ? dim : concrete) : air, 2);
                    }
                }
                if (h2 >= sqRingInner && h2 <= sqRingOuter) {
                    for (int y = ringY; y <= Math.min(ringY + ringH, maxBld); y++) {
                        int rr = y - ringY;
                        BlockState mat;
                        if (rr == 0 || rr == ringH) mat = metal;
                        else if (h2 >= sqRingOuter * 0.90 && rr == ringH / 2) mat = dim;
                        else mat = concrete;
                        level.setBlock(new BlockPos(wx, y, wz), mat, 2);
                    }
                }
            }
        }
    }

    private static double hash01(long s, int x, int z, int salt) {
        long h = s ^ ((long) x * 6364136223846793005L) ^ ((long) z * 1442695040888963407L) ^ ((long) salt * 2246822519L);
        h ^= h >>> 30; h *= 0xbf58476d1ce4e5b9L; h ^= h >>> 27; h *= 0x94d049bb133111ebL; h ^= h >>> 31;
        return (Math.abs(h) % 10000) / 10000.0;
    }
    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
}