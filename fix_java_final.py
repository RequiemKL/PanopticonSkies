import os

print("🔧 Финальное исправление Java-файлов для NeoForge 1.21.1...")

island_gen_code = """package com.requiem.panopticon.world.gen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class IslandChunkGenerator extends ChunkGenerator {
    public static final MapCodec<IslandChunkGenerator> CODEC = RecordCodecBuilder.create(instance ->
        instance.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(gen -> gen.biomeSource)
        ).apply(instance, IslandChunkGenerator::new)
    );

    private final BiomeSource biomeSource;
    private static final int ISLAND_RADIUS = 400;
    private static final int ISLAND_HEIGHT = 128;
    private static final int STALACTITE_DEPTH = 64;

    public IslandChunkGenerator(BiomeSource biomeSource) {
        super(biomeSource);
        this.biomeSource = biomeSource;
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public int getSeaLevel() {
        return 63;
    }

    @Override
    public int getMinY() {
        return -64;
    }

    @Override
    public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biome, StructureManager structureManager, ChunkAccess chunk, GenerationStep.Carving step) {
    }

    @Override
    public void buildSurface(WorldGenRegion level, StructureManager structureManager, RandomState random, ChunkAccess chunk) {
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion level) {
    }

    @Override
    public int getGenDepth() {
        return 384;
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(RandomState random, StructureManager structureManager, ChunkAccess chunk) {
        return CompletableFuture.supplyAsync(() -> {
            this.baseFill(chunk, random);
            return chunk;
        }, Runnable::run);
    }

    private void baseFill(ChunkAccess chunk, RandomState random) {
        BlockPos chunkPos = chunk.getPos().getWorldPosition();
        int chunkX = chunkPos.getX();
        int chunkZ = chunkPos.getZ();

        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int worldX = chunkX + x;
                int worldZ = chunkZ + z;
                double distance = Math.sqrt(worldX * worldX + worldZ * worldZ);

                if (distance <= ISLAND_RADIUS) {
                    generateIslandColumn(chunk, x, z, worldX, worldZ, distance);
                }
            }
        }
    }

    private void generateIslandColumn(ChunkAccess chunk, int localX, int localZ, int worldX, int worldZ, double distance) {
        double normalizedDistance = distance / ISLAND_RADIUS;
        int baseHeight = (int) (ISLAND_HEIGHT * (1.0 - normalizedDistance * 0.3));

        for (int y = baseHeight; y > baseHeight - 4; y--) {
            chunk.setBlockState(new BlockPos(localX, y, localZ), Blocks.STONE.defaultBlockState(), false);
        }
        chunk.setBlockState(new BlockPos(localX, baseHeight, localZ), Blocks.GRASS_BLOCK.defaultBlockState(), false);
        generateStalactites(chunk, localX, localZ, worldX, worldZ, baseHeight);
    }

    private void generateStalactites(ChunkAccess chunk, int localX, int localZ, int worldX, int worldZ, int topHeight) {
        double stalactiteFactor = Math.sin(worldX * 0.1) * Math.cos(worldZ * 0.1);
        int stalactiteLength = (int) (STALACTITE_DEPTH * (0.5 + stalactiteFactor * 0.5));

        for (int y = topHeight - 4; y > topHeight - 4 - stalactiteLength; y--) {
            chunk.setBlockState(new BlockPos(localX, y, localZ), Blocks.STONE.defaultBlockState(), false);
        }
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        double distance = Math.sqrt(x * x + z * z);
        if (distance <= ISLAND_RADIUS) {
            double normalizedDistance = distance / ISLAND_RADIUS;
            return (int) (ISLAND_HEIGHT * (1.0 - normalizedDistance * 0.3));
        }
        return -64;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        double distance = Math.sqrt(x * x + z * z);
        if (distance <= ISLAND_RADIUS) {
            double normalizedDistance = distance / ISLAND_RADIUS;
            int height = (int) (ISLAND_HEIGHT * (1.0 - normalizedDistance * 0.3));
            BlockState[] states = new BlockState[level.getHeight()];
            for (int i = 0; i < states.length; i++) {
                states[i] = Blocks.AIR.defaultBlockState();
            }
            for (int y = 0; y < height; y++) {
                states[y] = Blocks.STONE.defaultBlockState();
            }
            return new NoiseColumn(-64, states);
        }
        return new NoiseColumn(-64, new BlockState[0]);
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {
        info.add("Panopticon Skies Island Generator");
    }
}
"""

with open("src/main/java/com/requiem/panopticon/world/gen/IslandChunkGenerator.java", "w") as f:
    f.write(island_gen_code)

mod_gen_code = """package com.requiem.panopticon.init;

import com.requiem.panopticon.PanopticonSkies;
import com.requiem.panopticon.world.gen.IslandChunkGenerator;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.function.Supplier;

public class ModChunkGenerators {
    public static final DeferredRegister<MapCodec<? extends ChunkGenerator>> CHUNK_GENERATORS =
        DeferredRegister.create(Registries.CHUNK_GENERATOR, PanopticonSkies.MODID);

    public static final Supplier<MapCodec<? extends ChunkGenerator>> ISLAND_GENERATOR =
        CHUNK_GENERATORS.register("island", () -> IslandChunkGenerator.CODEC);

    public static void register(IEventBus modEventBus) {
        CHUNK_GENERATORS.register(modEventBus);
    }
}
"""

with open("src/main/java/com/requiem/panopticon/init/ModChunkGenerators.java", "w") as f:
    f.write(mod_gen_code)

print("✅ Файлы исправлены! Добавлен getSeaLevel() и исправлен тип Codec на MapCodec.")
