package com.requiem.panopticon.world.gen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.Biomes;

import java.util.stream.Stream;

public class IslandBiomeSource extends BiomeSource {
    public static final MapCodec<IslandBiomeSource> CODEC = RecordCodecBuilder.mapCodec(instance ->
        instance.group(
            Biome.CODEC.fieldOf("center_biome").forGetter(IslandBiomeSource::getCenterBiome),
            Biome.CODEC.fieldOf("edge_biome").forGetter(IslandBiomeSource::getEdgeBiome)
        ).apply(instance, IslandBiomeSource::new)
    );

    private static final int CENTER_RADIUS = 250;

    private final Holder<Biome> centerBiome;
    private final Holder<Biome> edgeBiome;

    public IslandBiomeSource(Holder<Biome> centerBiome, Holder<Biome> edgeBiome) {
        this.centerBiome = centerBiome;
        this.edgeBiome = edgeBiome;
    }

    public Holder<Biome> getCenterBiome() {
        return centerBiome;
    }

    public Holder<Biome> getEdgeBiome() {
        return edgeBiome;
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.of(centerBiome, edgeBiome);
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        double distance = Math.sqrt((double) x * x + (double) z * z) * 4.0;
        return distance < CENTER_RADIUS ? centerBiome : edgeBiome;
    }
}
