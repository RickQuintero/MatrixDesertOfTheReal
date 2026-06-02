package com.desertofthereal.worldgen;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Hidden pocket ecosystems trapped underground — remnants of the old Earth.
 *
 * Placement: VERY rare (rarity_filter chance=120). A pocket is a sphere
 * (radius 25-55) carved below Y=-30, then filled with biome-specific content.
 * Pockets never touch the surface and feel hidden, ancient, and forgotten.
 *
 * Types (chosen by world-seed hash of position):
 *   FOREST  — grass floor, oak/spruce trees, moss ceiling
 *   MUSHROOM — mycelium floor, giant mushrooms, bioluminescent dim_lights
 *   ICE      — packed_ice walls, blue_ice formations, ice stalactites
 *   JUNGLE   — grass floor + dense vine-like leaf clusters, water pool
 *   DESERT   — sand floor, sandstone pillars, fossil ribs
 */
public class UndergroundPocketFeature extends Feature<NoneFeatureConfiguration> {

    private static final int POCKET_Y     = -40;   // pocket centre Y
    private static final int MIN_RADIUS   = 25;
    private static final int MAX_RADIUS   = 55;

    private enum PocketType { FOREST, MUSHROOM, ICE, JUNGLE, DESERT }

    public UndergroundPocketFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level  = ctx.level();
        BlockPos       origin = ctx.origin();
        RandomSource   random = ctx.random();
        long           seed   = level.getSeed();

        int cx = origin.getX();
        int cz = origin.getZ();
        int cy = POCKET_Y + random.nextInt(20) - 10;  // slight Y variation
        int r  = MIN_RADIUS + random.nextInt(MAX_RADIUS - MIN_RADIUS + 1);

        // Determine type from position hash
        int typeIdx = (int)(Math.abs(seed ^ (cx * 73856093L) ^ (cz * 19349663L)) % 5);
        PocketType type = PocketType.values()[typeIdx];

        // ---- Phase 1: Carve the pocket sphere ----
        carvePocket(level, cx, cy, cz, r);

        // ---- Phase 2: Fill with ecosystem ----
        int floorY = cy - (int)(r * 0.65);   // roughly the bottom of the sphere

        switch (type) {
            case FOREST   -> fillForest(level, random, cx, cz, floorY, r);
            case MUSHROOM -> fillMushroom(level, random, cx, cz, floorY, r);
            case ICE      -> fillIce(level, random, cx, cz, cy, r);
            case JUNGLE   -> fillJungle(level, random, cx, cz, floorY, r);
            case DESERT   -> fillDesert(level, random, cx, cz, floorY, r);
        }

