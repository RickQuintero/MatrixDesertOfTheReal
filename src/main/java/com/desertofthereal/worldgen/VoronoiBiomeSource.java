package com.desertofthereal.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Cellular (Voronoi) biome source — replaces the chess-board checkerboard.
 *
 * The world is divided into cells of CELL_SIZE biome-coordinates. Each cell
 * gets a jittered centre and belongs to the nearest centre (Voronoi diagram).
 * The result is large organic irregular biome blobs with smooth borders,
 * with no visible tiling pattern at any scale.
 *
 * Biome distribution by list index:
 *   [0] wastelands   ~ 45 %
 *   [1] ash_wastes   ~ 25 %
 *   [2] pod_farms    ~ 15 %
 *   [3] machine_city ~ 15 %
 *
 * The biomes list is passed through the dimension JSON so the distribution
 * and the exact biomes are data-driven.
 */
public class VoronoiBiomeSource extends BiomeSource {

    /** Cell side length in biome coordinates (1 biome coord = 4 blocks). */
    private static final int CELL_SIZE = 64; // = 256 blocks = 16 chunks

    public static final MapCodec<VoronoiBiomeSource> CODEC = RecordCodecBuilder.mapCodec(inst ->
            inst.group(
                    Biome.CODEC.listOf().fieldOf("biomes").forGetter(s -> s.biomeList)
            ).apply(inst, VoronoiBiomeSource::new));

    private final List<Holder<Biome>> biomeList;

    public VoronoiBiomeSource(List<Holder<Biome>> biomeList) {
        super();
        this.biomeList = List.copyOf(biomeList);
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return biomeList.stream();
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    public Holder<Biome> getNoiseBiome(int biomeX, int biomeY, int biomeZ, Climate.Sampler sampler) {
        return getVoronoiBiome(biomeX, biomeZ);
    }

    // -----------------------------------------------------------------------

    private Holder<Biome> getVoronoiBiome(int bx, int bz) {
        int cx = Math.floorDiv(bx, CELL_SIZE);
        int cz = Math.floorDiv(bz, CELL_SIZE);

        long nearestHash = 0;
        double nearestDist = Double.MAX_VALUE;

        // Check a 5×5 neighbourhood to handle large jitter correctly
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int nx = cx + dx, nz = cz + dz;
                long h = cellHash(nx, nz);

                // Jitter: centre moves 0–100 % of cell size in X and Z
                double jx = ((h & 0xFFFFL)) / 65536.0;
                double jz = (((h >> 16) & 0xFFFFL)) / 65536.0;

                double centerX = nx * CELL_SIZE + jx * CELL_SIZE;
                double centerZ = nz * CELL_SIZE + jz * CELL_SIZE;

                double ddx = bx - centerX;
                double ddz = bz - centerZ;
                double dist = ddx * ddx + ddz * ddz;

                if (dist < nearestDist) {
                    nearestDist = dist;
                    nearestHash = h;
                }
            }
        }

        return biomeList.get(hashToIndex(nearestHash));
    }

    /**
     * Maps a cell hash to a biome-list index with the desired distribution.
     * Handles any list size gracefully.
     */
    private int hashToIndex(long h) {
        int n = biomeList.size();
        if (n <= 0) return 0;
        int v = (int) (Math.abs(h >> 20) % 100); // 0..99
        switch (n) {
            case 1:  return 0;
            case 2:  return v < 60 ? 0 : 1;
            case 3:  return v < 45 ? 0 : v < 70 ? 1 : 2;
            default:
                // 4+ biomes: index 0=45%, 1=25%, 2=15%, 3+=split rest equally
                if (v < 45) return 0;
                if (v < 70) return 1;
                if (v < 85) return 2;
                return 3 + (int)((Math.abs(h >> 36) % Math.max(1, n - 3)));
        }
    }

    /** Bijective hash for a cell coordinate pair. */
    private static long cellHash(int x, int z) {
        long h = ((long) x * 0x9E3779B185EBCA87L) ^ ((long) z * 0xC2B2AE3D27D4EB4FL);
        h ^= h >>> 43;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 31;
        h *= 0x94D049BB133111EBL;
        h ^= h >>> 32;
        return h;
    }
}
