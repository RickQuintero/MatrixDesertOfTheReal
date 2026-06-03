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
 * Human cultivation pod towers — dense field of cylindrical cactus-like structures.
 *
 * Visual identity:
 *   - Alternating bands of Red Machine Lantern (glow ring) and concrete every RING_SPACING Y
 *   - Outward radial spikes from every glow ring: length 2-4 blocks, all lantern
 *   - Result: mechanical cactus silhouette covered in red growths
 *
 * Scale: cluster every SPACING chunks, 6 towers per cluster, radius 16-28, height 200-400.
 */
public class PodTowerFeature extends Feature<NoneFeatureConfiguration> {

    private static final int SPACING         = 3;   // cluster every 3 chunks = 48 blocks
    private static final int TOWERS_PER_ZONE = 6;
    private static final int MIN_RADIUS      = 32;
    private static final int MAX_RADIUS      = 56;
    private static final int MIN_HEIGHT      = 400;
    private static final int MAX_HEIGHT      = 800;
    private static final int MAX_INF         = (MAX_RADIUS / 16) + 5;
    private static final int RING_SPACING    = 2;   // glow+spike ring every 2 Y levels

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

        for (int zoneX = chunkX - MAX_INF; zoneX <= chunkX + MAX_INF; zoneX++) {
            if (Math.floorMod(zoneX, SPACING) != 0) continue;
            for (int zoneZ = chunkZ - MAX_INF; zoneZ <= chunkZ + MAX_INF; zoneZ++) {
                if (Math.floorMod(zoneZ, SPACING) != 0) continue;

                if (hash01(seed, zoneX, zoneZ, 1) < 0.30) continue;

                for (int t = 0; t < TOWERS_PER_ZONE; t++) {
                    int wxc = zoneX * 16 + (int)(hash01(seed, zoneX + t, zoneZ, 10 + t)
                              * (SPACING * 16 - 2 * MAX_RADIUS)) + MAX_RADIUS;
                    int wzc = zoneZ * 16 + (int)(hash01(seed, zoneX, zoneZ + t, 20 + t)
                              * (SPACING * 16 - 2 * MAX_RADIUS)) + MAX_RADIUS;

                    int radius = MIN_RADIUS + (int)(hash01(seed, zoneX + t * 7, zoneZ + t * 3, 30)
                                 * (MAX_RADIUS - MIN_RADIUS + 1));
                    int height = MIN_HEIGHT + (int)(hash01(seed, zoneX + t * 5, zoneZ + t * 9, 40)
                                 * (MAX_HEIGHT - MIN_HEIGHT + 1));

                    buildTowerSlice(level, chunkX, chunkZ, wxc, wzc, radius, height);
                }
            }
        }
        return true;
    }

    private void buildTowerSlice(WorldGenLevel level,
            int chunkX, int chunkZ, int wxc, int wzc, int radius, int height) {

        int startX   = chunkX << 4;
        int startZ   = chunkZ << 4;
        int maxBuild = level.getMaxBuildHeight() - 2;
        int minBuild = level.getMinBuildHeight() + 1;

        double sqOuter = (double) radius * radius;
        double sqInner = (double) (radius - 3) * (radius - 3);
        double sqFace  = sqOuter * 0.88;   // outermost-face threshold for spike/glow firing

        int sampleX = Math.max(startX, Math.min(startX + 15, wxc));
        int sampleZ = Math.max(startZ, Math.min(startZ + 15, wzc));
        int surfY   = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, sampleX, sampleZ);
        int topY    = Math.min(surfY + height, maxBuild);

        BlockState concrete = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState metal    = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();
        BlockState dim      = Registration.DIM_LIGHT_BLOCK.get().defaultBlockState();
        BlockState lantern  = Registration.RED_MACHINE_LANTERN.get().defaultBlockState();
        BlockState chain    = Blocks.CHAIN.defaultBlockState();
        BlockState air      = Blocks.AIR.defaultBlockState();

        for (int lx = 0; lx < 16; lx++) {
            int wx = startX + lx;
            double dx   = wx - wxc;
            double dxdx = dx * dx;

            for (int lz = 0; lz < 16; lz++) {
                int wz = startZ + lz;
                double dz = wz - wzc;
                double h2 = dxdx + (double) dz * dz;

                if (h2 > sqOuter) continue;

                boolean isWall = (h2 >= sqInner);

                for (int y = Math.max(surfY - 3, minBuild); y <= Math.min(topY, maxBuild); y++) {
                    int relY = y - surfY;

                    if (isWall) {
                        boolean isRingY    = (relY > 3 && relY % RING_SPACING == 0);
                        boolean isOuterFace = (h2 >= sqFace);
                        boolean isMetalBand = (relY % 8 == 4 && h2 >= sqOuter * 0.90);

                        BlockState mat;
                        if (isRingY && isOuterFace) {
                            mat = lantern;       // cultivation glow ring
                        } else if (isMetalBand) {
                            mat = metal;         // structural band
                        } else {
                            mat = concrete;
                        }
                        level.setBlock(new BlockPos(wx, y, wz), mat, 2);

                        // Radial spikes from every glow ring on the outer face
                        if (isRingY && isOuterFace) {
                            int ringIdx  = relY / RING_SPACING;
                            int spikeLen;
                            if (ringIdx % 6 == 0)      spikeLen = 4;
                            else if (ringIdx % 3 == 0) spikeLen = 3;
                            else                       spikeLen = 2;

                            double dist = Math.sqrt(h2);
                            double ndx  = dx / dist;
                            double ndz  = dz / dist;

                            for (int s = 1; s <= spikeLen; s++) {
                                int spx = wx + (int) Math.round(ndx * s);
                                int spz = wz + (int) Math.round(ndz * s);
                                if (spx < startX || spx > startX + 15) continue;
                                if (spz < startZ || spz > startZ + 15) continue;
                                level.setBlock(new BlockPos(spx, y, spz), lantern, 2);
                            }
                        }

                    } else {
                        // Hollow interior
                        level.setBlock(new BlockPos(wx, y, wz), air, 2);

                        if (h2 >= sqInner * 0.80 && y % 12 == 3) {
                            level.setBlock(new BlockPos(wx, y, wz), dim, 2);
                        }

                        if ((int) dx == 0 && (int) dz == 0 && y % 3 == 0) {
                            level.setBlock(new BlockPos(wx, y, wz), chain, 2);
                        }
                    }
                }
            }
        }
    }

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
