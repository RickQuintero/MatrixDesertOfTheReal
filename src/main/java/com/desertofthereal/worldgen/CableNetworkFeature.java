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
 * Generates a planetary cable network — the machine civilization's
 * primary interconnect system.
 *
 * On a deterministic grid (every SPACING chunks), E-W and N-S cable lines
 * run continuously across the surface. Each cable line is:
 *   - 2 blocks wide: ruined_metal on the centre, ruined_concrete beside it
 *   - Placed directly ON the surface (adapts to terrain height)
 *   - Every POLE_INTERVAL world blocks: a 4-block tall ruined_metal support pole
 *   - At grid crossings: a 3×3 "junction box" raised 1 block above ground
 *
 * The result: a massive visible network of cables and pylons connecting
 * every part of the landscape. The player cannot walk far without crossing one.
 */
public class CableNetworkFeature extends Feature<NoneFeatureConfiguration> {

    private static final int SPACING       = 8;    // cable route every 8 chunks = 128 blocks
    private static final int POLE_INTERVAL = 16;   // support pole every 16 world blocks
    private static final int MAX_INF       = 1;    // cable lines within 1 chunk of us

    public CableNetworkFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level  = ctx.level();
        BlockPos       origin = ctx.origin();

        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;
        int startX = chunkX << 4;
        int startZ = chunkZ << 4;

        BlockState metal    = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();
        BlockState concrete = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();

        boolean placed = false;

        // ---- E-W cable lines (constant world-Z) ----
        for (int routeZ = chunkZ - MAX_INF; routeZ <= chunkZ + MAX_INF; routeZ++) {
            if (Math.floorMod(routeZ, SPACING) != 0) continue;
            int cableWorldZ = routeZ * 16 + 8;   // cable runs at centre of route chunk

            for (int lx = 0; lx < 16; lx++) {
                int worldX = startX + lx;
                // Find where the cable Z falls within this chunk
                int localZ = cableWorldZ - startZ;
                if (localZ < 0 || localZ > 15) continue; // cable Z not in this chunk

                // Place the 2-wide cable at cableWorldZ and cableWorldZ+1
                for (int dz = 0; dz <= 1; dz++) {
                    int wz = cableWorldZ + dz;
                    if (wz - startZ < 0 || wz - startZ > 15) continue;
                    int surfY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, worldX, wz);
                    BlockState mat = (dz == 0) ? metal : concrete;
                    level.setBlock(new BlockPos(worldX, surfY, wz), mat, 2);
                    placed = true;
                }

                // Support pole every POLE_INTERVAL along X
                if (worldX % POLE_INTERVAL == 0) {
                    int wz = cableWorldZ;
                    int surfY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, worldX, wz);
                    for (int h = 1; h <= 4; h++) {
                        level.setBlock(new BlockPos(worldX, surfY + h, wz), metal, 2);
                    }
                }

                // Junction box where E-W and N-S routes cross
                if (Math.floorMod(chunkX, SPACING) == 0
                    && worldX == chunkX * 16 + 8) {
                    placeJunctionBox(level, worldX, cableWorldZ, metal, concrete);
                    placed = true;
                }
            }
        }

        // ---- N-S cable lines (constant world-X) ----
        for (int routeX = chunkX - MAX_INF; routeX <= chunkX + MAX_INF; routeX++) {
            if (Math.floorMod(routeX, SPACING) != 0) continue;
            int cableWorldX = routeX * 16 + 8;

            for (int lz = 0; lz < 16; lz++) {
                int worldZ = startZ + lz;
                int localX = cableWorldX - startX;
                if (localX < 0 || localX > 15) continue;

                for (int dx = 0; dx <= 1; dx++) {
                    int wx = cableWorldX + dx;
                    if (wx - startX < 0 || wx - startX > 15) continue;
                    int surfY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, wx, worldZ);
                    BlockState mat = (dx == 0) ? metal : concrete;
                    level.setBlock(new BlockPos(wx, surfY, worldZ), mat, 2);
                    placed = true;
                }

                if (worldZ % POLE_INTERVAL == 0) {
                    int wx = cableWorldX;
                    int surfY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, wx, worldZ);
                    for (int h = 1; h <= 4; h++) {
                        level.setBlock(new BlockPos(wx, surfY + h, worldZ), metal, 2);
                    }
                }
            }
        }

        return placed;
    }

    private static void placeJunctionBox(WorldGenLevel level,
            int wx, int wz, BlockState metal, BlockState concrete) {
        int surfY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, wx, wz);
        // 3×3 raised platform
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setBlock(new BlockPos(wx + dx, surfY + 1, wz + dz), concrete, 2);
            }
        }
        // Central metal post
        for (int h = 2; h <= 5; h++) {
            level.setBlock(new BlockPos(wx, surfY + h, wz), metal, 2);
        }
    }
}
