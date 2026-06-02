package com.desertofthereal.worldgen;

import com.desertofthereal.setup.Registration;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Replaces SurfaceDecorationFeature for wasteland and ash_wastes biomes.
 *
 * Instead of painting everything with a single block (ash or scorched_earth),
 * this feature creates LARGE PATCHES of different surface materials, telling
 * the visual story of decades of industrial destruction and machine activity.
 *
 * Materials used (mixed by multi-octave noise):
 *   – ash_block           (grey, powdery — where machines processed humans)
 *   – scorched_earth      (dark brown — ancient burned soil)
 *   – gravel              (rubble fields)
 *   – smooth_basalt       (industrial concrete pads)
 *   – cobblestone         (collapsed stone debris)
 *   – blackstone          (deep machine material exposed to surface)
 *   – cracked_stone_bricks (ruins of human-era structures)
 *   – soul_sand           (dark dust — very rare)
 *
 * A "coarse" hash (chunk resolution) sets the broad patch identity.
 * A "fine" hash (4-block resolution) adds internal variation.
 * This creates smooth patch transitions that change visually every ~30-60 blocks.
 */
public class SurfaceVarietyFeature extends Feature<NoneFeatureConfiguration> {

    // Populated in place() on first call (after registration is complete).
    // Volatile so the reference is safely published across threads.
    private static volatile BlockState[] materials = null;

    private static BlockState[] getMaterials() {
        BlockState[] m = materials;
        if (m == null) {
            m = new BlockState[]{
                Registration.ASH_BLOCK.get().defaultBlockState(),
                Registration.SCORCHED_EARTH_BLOCK.get().defaultBlockState(),
                Blocks.GRAVEL.defaultBlockState(),
                Blocks.SMOOTH_BASALT.defaultBlockState(),
                Blocks.COBBLESTONE.defaultBlockState(),
                Blocks.BLACKSTONE.defaultBlockState(),
                Blocks.CRACKED_STONE_BRICKS.defaultBlockState(),
                Blocks.SOUL_SAND.defaultBlockState()
            };
            materials = m;
        }
        return m;
    }

    public SurfaceVarietyFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level  = ctx.level();
        BlockPos       origin = ctx.origin();
        long           seed   = level.getSeed();

        BlockState[] MATERIALS = getMaterials();

        int startX = (origin.getX() >> 4) << 4;
        int startZ = (origin.getZ() >> 4) << 4;
        int minY   = level.getMinBuildHeight() + 1;

        for (int lx = 0; lx < 16; lx++) {
            int wx = startX + lx;

            for (int lz = 0; lz < 16; lz++) {
                int wz = startZ + lz;
                int topY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, wx, wz);
                if (topY <= minY) continue;

                BlockPos surfPos  = new BlockPos(wx, topY - 1, wz);
                BlockState surfBs = level.getBlockState(surfPos);

                // Only replace vanilla organic surface blocks
                if (!isOrganicSurface(surfBs)) continue;

                // ---- Multi-octave patch noise ----
                // Coarse: changes at chunk scale (~16 blocks) — determines patch identity
                double coarse = noise(seed, wx >> 4, wz >> 4, 1);
                // Medium: changes at ~4-block scale — adds internal variety
                double medium = noise(seed, wx >> 2, wz >> 2, 2) * 0.35;
                // Fine: per-block micro-variation
                double fine   = noise(seed, wx, wz, 3) * 0.12;

                double combined = (coarse + medium + fine) / 1.47; // normalize ~[0,1]

                // ---- Select material ----
                BlockState top;
                BlockState sub;   // 1-2 blocks below the surface
                if (combined < 0.14) {
                    top = MATERIALS[0]; sub = MATERIALS[0]; // ash
                } else if (combined < 0.27) {
                    top = MATERIALS[1]; sub = MATERIALS[1]; // scorched_earth
                } else if (combined < 0.39) {
                    top = MATERIALS[2]; sub = MATERIALS[1]; // gravel / scorched sub
                } else if (combined < 0.51) {
                    top = MATERIALS[3]; sub = MATERIALS[1]; // smooth_basalt / scorched
                } else if (combined < 0.62) {
                    top = MATERIALS[4]; sub = MATERIALS[3]; // cobblestone / basalt
                } else if (combined < 0.73) {
                    top = MATERIALS[5]; sub = MATERIALS[1]; // blackstone / scorched
                } else if (combined < 0.86) {
                    top = MATERIALS[6]; sub = MATERIALS[4]; // cracked_stone_bricks
                } else {
                    top = MATERIALS[7]; sub = MATERIALS[0]; // soul_sand / ash sub
                }

                this.setBlock(level, surfPos, top);

                // Replace 1-3 blocks below with subsurface material
                for (int dy = 1; dy <= 3; dy++) {
                    BlockPos below = new BlockPos(wx, topY - 1 - dy, wz);
                    if (level.getBlockState(below).getBlock() == Blocks.DIRT
                            || level.getBlockState(below).getBlock() == Blocks.GRASS_BLOCK
                            || isOrganicSurface(level.getBlockState(below))) {
                        this.setBlock(level, below, sub);
                    } else break;
                }

                // Kill vegetation above
                BlockPos abovePos = new BlockPos(wx, topY, wz);
                BlockState above  = level.getBlockState(abovePos);
                if (above.is(BlockTags.LEAVES) || above.is(BlockTags.SAPLINGS)
                        || above.is(BlockTags.SMALL_FLOWERS) || above.is(BlockTags.FLOWERS)
                        || above.getBlock() == Blocks.SHORT_GRASS
                        || above.getBlock() == Blocks.TALL_GRASS
                        || above.getBlock() == Blocks.DEAD_BUSH
                        || above.getBlock() == Blocks.SNOW) {
                    this.setBlock(level, abovePos, Blocks.AIR.defaultBlockState());
                }
            }
        }
        return true;
    }

    // -----------------------------------------------------------------------

    private static boolean isOrganicSurface(BlockState s) {
        var b = s.getBlock();
        return b == Blocks.GRASS_BLOCK || b == Blocks.MYCELIUM || b == Blocks.PODZOL
                || b == Blocks.DIRT || b == Blocks.COARSE_DIRT || b == Blocks.DIRT_PATH
                || b == Blocks.ROOTED_DIRT || b == Blocks.SNOW_BLOCK || b == Blocks.POWDER_SNOW
                || b == Blocks.MUD || b == Blocks.CLAY
                || s.is(BlockTags.SAND);
    }

    /** Stable value in [0,1) — two-step bijective hash. */
    private static double noise(long worldSeed, int x, int z, int salt) {
        long h = worldSeed ^ ((long) x * 6364136223846793005L)
                           ^ ((long) z * 1442695040888963407L)
                           ^ ((long) salt * 2246822519L);
        h ^= h >>> 30; h *= 0xbf58476d1ce4e5b9L;
        h ^= h >>> 27; h *= 0x94d049bb133111ebL;
        h ^= h >>> 31;
        return (Math.abs(h) % 10000) / 10000.0;
    }
}
