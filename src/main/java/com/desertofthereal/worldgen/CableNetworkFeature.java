package com.desertofthereal.worldgen;

import com.desertofthereal.setup.Registration;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Planetary cable network — world-spanning transmission infrastructure.
 *
 * Routes appear on a sparse 10-chunk (160-block) grid, but only ~65 % of
 * grid intersections are active (hash-gated), breaking the checkerboard
 * regularity so it reads as organic routing rather than wallpaper pattern.
 *
 * Each active route is a 5-wide × 4-tall bundle of ruined_metal (outer
 * shell) + machine_cable (interior dual lines).  The bundle hangs from
 * support pylons every PYLON_INTERVAL blocks; between pylons it droops
 * parabolically by up to SAG_MAX blocks, giving a realistic cable-sag look.
 *
 * Pylon structure: 3×3 concrete footing + 1×1 ruined_metal shaft from
 * ground up to the cable attachment point.
 */
public class CableNetworkFeature extends Feature<NoneFeatureConfiguration> {

    private static final int SPACING        = 10;   // route every 10 chunks = 160 blocks
    private static final int CABLE_WIDTH    = 5;    // blocks wide (perpendicular to route)
    private static final int CABLE_THICK    = 4;    // blocks tall cross-section
    private static final int ELEVATION      = 10;   // blocks above surface at pylon tops
    private static final int SAG_MAX        = 4;    // max droop between pylons (blocks)
    private static final int PYLON_INTERVAL = 20;   // support pylon every 20 world blocks
    private static final int MAX_INF        = 1;

    public CableNetworkFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level  = ctx.level();
        BlockPos       origin = ctx.origin();
        long           seed   = level.getSeed();

        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;
        int startX = chunkX << 4;
        int startZ = chunkZ << 4;

        BlockState metal    = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();
        BlockState concrete = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState cableEW  = Registration.MACHINE_CABLE.get().defaultBlockState()
                                .setValue(BlockStateProperties.AXIS, Direction.Axis.X);
        BlockState cableNS  = Registration.MACHINE_CABLE.get().defaultBlockState()
                                .setValue(BlockStateProperties.AXIS, Direction.Axis.Z);

        boolean placed = false;

