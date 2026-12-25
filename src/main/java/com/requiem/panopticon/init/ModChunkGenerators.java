package com.requiem.panopticon.init;

import com.requiem.panopticon.PanopticonSkies;
import com.requiem.panopticon.world.gen.IslandChunkGenerator;
import com.requiem.panopticon.world.gen.IslandBiomeSource;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.biome.BiomeSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.function.Supplier;

public class ModChunkGenerators {
    public static final DeferredRegister<MapCodec<? extends ChunkGenerator>> CHUNK_GENERATORS =
        DeferredRegister.create(Registries.CHUNK_GENERATOR, PanopticonSkies.MODID);

    public static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES =
        DeferredRegister.create(Registries.BIOME_SOURCE, PanopticonSkies.MODID);

    public static final Supplier<MapCodec<? extends ChunkGenerator>> ISLAND_GENERATOR =
        CHUNK_GENERATORS.register("island", () -> IslandChunkGenerator.CODEC);

    public static final Supplier<MapCodec<? extends BiomeSource>> ISLAND_BIOME_SOURCE =
        BIOME_SOURCES.register("island_biome_source", () -> IslandBiomeSource.CODEC);

    public static void register(IEventBus modEventBus) {
        CHUNK_GENERATORS.register(modEventBus);
        BIOME_SOURCES.register(modEventBus);
    }
}
