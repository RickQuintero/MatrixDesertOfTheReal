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
 * Machine hovercraft access shaft — deterministic grid approach (like TunnelNetworkFeature).
 *
 * Each chunk independently carves whatever portion of nearby shafts falls within
 * its 16×16 footprint. This eliminates the half-circle artifact that occurred when
 * the feature was placed at random positions with rarity_filter + in_square.
 *
 * Parameters:
 *   SPACING = 14 chunks (224 blocks) — sparse, intentional entrances
 *   Shaft radius: 12-15 → diameter 24-30 (hovercraft-scale)
 *   No center cable column — shaft interior is completely open
 *
 * Junction sphere:
 *   Centered at Y = TUNNEL_Y = 0 (where TunnelSystemFeature runs), radius = shaft_R + 8.
 *   The sphere is larger than the shaft, so it flares the shaft walls outward at the
 *   connection point and creates a clean open chamber into the horizontal tunnel network.
 *   Result: smooth circular transition from vertical shaft → open junction → tunnel.
 */
public class TunnelEntranceFeature extends Feature<NoneFeatureConfiguration> {

    private static final int SPACING    = 14;   // entrance every 14 chunks = 224 blocks
    private static final int MAX_INF    = 2;    // covers shaft radius + sphere radius
    private static final int SHAFT_R_MIN = 12;
    private static final int SHAFT_R_MAX = 15;
    private static final int SHAFT_BOT  = 10;   // shaft bottom Y (sphere takes over below)
    private static final int COLLAR_H   = 3;    // raised concrete collar above surface
    private static final int TUNNEL_Y   = 0;    // Y where horizontal tunnels run (sphere centre)
    private static final double ACTIVATE = 0.45; // 45 % of grid points get an entrance

    public TunnelEntranceFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level  = ctx.level();
        BlockPos       origin = ctx.origin();
        long           seed   = level.getSeed();
        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;

