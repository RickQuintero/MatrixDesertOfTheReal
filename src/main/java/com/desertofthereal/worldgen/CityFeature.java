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
 * Procedural city generation inspired by Lost Cities' chunk-grid approach.
 *
 * Each 16×16 chunk is independently classified as "city" or "street" using a
 * multi-octave hash of its coordinates. City chunks get a hollow multi-floor
 * building placed within their bounds, matching the aesthetic of machine city
 * ruins. Floor height is 4 blocks; buildings are 2-8 floors.
 *
 * Placed in the wastelands biome at vegetal_decoration step so surface
 * decoration runs first and sets the dark ground before buildings appear.
 */
public class CityFeature extends Feature<NoneFeatureConfiguration> {

    public CityFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level  = ctx.level();
        BlockPos       origin = ctx.origin();
        RandomSource   random = ctx.random();
        long           seed   = level.getSeed();

        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;

        // ---- City-zone check (large blobs, similar to Lost Cities CityRarityMap) ----
        // Use two scales: "super chunk" (8x8) for large city blobs + per-chunk detail
        double zoneValue = hash01(seed, chunkX >> 3, chunkZ >> 3, 1)
                         + hash01(seed, chunkX >> 1, chunkZ >> 1, 2) * 0.35;
        zoneValue /= 1.35;
        if (zoneValue < 0.42) return false;  // not in a city zone

        // ---- Per-chunk building decision (with spacing enforcement) ----
        double buildValue = hash01(seed, chunkX, chunkZ, 7);
        if (buildValue < 0.52) return false;  // street — raised threshold for more open space

        // Spacing check: if two or more of the 4 cardinal neighbours also have buildings,
        // make this chunk a street to prevent clusters with no gaps.
        int occupiedNeighbours = 0;
        if (hash01(seed, chunkX + 1, chunkZ, 7) > 0.52 && inCityZone(seed, chunkX + 1, chunkZ)) occupiedNeighbours++;
        if (hash01(seed, chunkX - 1, chunkZ, 7) > 0.52 && inCityZone(seed, chunkX - 1, chunkZ)) occupiedNeighbours++;
        if (hash01(seed, chunkX, chunkZ + 1, 7) > 0.52 && inCityZone(seed, chunkX, chunkZ + 1)) occupiedNeighbours++;
        if (hash01(seed, chunkX, chunkZ - 1, 7) > 0.52 && inCityZone(seed, chunkX, chunkZ - 1)) occupiedNeighbours++;
        if (occupiedNeighbours >= 3 && buildValue < 0.80) return false;  // force street gaps