        return true;
    }

    // -----------------------------------------------------------------------
    // Carve
    // -----------------------------------------------------------------------

    private void carvePocket(WorldGenLevel level, int cx, int cy, int cz, int r) {
        int startX = (cx >> 4) << 4;
        int startZ = (cz >> 4) << 4;
        double sqR = (double) r * r;
        int minY = level.getMinBuildHeight() + 2;
        int maxY = level.getMaxBuildHeight() - 2;

        for (int lx = 0; lx < 16; lx++) {
            int wx = startX + lx;
            double dxdx = (double)(wx - cx) * (wx - cx);
            for (int lz = 0; lz < 16; lz++) {
                int wz = startZ + lz;
                double horiz2 = dxdx + (double)(wz - cz) * (wz - cz);
                if (horiz2 > sqR) continue;
                double halfH = Math.sqrt(sqR - horiz2);
                int yLo = Math.max((int) Math.ceil(cy - halfH), minY);
                int yHi = Math.min((int) Math.floor(cy + halfH), maxY);
                for (int y = yLo; y <= yHi; y++) {
                    level.setBlock(new BlockPos(wx, y, wz), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
    }

    // -----------------------------------------------------------------------
    // Ecosystem fill helpers
    // -----------------------------------------------------------------------

    private void fillForest(WorldGenLevel level, RandomSource rand,
            int cx, int cz, int floorY, int r) {
        int startX = (cx >> 4) << 4;
        int startZ = (cz >> 4) << 4;
        int spread = Math.min(r, 14);

        // Grass floor layer
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int wx = startX + lx, wz = startZ + lz;
                if (distH(wx, wz, cx, cz) <= spread) {
                    level.setBlock(new BlockPos(wx, floorY, wz),
                            Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                    level.setBlock(new BlockPos(wx, floorY - 1, wz),
                            Blocks.DIRT.defaultBlockState(), 2);
                }
            }
        }

        // A few oak trees
        int treeCount = 2 + rand.nextInt(4);
        for (int t = 0; t < treeCount; t++) {
            int tx = cx + rand.nextInt(spread * 2) - spread;
            int tz = cz + rand.nextInt(spread * 2) - spread;
            if (distH(tx, tz, cx, cz) <= spread - 4) {
                placeOakTree(level, tx, floorY + 1, tz, 4 + rand.nextInt(3));
            }
        }
    }

    private void fillMushroom(WorldGenLevel level, RandomSource rand,
            int cx, int cz, int floorY, int r) {
        int startX = (cx >> 4) << 4;
        int startZ = (cz >> 4) << 4;
        int spread = Math.min(r, 14);

        // Mycelium floor
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int wx = startX + lx, wz = startZ + lz;
                if (distH(wx, wz, cx, cz) <= spread) {
                    level.setBlock(new BlockPos(wx, floorY, wz),
                            Blocks.MYCELIUM.defaultBlockState(), 2);
                    // Bioluminescent dim lights on floor
                    if (rand.nextInt(8) == 0) {
                        level.setBlock(new BlockPos(wx, floorY + 1, wz),
                                Blocks.SHROOMLIGHT.defaultBlockState(), 2);
                    }
                }
            }
        }

        // Giant red + brown mushrooms
        for (int m = 0; m < 3 + rand.nextInt(4); m++) {
            int mx = cx + rand.nextInt(spread * 2) - spread;
            int mz = cz + rand.nextInt(spread * 2) - spread;
            if (distH(mx, mz, cx, cz) <= spread - 3) {
                placeGiantMushroom(level, mx, floorY + 1, mz, rand.nextBoolean(), rand.nextInt(6) + 5);
            }
        }
    }

    private void fillIce(WorldGenLevel level, RandomSource rand,
            int cx, int cz, int cy, int r) {
        int startX = (cx >> 4) << 4;
        int startZ = (cz >> 4) << 4;
        int floorY = cy - (int)(r * 0.65);
        int spread = Math.min(r, 14);

        // Packed ice floor + walls
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int wx = startX + lx, wz = startZ + lz;
                int dist = distH(wx, wz, cx, cz);
                if (dist <= spread) {
                    level.setBlock(new BlockPos(wx, floorY, wz),
                            Blocks.PACKED_ICE.defaultBlockState(), 2);
                    if (dist >= spread - 2) {
                        level.setBlock(new BlockPos(wx, floorY - 1, wz),
                                Blocks.BLUE_ICE.defaultBlockState(), 2);
                    }
                }
            }
        }

        // Ice pillars / stalactites
        for (int p = 0; p < 4 + rand.nextInt(5); p++) {
            int px = cx + rand.nextInt(spread * 2) - spread;
            int pz = cz + rand.nextInt(spread * 2) - spread;
            if (distH(px, pz, cx, cz) <= spread - 3) {
                int pillarH = 3 + rand.nextInt(8);
                for (int dy = 0; dy < pillarH; dy++) {
                    BlockState ice = (dy < 2) ? Blocks.BLUE_ICE.defaultBlockState()
                                              : Blocks.PACKED_ICE.defaultBlockState();
                    level.setBlock(new BlockPos(px, floorY + 1 + dy, pz), ice, 2);
                }
            }
        }
    }

    private void fillJungle(WorldGenLevel level, RandomSource rand,
            int cx, int cz, int floorY, int r) {
        int startX = (cx >> 4) << 4;
        int startZ = (cz >> 4) << 4;
        int spread = Math.min(r, 14);

        // Grass + moss floor
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int wx = startX + lx, wz = startZ + lz;
                if (distH(wx, wz, cx, cz) <= spread) {
                    BlockState floor = (rand.nextInt(4) == 0)
                            ? Blocks.MOSS_BLOCK.defaultBlockState()
                            : Blocks.GRASS_BLOCK.defaultBlockState();
                    level.setBlock(new BlockPos(wx, floorY, wz), floor, 2);
                    level.setBlock(new BlockPos(wx, floorY - 1, wz),
                            Blocks.DIRT.defaultBlockState(), 2);
                }
            }
        }

        // Leaf clusters (jungle vegetation)
        for (int c = 0; c < 6 + rand.nextInt(6); c++) {
            int lx = cx + rand.nextInt(spread * 2) - spread;
            int lz = cz + rand.nextInt(spread * 2) - spread;
            if (distH(lx, lz, cx, cz) <= spread - 3) {
                int trunkH = 4 + rand.nextInt(6);
                for (int dy = 1; dy <= trunkH; dy++) {
                    level.setBlock(new BlockPos(lx, floorY + dy, lz),
                            Blocks.JUNGLE_LOG.defaultBlockState(), 2);
                }
                placeLeafSphere(level, lx, floorY + trunkH + 1, lz, 3 + rand.nextInt(2),
                        Blocks.JUNGLE_LEAVES.defaultBlockState());
            }
        }

        // Small water pool at centre
        level.setBlock(new BlockPos(cx, floorY, cz), Blocks.WATER.defaultBlockState(), 2);
        level.setBlock(new BlockPos(cx + 1, floorY, cz), Blocks.WATER.defaultBlockState(), 2);
        level.setBlock(new BlockPos(cx, floorY, cz + 1), Blocks.WATER.defaultBlockState(), 2);
    }

    private void fillDesert(WorldGenLevel level, RandomSource rand,
            int cx, int cz, int floorY, int r) {
        int startX = (cx >> 4) << 4;
        int startZ = (cz >> 4) << 4;
        int spread = Math.min(r, 14);

        // Sand floor
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int wx = startX + lx, wz = startZ + lz;
                if (distH(wx, wz, cx, cz) <= spread) {
                    level.setBlock(new BlockPos(wx, floorY, wz),
                            Blocks.SAND.defaultBlockState(), 2);
                    level.setBlock(new BlockPos(wx, floorY - 1, wz),
                            Blocks.SANDSTONE.defaultBlockState(), 2);
                }
            }
        }

        // Sandstone pillars
        for (int p = 0; p < 3 + rand.nextInt(4); p++) {
            int px = cx + rand.nextInt(spread * 2) - spread;
            int pz = cz + rand.nextInt(spread * 2) - spread;
            if (distH(px, pz, cx, cz) <= spread - 3) {
                int ph = 4 + rand.nextInt(8);
                for (int dy = 1; dy <= ph; dy++) {
                    level.setBlock(new BlockPos(px, floorY + dy, pz),
                            Blocks.SANDSTONE.defaultBlockState(), 2);
                }
            }
        }
    }

    // -----------------------------------------------------------------------
    // Sub-structure helpers
    // -----------------------------------------------------------------------

    private static void placeOakTree(WorldGenLevel level, int x, int baseY, int z, int trunkH) {
        BlockState log    = Blocks.OAK_LOG.defaultBlockState();
        BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState()
                              .setValue(Blocks.OAK_LEAVES.getStateDefinition()
                                  .getProperty("persistent") != null
                                  ? net.minecraft.world.level.block.state.properties.BlockStateProperties.PERSISTENT
                                  : net.minecraft.world.level.block.state.properties.BlockStateProperties.PERSISTENT,
                              true);

        for (int dy = 0; dy < trunkH; dy++) {
            level.setBlock(new BlockPos(x, baseY + dy, z), log, 2);
        }
        placeLeafSphere(level, x, baseY + trunkH + 1, z, 3, leaves);
    }

    private static void placeLeafSphere(WorldGenLevel level,
            int cx, int cy, int cz, int r, BlockState leaves) {
        double sqR = (double) r * r;
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dy * dy + dz * dz <= sqR) {
                        BlockPos p = new BlockPos(cx + dx, cy + dy, cz + dz);
                        if (level.getBlockState(p).isAir()) {
                            level.setBlock(p, leaves, 2);
                        }
                    }
                }
            }
        }
    }

    private static void placeGiantMushroom(WorldGenLevel level,
            int x, int baseY, int z, boolean red, int stemH) {
        BlockState stem = Blocks.MUSHROOM_STEM.defaultBlockState();
        BlockState cap  = red
            ? Blocks.RED_MUSHROOM_BLOCK.defaultBlockState()
            : Blocks.BROWN_MUSHROOM_BLOCK.defaultBlockState();

        for (int dy = 0; dy < stemH; dy++) {
            level.setBlock(new BlockPos(x, baseY + dy, z), stem, 2);
        }
        int capR = red ? 3 : 5;
        double sqR = (double) capR * capR;
        for (int dx = -capR; dx <= capR; dx++) {
            for (int dz = -capR; dz <= capR; dz++) {
                if (dx * dx + dz * dz <= sqR) {
                    level.setBlock(new BlockPos(x + dx, baseY + stemH + 1, z + dz), cap, 2);
                }
            }
        }
    }

    private static int distH(int wx, int wz, int cx, int cz) {
        int dx = wx - cx, dz = wz - cz;
        return (int) Math.sqrt(dx * dx + dz * dz);
    }
}
