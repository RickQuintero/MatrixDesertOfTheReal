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
 * Carves a 3×4 shaft from the surface down to Y=30, with a ruined_concrete
 * frame. Acts as a visible entrance to the underground tunnel network.
 */
public class TunnelEntranceFeature extends Feature<NoneFeatureConfiguration> {

    private static final int SHAFT_W  = 3;
    private static final int SHAFT_D  = 4;
    private static final int SHAFT_TO = 30;

    public TunnelEntranceFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level  = ctx.level();
        BlockPos       origin = ctx.origin();

        int surfY  = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, origin.getX(), origin.getZ());
        int x0     = origin.getX();
        int z0     = origin.getZ();

        BlockState air      = Blocks.AIR.defaultBlockState();
        BlockState concrete = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState dim      = Registration.DIM_LIGHT_BLOCK.get().defaultBlockState();

        // Carve shaft downward
        for (int y = surfY; y >= SHAFT_TO; y--) {
            for (int dx = 0; dx < SHAFT_W; dx++) {
                for (int dz = 0; dz < SHAFT_D; dz++) {
                    this.setBlock(level, new BlockPos(x0 + dx, y, z0 + dz), air);
                }
            }
        }

        // Concrete frame around shaft opening at surface
        for (int side = -1; side <= SHAFT_W; side++) {
            this.setBlock(level, new BlockPos(x0 + side, surfY, z0 - 1), concrete);
            this.setBlock(level, new BlockPos(x0 + side, surfY, z0 + SHAFT_D), concrete);
        }
        for (int side = 0; side < SHAFT_D; side++) {
            this.setBlock(level, new BlockPos(x0 - 1, surfY, z0 + side), concrete);
            this.setBlock(level, new BlockPos(x0 + SHAFT_W, surfY, z0 + side), concrete);
        }

        // Floor at the bottom
        for (int dx = 0; dx < SHAFT_W; dx++) {
            for (int dz = 0; dz < SHAFT_D; dz++) {
                this.setBlock(level, new BlockPos(x0 + dx, SHAFT_TO - 1, z0 + dz), concrete);
            }
        }

        // Dim lights every 8 blocks down one wall
        for (int y = surfY; y >= SHAFT_TO; y -= 8) {
            this.setBlock(level, new BlockPos(x0 - 1, y, z0), dim);
        }

        return true;
    }
}
