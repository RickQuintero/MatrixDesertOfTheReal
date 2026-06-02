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
 * Generates the Matrix pod-harvesting mega-towers that dominate the pod_farms biome.
 *
 * Design:
 *   - Uses the same deterministic-grid pattern as TunnelNetworkFeature.
 *   - Every SPACING chunks, a tower-cluster zone exists.
 *   - Each zone contains TOWERS_PER_ZONE towers at seeded offsets.
 *   - Towers are massive vertical cylinders: radius 8-14, height 100-200 blocks.
 *   - Each chunk independently places whatever portion of nearby towers falls
 *     within its 16×16 footprint.
 *
 * Aesthetics (per horizontal ring):
 *   - Solid outer wall (2 blocks thick): ruined_concrete
 *   - Every 8 Y blocks: a full "pod ring" of red_concrete (the pod level)
 *   - Every 8 Y blocks offset by 4: a ruined_metal ring (structural band)
 *   - Interior: hollow air shaft
 *   - Hanging chain column in centre (every 3 Y)
 *   - Dim_light blocks scattered on inner wall
 */
public class PodTowerFeature extends Feature<NoneFeatureConfiguration> {

    private static final int SPACING          = 5;   // cluster every 5 chunks = 80 blocks
    private static final int TOWERS_PER_ZONE  = 3;
    private static final int MIN_RADIUS       = 8;
    private static final int MAX_RADIUS       = 14;
    private static final int MIN_HEIGHT       = 100;
    private static final int MAX_HEIGHT       = 200;
    private static final int MAX_INF          = (MAX_RADIUS / 16) + 3;

    public PodTowerFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level  = ctx.level();
        BlockPos       origin = ctx.origin();
        long           seed   = level.getSeed();

        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;

        // Check all nearby zone centres
        for (int zoneX = chunkX - MAX_INF; zoneX <= chunkX + MAX_INF; zoneX++) {
            if (Math.floorMod(zoneX, SPACING) != 0) continue;
            for (int zoneZ = chunkZ - MAX_INF; zoneZ <= chunkZ + MAX_INF; zoneZ++) {
                if (Math.floorMod(zoneZ, SPACING) != 0) continue;

                // Is this zone active?
                if (hash01(seed, zoneX, zoneZ, 1) < 0.30) continue; // 70% of zones have towers

                // Place each tower in this zone
                for (int t = 0; t < TOWERS_PER_ZONE; t++) {
                    // Tower centre world-coords (offset within the 80-block zone)
                    int wxc = zoneX * 16 + (int)(hash01(seed, zoneX + t, zoneZ, 10 + t) * (SPACING * 16 - 2 * MAX_RADIUS)) + MAX_RADIUS;
                    int wzc = zoneZ * 16 + (int)(hash01(seed, zoneX, zoneZ + t, 20 + t) * (SPACING * 16 - 2 * MAX_RADIUS)) + MAX_RADIUS;

                    int radius = MIN_RADIUS + (int)(hash01(seed, zoneX + t * 7, zoneZ + t * 3, 30) * (MAX_RADIUS - MIN_RADIUS + 1));
                    int height = MIN_HEIGHT + (int)(hash01(seed, zoneX + t * 5, zoneZ + t * 9, 40) * (MAX_HEIGHT - MIN_HEIGHT + 1));

                    buildTowerSlice(level, seed, chunkX, chunkZ, wxc, wzc, radius, height);
                }
            }
        }
        return true;
    }

    // -----------------------------------------------------------------------

    private void buildTowerSlice(WorldGenLevel level, long seed,
            int chunkX, int chunkZ, int wxc, int wzc, int radius, int height) {

        int startX  = chunkX << 4;
        int startZ  = chunkZ << 4;
        int maxBuild = level.getMaxBuildHeight() - 2;
        int minBuild = level.getMinBuildHeight() + 1;

        double sqOuter = (double) radius * radius;
        double sqInner = (double) (radius - 2) * (radius - 2);

        // Find surface Y at tower centre (clamped to this chunk's area)
        int sampleX = Math.max(startX, Math.min(startX + 15, wxc));
        int sampleZ = Math.max(startZ, Math.min(startZ + 15, wzc));
        int surfY   = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, sampleX, sampleZ);
        int topY    = Math.min(surfY + height, maxBuild);

        BlockState concrete = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState metal    = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();
        BlockState dim      = Registration.DIM_LIGHT_BLOCK.get().defaultBlockState();
        BlockState redPod   = Blocks.RED_CONCRETE.defaultBlockState();
        BlockState redLamp  = Blocks.REDSTONE_LAMP.defaultBlockState()
                                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT, true);
        BlockState chain    = Blocks.CHAIN.defaultBlockState();
        BlockState air      = Blocks.AIR.defaultBlockState();

        for (int lx = 0; lx < 16; lx++) {
            int wx = startX + lx;
            int dx = wx - wxc;
            double dxdx = (double) dx * dx;

            for (int lz = 0; lz < 16; lz++) {
                int wz = startZ + lz;
                int dz = wz - wzc;
                double horiz2 = dxdx + (double) dz * dz;

                boolean isOuter = (horiz2 <= sqOuter);
                boolean isInner = (horiz2 < sqInner);
                boolean isWall  = isOuter && !isInner;

                if (!isOuter) continue;

                // Bury foundation into the ground by 3 blocks
                for (int y = Math.max(surfY - 3, minBuild); y <= Math.min(topY, maxBuild); y++) {
                    if (isWall) {
                        // ---- Outer wall selection ----
                        int relY = y - surfY;

                        BlockState mat;
                        if (relY % 8 == 0 || relY % 8 == 1) {
                            // Pod band: red concrete = human pod level
                            mat = redPod;
                        } else if (relY % 8 == 4) {
                            // Structural band: metal ring
                            mat = (horiz2 >= sqOuter * 0.9) ? metal : concrete;
                        } else if (relY % 8 == 5 && horiz2 >= sqOuter * 0.85) {
                            // Lamp ring on exterior face (visible glow)
                            mat = redLamp;
                        } else {
                            mat = concrete;
                        }

                        level.setBlock(new BlockPos(wx, y, wz), mat, 2);

                    } else {
                        // ---- Hollow interior ----
                        level.setBlock(new BlockPos(wx, y, wz), air, 2);

                        // Dim lights scattered on the inner wall
                        if (horiz2 >= sqInner * 0.85 && y % 12 == 3) {
                            level.setBlock(new BlockPos(wx, y, wz), dim, 2);
                        }

                        // Hanging chain in the centre column
                        if (dx == 0 && dz == 0 && y % 3 == 0) {
                            level.setBlock(new BlockPos(wx, y, wz), chain, 2);
                        }
                    }
                }
            }
        }
    }

    // -----------------------------------------------------------------------

    private static double hash01(long worldSeed, int x, int z, int salt) {
        long h = worldSeed ^ ((long) x * 6364136223846793005L)
                           ^ ((long) z * 1442695040888963407L)
                           ^ ((long) salt * 2246822519L);
        h ^= h >>> 30; h *= 0xbf58476d1ce4e5b9L;
        h ^= h >>> 27; h *= 0x94d049bb133111ebL;
        h ^= h >>> 31;
        return (Math.abs(h) % 10000) / 10000.0;
    }
}