        // ---- E-W cable bundles (travel along X, constant world-Z centerline) ----
        for (int routeZ = chunkZ - MAX_INF; routeZ <= chunkZ + MAX_INF; routeZ++) {
            if (Math.floorMod(routeZ, SPACING) != 0) continue;

            // Hash-gate: ~65 % of grid rows get a cable (breaks regularity)
            if (hash01(seed, 0, routeZ, 1) > 0.65) continue;

            int cableWorldZ = routeZ * 16 + 8;
            if (cableWorldZ - CABLE_WIDTH / 2 > startZ + 15) continue;
            if (cableWorldZ + CABLE_WIDTH / 2 < startZ)      continue;

            for (int lx = 0; lx < 16; lx++) {
                int worldX = startX + lx;

                // Parabolic sag: cable droops between pylons
                int mod   = Math.floorMod(worldX, PYLON_INTERVAL);
                int dist  = Math.min(mod, PYLON_INTERVAL - mod);
                double t  = (double) dist / (PYLON_INTERVAL / 2.0);
                int sag   = (int) Math.round(SAG_MAX * t * t);

                int surfY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, worldX, cableWorldZ);
                int baseY = surfY + ELEVATION - sag;

                // 5-wide × 4-tall cross-section
                for (int dz = -(CABLE_WIDTH / 2); dz <= CABLE_WIDTH / 2; dz++) {
                    int wz = cableWorldZ + dz;
                    int lz = wz - startZ;
                    if (lz < 0 || lz > 15) continue;

                    for (int dy = 0; dy < CABLE_THICK; dy++) {
                        int y = baseY + dy;
                        boolean edgeZ = (Math.abs(dz) == CABLE_WIDTH / 2);
                        boolean edgeY = (dy == 0 || dy == CABLE_THICK - 1);
                        BlockState mat;
                        if (edgeZ || edgeY) {
                            mat = metal;
                        } else if (Math.abs(dz) == 1) {
                            // Two parallel E-W cable channels inside the bundle
                            mat = cableEW;
                        } else {
                            mat = concrete;
                        }
                        level.setBlock(new BlockPos(worldX, y, wz), mat, 2);
                    }
                    placed = true;
                }

                // Support pylon at attachment points (sag == 0 positions)
                if (mod == 0) {
                    buildPylon(level, worldX, cableWorldZ, surfY, surfY + ELEVATION,
                               startX, startZ, metal, concrete);
                }
            }
        }

        // ---- N-S cable bundles (travel along Z, constant world-X centerline) ----
        for (int routeX = chunkX - MAX_INF; routeX <= chunkX + MAX_INF; routeX++) {
            if (Math.floorMod(routeX, SPACING) != 0) continue;

            // Independent hash per column — different activation from rows (less grid)
            if (hash01(seed, routeX, 0, 2) > 0.65) continue;

            int cableWorldX = routeX * 16 + 8;
            if (cableWorldX - CABLE_WIDTH / 2 > startX + 15) continue;
            if (cableWorldX + CABLE_WIDTH / 2 < startX)      continue;

            for (int lz = 0; lz < 16; lz++) {
                int worldZ = startZ + lz;

                int mod   = Math.floorMod(worldZ, PYLON_INTERVAL);
                int dist  = Math.min(mod, PYLON_INTERVAL - mod);
                double t  = (double) dist / (PYLON_INTERVAL / 2.0);
                int sag   = (int) Math.round(SAG_MAX * t * t);

                int surfY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, cableWorldX, worldZ);
                int baseY = surfY + ELEVATION - sag;

                for (int dx = -(CABLE_WIDTH / 2); dx <= CABLE_WIDTH / 2; dx++) {
                    int wx = cableWorldX + dx;
                    int lx = wx - startX;
                    if (lx < 0 || lx > 15) continue;

                    for (int dy = 0; dy < CABLE_THICK; dy++) {
                        int y = baseY + dy;
                        boolean edgeX = (Math.abs(dx) == CABLE_WIDTH / 2);
                        boolean edgeY = (dy == 0 || dy == CABLE_THICK - 1);
                        BlockState mat;
                        if (edgeX || edgeY) {
                            mat = metal;
                        } else if (Math.abs(dx) == 1) {
                            mat = cableNS;
                        } else {
                            mat = concrete;
                        }
                        level.setBlock(new BlockPos(wx, y, worldZ), mat, 2);
                    }
                    placed = true;
                }

                if (mod == 0) {
                    buildPylon(level, cableWorldX, worldZ, surfY, surfY + ELEVATION,
                               startX, startZ, metal, concrete);
                }
            }
        }

        return placed;
    }

    /**
     * Builds a support pylon: 3×3 concrete footing (2 tall) + 1×1 metal shaft
     * from footing top up to cableTopY (the no-sag cable attachment height).
     */
    private static void buildPylon(WorldGenLevel level,
            int wx, int wz, int groundY, int cableTopY,
            int startX, int startZ, BlockState metal, BlockState concrete) {

        // 3×3 concrete footing
        for (int bdy = 0; bdy <= 1; bdy++) {
            for (int bdx = -1; bdx <= 1; bdx++) {
                for (int bdz = -1; bdz <= 1; bdz++) {
                    int bx = wx + bdx, bz = wz + bdz;
                    if (bx < startX || bx > startX + 15) continue;
                    if (bz < startZ || bz > startZ + 15) continue;
                    level.setBlock(new BlockPos(bx, groundY + bdy, bz), concrete, 2);
                }
            }
        }
        // Metal shaft from footing top to cable attachment
        if (wx < startX || wx > startX + 15) return;
        if (wz < startZ || wz > startZ + 15) return;
        for (int h = 2; h < cableTopY - groundY; h++) {
            level.setBlock(new BlockPos(wx, groundY + h, wz), metal, 2);
        }
    }

    private static double hash01(long s, int x, int z, int salt) {
        long h = s ^ ((long) x * 6364136223846793005L)
                   ^ ((long) z * 1442695040888963407L)
                   ^ ((long) salt * 2246822519L);
        h ^= h >>> 30; h *= 0xbf58476d1ce4e5b9L;
        h ^= h >>> 27; h *= 0x94d049bb133111ebL; h ^= h >>> 31;
        return (Math.abs(h) % 10000) / 10000.0;
    }
}