        // ---- Find surface height at chunk centre ----
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        int surfY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, baseX + 8, baseZ + 8);

        // ---- Building style (4 archetypes — see placeBuilding) ----
        int style  = (int)(hash01(seed, chunkX * 7, chunkZ * 11, 99) * 4);

        // ---- Building parameters — reduced height by ~50% from V2 ----
        int offX, offZ, sizeX, sizeZ, floors;
        switch (style) {
            case 0 -> { // Apartment block: medium footprint, 2-5 floors
                offX = 2; offZ = 2;
                sizeX = 8 + (int)(hash01(seed, chunkX, chunkZ, 5) * 4);
                sizeZ = 8 + (int)(hash01(seed, chunkX, chunkZ, 6) * 4);
                floors = 2 + (int)(hash01(seed, chunkX, chunkZ, 8) * 4);
            }
            case 1 -> { // Factory / warehouse: large flat footprint, 1-3 floors
                offX = 1; offZ = 1;
                sizeX = 10 + (int)(hash01(seed, chunkX, chunkZ, 5) * 4);
                sizeZ = 10 + (int)(hash01(seed, chunkX, chunkZ, 6) * 4);
                floors = 1 + (int)(hash01(seed, chunkX, chunkZ, 8) * 3);
            }
            case 2 -> { // Office building: narrow tall, 3-7 floors
                offX = 3; offZ = 3;
                sizeX = 6 + (int)(hash01(seed, chunkX, chunkZ, 5) * 4);
                sizeZ = 6 + (int)(hash01(seed, chunkX, chunkZ, 6) * 4);
                floors = 3 + (int)(hash01(seed, chunkX, chunkZ, 8) * 5);
            }
            default -> { // Industrial ruin: irregular, 2-4 floors
                offX = 1 + (int)(hash01(seed, chunkX, chunkZ, 3) * 3);
                offZ = 1 + (int)(hash01(seed, chunkX, chunkZ, 4) * 3);
                sizeX = 7 + (int)(hash01(seed, chunkX, chunkZ, 5) * 5);
                sizeZ = 7 + (int)(hash01(seed, chunkX, chunkZ, 6) * 5);
                floors = 2 + (int)(hash01(seed, chunkX, chunkZ, 8) * 3);
            }
        }
        // Clamp to chunk bounds
        sizeX = Math.min(sizeX, 14 - offX);
        sizeZ = Math.min(sizeZ, 14 - offZ);

        placeBuilding(level, random, seed, baseX, baseZ, surfY, offX, offZ, sizeX, sizeZ, floors, style);
        return true;
    }

    // -----------------------------------------------------------------------

    private void placeBuilding(WorldGenLevel level, RandomSource rand, long seed,
            int baseX, int baseZ, int surfY,
            int offX, int offZ, int sizeX, int sizeZ, int floors, int style) {

        BlockState concrete = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState metal    = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();
        BlockState lantern  = Registration.RED_MACHINE_LANTERN.get().defaultBlockState();
        BlockState air      = Blocks.AIR.defaultBlockState();

        final int FLOOR_H   = 4;

        // Style-specific parameters
        float baseDamage   = (style == 3) ? 0.35f : 0.28f; // factory/ruin = more damage
        float windowChance = (style == 2) ? 0.25f : 0.35f; // office has more windows
        boolean hasDoors   = (style != 1);                  // warehouse has no doors

        for (int floor = 0; floor < floors; floor++) {
            int floorY = surfY + floor * FLOOR_H;
            // Higher floors are more damaged (collapses from top)
            float floorDamage = baseDamage + ((float) floor / floors) * 0.20f;

            // Floor slab (skip ground floor)
            if (floor > 0) {
                for (int x = offX; x <= offX + sizeX; x++) {
                    for (int z = offZ; z <= offZ + sizeZ; z++) {
                        if (rand.nextFloat() > floorDamage * 0.5f) {
                            place(level, baseX + x, floorY, baseZ + z, concrete);
                        }
                    }
                }
            }

            // Walls
            for (int dy = 1; dy <= 3; dy++) {
                int y = floorY + dy;

                for (int x = offX; x <= offX + sizeX; x++) {
                    for (int z = offZ; z <= offZ + sizeZ; z++) {
                        boolean onWall = (x == offX || x == offX + sizeX
                                       || z == offZ || z == offZ + sizeZ);
                        if (!onWall) continue;

                        // Damage holes (increases with floor height)
                        if (rand.nextFloat() < floorDamage) continue;

                        // Door openings on ground floor
                        if (hasDoors && floor == 0 && dy == 1) {
                            if ((x == offX + sizeX / 2 && (z == offZ || z == offZ + sizeZ))
                             || (z == offZ + sizeZ / 2 && (x == offX || x == offX + sizeX))) {
                                continue;
                            }
                        }

                        // Window slits (mid-height)
                        if (dy == 2 && rand.nextFloat() < windowChance) continue;

                        // Top of floor: metal strip / dim lantern accent
                        if (dy == 3) {
                            if (rand.nextFloat() < 0.08f) { place(level, baseX+x, y, baseZ+z, lantern); continue; }
                            if (rand.nextFloat() < 0.14f) { place(level, baseX+x, y, baseZ+z, metal);   continue; }
                        }

                        place(level, baseX + x, y, baseZ + z, concrete);
                    }
                }

                // Clear interior and place interior details
                for (int x = offX + 1; x < offX + sizeX; x++) {
                    for (int z = offZ + 1; z < offZ + sizeZ; z++) {
                        place(level, baseX + x, y, baseZ + z, air);
                    }
                }
            }
        }

        // ── INTERIOR DETAILS ─────────────────────────────────────────────
        if (sizeX >= 6 && sizeZ >= 6) {
            // Support pillar in one interior quadrant (adds depth to every floor)
            int pilX = baseX + offX + 2;
            int pilZ = baseZ + offZ + 2;
            for (int floor = 0; floor < floors; floor++) {
                int floorY = surfY + floor * FLOOR_H;
                for (int dy = 1; dy <= 3; dy++) {
                    place(level, pilX, floorY + dy, pilZ,     concrete);
                    place(level, pilX+1, floorY + dy, pilZ,   concrete);
                    place(level, pilX, floorY + dy, pilZ+1,   concrete);
                    place(level, pilX+1, floorY + dy, pilZ+1, concrete);
                }
            }

            // Second pillar in opposite quadrant (larger buildings)
            if (sizeX >= 9 && sizeZ >= 9) {
                int pil2X = baseX + offX + sizeX - 3;
                int pil2Z = baseZ + offZ + sizeZ - 3;
                for (int floor = 0; floor < floors; floor++) {
                    if (rand.nextFloat() > 0.5f) { // only 50% of floor pillar2 (ruins)
                        int floorY = surfY + floor * FLOOR_H;
                        for (int dy = 1; dy <= 3; dy++) {
                            place(level, pil2X, floorY + dy, pil2Z, metal);
                        }
                    }
                }
            }
        }

        // Ground floor debris: scattered concrete rubble blocks
        int debrisCount = 3 + rand.nextInt(5);
        for (int d = 0; d < debrisCount; d++) {
            int dx = offX + 1 + rand.nextInt(Math.max(1, sizeX - 1));
            int dz = offZ + 1 + rand.nextInt(Math.max(1, sizeZ - 1));
            // Skip if in pillar zone
            if (Math.abs(dx - (offX + 2)) <= 2 && Math.abs(dz - (offZ + 2)) <= 2) continue;
            BlockState debris = (rand.nextBoolean()) ? concrete : metal;
            place(level, baseX + dx, surfY + 1, baseZ + dz, debris);
        }

        // Partial interior partition wall on some floors (feels like real building layout)
        if (floors >= 3 && sizeX >= 8 && rand.nextFloat() < 0.55f) {
            int partX = baseX + offX + sizeX / 2;
            for (int z = offZ + 2; z < offZ + sizeZ - 2; z++) {
                for (int dy = 1; dy <= 2; dy++) {
                    if (rand.nextFloat() > 0.45f) { // broken partition
                        place(level, partX, surfY + dy, baseZ + z, concrete);
                    }
                }
            }
        }
    }

    /** Returns true if (chunkX, chunkZ) falls inside a city zone (uses same logic as place()). */
    private static boolean inCityZone(long seed, int chunkX, int chunkZ) {
        double zoneValue = hash01(seed, chunkX >> 3, chunkZ >> 3, 1)
                         + hash01(seed, chunkX >> 1, chunkZ >> 1, 2) * 0.35;
        return (zoneValue / 1.35) >= 0.42;
    }

    // -----------------------------------------------------------------------

    private static void place(WorldGenLevel level, int x, int y, int z, BlockState state) {
        level.setBlock(new BlockPos(x, y, z), state, 2);
    }

    /**
     * Stable value in [0, 1) for given coordinates and salt.
     * Two-level LCG hash — gives smooth-ish distribution suitable for
     * city-blob placement (similar in spirit to Lost Cities' PerlinNoiseGenerator).
     */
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
