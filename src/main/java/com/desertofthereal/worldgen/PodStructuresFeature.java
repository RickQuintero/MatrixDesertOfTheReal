package com.desertofthereal.worldgen;

import com.desertofthereal.setup.Registration;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Places a 3×3 grid of pod units on the surface of the pod_farms biome.
 *
 * Each pod unit is a 3×3 block cage:
 *   - Ruined_metal walls (2 blocks tall)
 *   - Ash_block floor
 *   - Open top (no roof)
 *   - One dim_light block on the back wall
 *
 * Nine pods arranged with 1-block gaps between them form the harvesting array.
 * The whole structure is bordered by a low ruined_concrete perimeter wall.
 */
public class PodStructuresFeature extends Feature<NoneFeatureConfiguration> {

    private static final int POD_SIZE    = 3;  // inner dimension of each pod
    private static final int POD_GAP     = 1;  // gap between pods
    private static final int GRID        = 3;  // 3×3 grid of pods
    private static final int ARRAY_SPAN  = GRID * (POD_SIZE + POD_GAP) - POD_GAP; // total footprint

    public PodStructuresFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level  = ctx.level();
        BlockPos       origin = ctx.origin();
        RandomSource   random = ctx.random();

        int surfY  = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, origin.getX(), origin.getZ());
        int x0     = origin.getX() - ARRAY_SPAN / 2;
        int z0     = origin.getZ() - ARRAY_SPAN / 2;

        BlockState metal    = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();
        BlockState concrete = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState ash      = Registration.ASH_BLOCK.get().defaultBlockState();
        BlockState dim      = Registration.DIM_LIGHT_BLOCK.get().defaultBlockState();
        BlockState air      = Blocks.AIR.defaultBlockState();

        // Outer perimeter wall (1 block tall)
        int border = ARRAY_SPAN + 2;
        for (int dx = -1; dx <= ARRAY_SPAN; dx++) {
            setB(level, x0 + dx, surfY, z0 - 1, concrete);
            setB(level, x0 + dx, surfY, z0 + ARRAY_SPAN, concrete);
        }
        for (int dz = 0; dz < ARRAY_SPAN; dz++) {
            setB(level, x0 - 1,           surfY, z0 + dz, concrete);
            setB(level, x0 + ARRAY_SPAN,  surfY, z0 + dz, concrete);
        }

        // Place each of the 3×3 pod units
        for (int gi = 0; gi < GRID; gi++) {
            for (int gj = 0; gj < GRID; gj++) {
                int px = x0 + gi * (POD_SIZE + POD_GAP);
                int pz = z0 + gj * (POD_SIZE + POD_GAP);
                placePodUnit(level, random, px, pz, surfY, metal, ash, dim, air);
            }
        }

        return true;
    }

    private static void placePodUnit(WorldGenLevel level, RandomSource rand,
            int px, int pz, int surfY,
            BlockState metal, BlockState ash, BlockState dim, BlockState air) {

        // Ash floor
        for (int dx = 0; dx < POD_SIZE; dx++) {
            for (int dz = 0; dz < POD_SIZE; dz++) {
                setB(level, px + dx, surfY, pz + dz, ash);
            }
        }

        // Metal walls (2 tall) — with intentional damage on some blocks
        for (int wall = 0; wall < POD_SIZE + 2; wall++) {
            // North wall
            for (int dy = 1; dy <= 2; dy++) {
                if (rand.nextFloat() < 0.15f) continue;  // damage hole
                setB(level, px + wall - 1, surfY + dy, pz - 1, metal);
            }
            // South wall
            for (int dy = 1; dy <= 2; dy++) {
                if (rand.nextFloat() < 0.15f) continue;
                setB(level, px + wall - 1, surfY + dy, pz + POD_SIZE, metal);
            }
            // West wall
            for (int dy = 1; dy <= 2; dy++) {
                if (rand.nextFloat() < 0.15f) continue;
                setB(level, px - 1, surfY + dy, pz + wall - 1, metal);
            }
            // East wall
            for (int dy = 1; dy <= 2; dy++) {
                if (rand.nextFloat() < 0.15f) continue;
                setB(level, px + POD_SIZE, surfY + dy, pz + wall - 1, metal);
            }
        }

        // One dim_light on the back wall interior
        setB(level, px, surfY + 2, pz, dim);

        // Clear interior
        for (int dx = 0; dx < POD_SIZE; dx++) {
            for (int dz = 0; dz < POD_SIZE; dz++) {
                setB(level, px + dx, surfY + 1, pz + dz, air);
                setB(level, px + dx, surfY + 2, pz + dz, air);
            }
        }
    }

    private static void setB(WorldGenLevel level, int x, int y, int z, BlockState state) {
        level.setBlock(new BlockPos(x, y, z), state, 2);
    }
}