        for (int gx = chunkX - MAX_INF; gx <= chunkX + MAX_INF; gx++) {
            if (Math.floorMod(gx, SPACING) != 0) continue;
            for (int gz = chunkZ - MAX_INF; gz <= chunkZ + MAX_INF; gz++) {
                if (Math.floorMod(gz, SPACING) != 0) continue;
                if (hash01(seed, gx, gz, 1) > ACTIVATE) continue;

                int wxc = gx * 16 + 8;
                int wzc = gz * 16 + 8;
                // Sample surface height at nearest point within this chunk
                int sx    = clamp(wxc, chunkX << 4, (chunkX << 4) + 15);
                int sz    = clamp(wzc, chunkZ << 4, (chunkZ << 4) + 15);
                int surfY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, sx, sz);
                int shaftR = SHAFT_R_MIN + (int)(hash01(seed, gx, gz, 2) * (SHAFT_R_MAX - SHAFT_R_MIN + 1));

                carveShaft(level, chunkX, chunkZ, wxc, wzc, surfY, shaftR);
            }
        }
        return true;
    }

    // -----------------------------------------------------------------------

    private void carveShaft(WorldGenLevel level, int chunkX, int chunkZ,
            int wxc, int wzc, int surfY, int shaftR) {

        int startX = chunkX << 4, startZ = chunkZ << 4;
        int minY   = level.getMinBuildHeight() + 2;
        int maxY   = level.getMaxBuildHeight() - 2;

        double sqOuter  = (double) shaftR * shaftR;
        double sqInner  = (double)(shaftR - 3) * (shaftR - 3);
        double sqCollar = (double)(shaftR + 1) * (shaftR + 1);

        // Junction sphere: centres at TUNNEL_Y=0, radius larger than shaft → clears shaft
        // walls at connection and creates a smooth bowl opening into the horizontal tunnels.
        int    jSR      = shaftR + 8;   // 20-23 blocks
        double sqJSR    = (double) jSR * jSR;

        BlockState air      = Blocks.AIR.defaultBlockState();
        BlockState concrete = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState metal    = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();
        BlockState dim      = Registration.DIM_LIGHT_BLOCK.get().defaultBlockState();
        BlockState lantern  = Registration.RED_MACHINE_LANTERN.get().defaultBlockState();
        BlockState circuit0 = Registration.MACHINE_CIRCUIT_BOARD_0.get().defaultBlockState();
        BlockState circuit1 = Registration.MACHINE_CIRCUIT_BOARD_1.get().defaultBlockState();

        for (int lx = 0; lx < 16; lx++) {
            int wx = startX + lx;
            double dx = wx - wxc, dxdx = dx * dx;

            for (int lz = 0; lz < 16; lz++) {
                int wz = startZ + lz;
                double dz   = wz - wzc;
                double h2   = dxdx + dz * dz;

                boolean inCollar = h2 <= sqCollar;
                boolean isWall   = h2 <= sqOuter && h2 > sqInner;
                boolean isCore   = h2 <= sqInner;
                boolean isOuter  = h2 > sqOuter * 0.85;

                // ── Raised collar above surface ──
                if (h2 <= sqCollar && h2 > sqInner) {
                    for (int h = 0; h <= COLLAR_H; h++) {
                        int y = surfY + h;
                        if (y > maxY) break;
                        level.setBlock(new BlockPos(wx, y, wz), concrete, 2);
                    }
                    int capY = surfY + COLLAR_H + 1;
                    if (capY <= maxY) level.setBlock(new BlockPos(wx, capY, wz), metal, 2);
                    // Lantern accent on outermost rim
                    if (isOuter && surfY + COLLAR_H + 2 <= maxY) {
                        level.setBlock(new BlockPos(wx, surfY + COLLAR_H + 2, wz), lantern, 2);
                    }
                }

                // ── Shaft wall: concrete + metal bands + circuit board panels ──
                if (isWall) {
                    for (int y = Math.max(SHAFT_BOT, minY); y <= surfY; y++) {
                        int relY = surfY - y;
                        if      (relY % 15 == 0)                       level.setBlock(new BlockPos(wx, y, wz), metal, 2);
                        else if (isOuter && relY % 10 == 5)            level.setBlock(new BlockPos(wx, y, wz), (relY % 20 == 5) ? circuit0 : circuit1, 2);
                        else                                            level.setBlock(new BlockPos(wx, y, wz), concrete, 2);
                    }
                    // Red lantern accent on outer face at intervals
                    if (isOuter) {
                        for (int y = surfY - 8; y >= Math.max(SHAFT_BOT, minY); y -= 12) {
                            level.setBlock(new BlockPos(wx, y, wz), lantern, 2);
                        }
                    }
                }

                // ── Shaft core: clear air, NO cable column, dim rings on inner wall ──
                if (isCore) {
                    for (int y = Math.max(SHAFT_BOT, minY); y <= Math.min(surfY + COLLAR_H, maxY); y++) {
                        level.setBlock(new BlockPos(wx, y, wz), air, 2);
                        // Dim light ring on inner wall surface every 12 blocks
                        if (h2 >= sqInner * 0.80 && (surfY - y) % 12 == 2) {
                            level.setBlock(new BlockPos(wx, y, wz), dim, 2);
                        }
                    }
                }

                // ── Junction sphere at TUNNEL_Y=0 (carved last — overrides shaft walls) ──
                // Sphere is wider than the shaft at its equator, creating a bowl that
                // flares the shaft opening and blends into the horizontal tunnel network.
                int jBotY = Math.max(TUNNEL_Y - jSR, minY);
                int jTopY = Math.min(TUNNEL_Y + jSR, maxY);
                for (int y = jBotY; y <= jTopY; y++) {
                    double dy     = y - TUNNEL_Y;
                    double dist3d = h2 + dy * dy;
                    if (dist3d <= sqJSR) {
                        level.setBlock(new BlockPos(wx, y, wz), air, 2);
                    }
                }
            }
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

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
}
