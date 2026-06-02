package com.desertofthereal.worldgen;

import com.desertofthereal.setup.Registration;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Carves large vertical shafts from the surface deep into the underground.
 *
 * These look like deliberate machine-bored access points connecting the
 * surface to the underground tunnel network. They are NOT random caves —
 * they are wide (diameter 10-30 blocks), deep (to Y=-50), and
 * have engineered features inside them.
 *
 * Interior:
 *   - Circular cross-section (like tunnels but vertical)
 *   - ruined_concrete rim and walls at intervals
 *   - ruined_metal support bands every 20 blocks
 *   - dim_light blocks on the wall (sparse)
 *   - Central chain column (purpose: cable/elevator shaft)
 */
public class VerticalShaftFeature extends Feature<NoneFeatureConfiguration> {

    private static final int SHAFT_BOTTOM = -50;

    public VerticalShaftFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level  = ctx.level();
        BlockPos       origin = ctx.origin();
        var            random = ctx.random();

        int radius = 5 + random.nextInt(11);    // 5-15 → diameter 10-30
        int cx     = origin.getX();
        int cz     = origin.getZ();
        int surfY  = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, cx, cz);
        int bottomY = Math.max(SHAFT_BOTTOM, level.getMinBuildHeight() + 2);

        double sqOuter  = (double) radius * radius;
        double sqInner  = (double) (radius - 2) * (radius - 2);
        double sqRim    = (double) (radius + 1) * (radius + 1);

        BlockState concrete = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState metal    = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();
        BlockState dim      = Registration.DIM_LIGHT_BLOCK.get().defaultBlockState();
        BlockState chain    = Blocks.CHAIN.defaultBlockState();
        BlockState air      = Blocks.AIR.defaultBlockState();
        BlockState lamp     = Blocks.REDSTONE_LAMP.defaultBlockState()
                                .setValue(BlockStateProperties.LIT, true);

        int startX = (cx >> 4) << 4;
        int startZ = (cz >> 4) << 4;

        for (int lx = 0; lx < 16; lx++) {
            int wx = startX + lx;
            int dx = wx - cx;
            double dxdx = (double) dx * dx;

            for (int lz = 0; lz < 16; lz++) {
                int wz = startZ + lz;
                int dz = wz - cz;
                double horiz2 = dxdx + (double) dz * dz;

                if (horiz2 > sqRim) continue;

                boolean isRim  = (horiz2 <= sqRim  && horiz2 > sqOuter);
                boolean isWall = (horiz2 <= sqOuter && horiz2 > sqInner);
                boolean isCore = (horiz2 <= sqInner);

                for (int y = bottomY; y <= surfY + 2; y++) {
                    int relY = y - surfY;

                    if (isRim) {
                        // Rim: concrete collar sticking up 2 blocks above surface
                        if (relY >= 0 && relY <= 2) {
                            level.setBlock(new BlockPos(wx, y, wz), concrete, 2);
                        }
                        continue;
                    }

                    if (isWall) {
                        // Wall: concrete normally, metal bands every 20 blocks
                        if ((y - surfY) % 20 == 0) {
                            level.setBlock(new BlockPos(wx, y, wz), metal, 2);
                        } else if ((y - surfY) % 20 == 1 && horiz2 > sqOuter * 0.9 && random.nextInt(8) == 0) {
                            level.setBlock(new BlockPos(wx, y, wz), dim, 2);
                        } else {
                            level.setBlock(new BlockPos(wx, y, wz), concrete, 2);
                        }
                        continue;
                    }

                    if (isCore) {
                        level.setBlock(new BlockPos(wx, y, wz), air, 2);

                        // Central chain column
                        if (dx == 0 && dz == 0 && y % 3 == 0) {
                            level.setBlock(new BlockPos(wx, y, wz), chain, 2);
                        }
                        // Occasional lamp on inner wall
                        if (horiz2 >= sqInner * 0.85 && y % 16 == 0) {
                            level.setBlock(new BlockPos(wx, y, wz), lamp, 2);
                        }
                    }
                }
            }
        }
        return true;
    }
}
