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
 * Circular hovercraft access shaft — carves a wide (radius 12-15, diameter 24-30)
 * circular shaft from the surface down to Y=10.
 *
 * Features:
 *   - Circular cross-section (matches the concept art oval/circle shapes)
 *   - 3-block-thick concrete wall with metal band every 15 Y
 *   - Raised collar 3 blocks above surface
 *   - Machine cable column running the full shaft length at center
 *   - Red_machine_lantern accents on wall at intervals
 *   - Circuit board panels on wall face
 *   - Concrete ceiling seal prevents water leaking in
 */
public class TunnelEntranceFeature extends Feature<NoneFeatureConfiguration> {

    private static final int SHAFT_BOTTOM = 10;
    private static final int COLLAR_H     = 3;

    public TunnelEntranceFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level  = ctx.level();
        BlockPos       origin = ctx.origin();
        var            random = ctx.random();

        int radius = 12 + random.nextInt(4);  // 12-15 → diameter 24-30
        int cx     = origin.getX();
        int cz     = origin.getZ();
        int surfY  = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, cx, cz);
        int bottomY = Math.max(SHAFT_BOTTOM, level.getMinBuildHeight() + 2);
        int maxY    = level.getMaxBuildHeight() - 2;

        double sqOuter = (double) radius * radius;
        double sqInner = (double)(radius - 3) * (radius - 3);
        double sqCollar = (double)(radius + 1) * (radius + 1);

        BlockState air      = Blocks.AIR.defaultBlockState();
        BlockState concrete = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState metal    = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();
        BlockState dim      = Registration.DIM_LIGHT_BLOCK.get().defaultBlockState();
        BlockState lantern  = Registration.RED_MACHINE_LANTERN.get().defaultBlockState();
        BlockState cableY   = Registration.MACHINE_CABLE.get().defaultBlockState();
        BlockState circuit0 = Registration.MACHINE_CIRCUIT_BOARD_0.get().defaultBlockState();
        BlockState circuit1 = Registration.MACHINE_CIRCUIT_BOARD_1.get().defaultBlockState();

        int startX = (cx >> 4) << 4;
        int startZ = (cz >> 4) << 4;

        for (int lx = 0; lx < 16; lx++) {
            int wx = startX + lx;
            double dx = wx - cx, dxdx = dx * dx;

            for (int lz = 0; lz < 16; lz++) {
                int wz = startZ + lz;
                double dz = wz - cz;
                double h2 = dxdx + dz * dz;

                if (h2 > sqCollar) continue;

                boolean isCollarRing = (h2 > sqOuter && h2 <= sqCollar);
                boolean isWall       = (h2 > sqInner && h2 <= sqOuter);
                boolean isCore       = (h2 <= sqInner);
                boolean isOuterFace  = (h2 > sqOuter * 0.88);

                // ── Raised collar (concrete ring above surface) ──
                if (isCollarRing || isWall) {
                    for (int h = 0; h <= COLLAR_H; h++) {
                        int y = surfY + h;
                        if (y > maxY) break;
                        level.setBlock(new BlockPos(wx, y, wz), concrete, 2);
                    }
                    // Metal cap on top of collar
                    int capY = surfY + COLLAR_H + 1;
                    if (capY <= maxY) level.setBlock(new BlockPos(wx, capY, wz), metal, 2);
                    // Lantern accent on top rim
                    if (isOuterFace && surfY + COLLAR_H + 2 <= maxY) {
                        level.setBlock(new BlockPos(wx, surfY + COLLAR_H + 2, wz), lantern, 2);
                    }
                }

                // ── Shaft wall (concrete + metal bands + circuit panels) ──
                if (isWall) {
                    for (int y = bottomY; y <= surfY; y++) {
                        int relY = surfY - y;
                        if (relY % 15 == 0) {
                            level.setBlock(new BlockPos(wx, y, wz), metal, 2);
                        } else if (isOuterFace && relY % 10 == 5) {
                            // Circuit board panels on outer face every 10 Y
                            level.setBlock(new BlockPos(wx, y, wz),
                                    (relY % 20 == 5) ? circuit0 : circuit1, 2);
                        } else {
                            level.setBlock(new BlockPos(wx, y, wz), concrete, 2);
                        }
                    }
                    // Red lantern on wall face every 12 blocks down
                    if (isOuterFace) {
                        for (int y = surfY - 6; y >= bottomY; y -= 12) {
                            level.setBlock(new BlockPos(wx, y, wz), lantern, 2);
                        }
                    }
                }

                // ── Core (clear air + machine cable centre column) ──
                if (isCore) {
                    for (int y = bottomY; y <= surfY + COLLAR_H; y++) {
                        level.setBlock(new BlockPos(wx, y, wz), air, 2);

                        // Cable column at exact center (±1 block)
                        if (Math.abs(dx) < 1.5 && Math.abs(dz) < 1.5 && y % 4 == 0) {
                            level.setBlock(new BlockPos(wx, y, wz), cableY, 2);
                        }

                        // Dim light ring near ceiling at intervals
                        if (h2 >= sqInner * 0.80 && y % 12 == 2) {
                            level.setBlock(new BlockPos(wx, y, wz), dim, 2);
                        }
                    }
                }

                // ── Water seal: concrete floor at bottom and seal above collar ──
                if (h2 <= sqOuter) {
                    if (bottomY - 1 >= level.getMinBuildHeight()) {
                        level.setBlock(new BlockPos(wx, bottomY - 1, wz), concrete, 2);
                    }
                    // Seal above collar top to prevent water runoff
                    int sealY = surfY + COLLAR_H + 3;
                    if (sealY <= maxY) {
                        BlockState above = level.getBlockState(new BlockPos(wx, sealY, wz));
                        if (!above.isAir()) level.setBlock(new BlockPos(wx, sealY, wz), concrete, 2);
                    }
                }
            }
        }

        return true;
    }
}
