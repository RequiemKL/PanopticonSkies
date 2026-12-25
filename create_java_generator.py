import os

print("🔧 Создаем архитектурно чистый Java ChunkGenerator...")

# 1. Создаем папки
os.makedirs("src/main/java/com/requiem/panopticon/world/gen", exist_ok=True)
os.makedirs("src/main/java/com/requiem/panopticon/init", exist_ok=True)

# 2. Пишем IslandChunkGenerator.java
generator_code = """package com.requiem.panopticon.world.gen;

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
import net.minecraft.world.level.levelgen.blending.Blender;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class IslandChunkGenerator extends ChunkGenerator {
    
    // Архитектурно чистый Codec для 1.21.1
    public static final MapCodec<IslandChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(instance ->
        instance.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(IslandChunkGenerator::getBiomeSource)
        ).apply(instance, IslandChunkGenerator::new)
    );

    private final BiomeSource biomeSource;
    
    // Константы формы острова
    private static final int MAX_RADIUS = 400;      // Радиус 400 = диаметр 800
    private static final int FALLOFF_START = 350;   // Начало плавного спуска
    private static final int BASE_HEIGHT = 100;     // Высота плато
    private static final int ISLAND_THICKNESS = 40; // Толщина острова (от 60 до 100)

    public IslandChunkGenerator(BiomeSource biomeSource) {
        super(biomeSource);
        this.biomeSource = biomeSource;
    }

    public BiomeSource getBiomeSource() {
        return this.biomeSource;
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public int getSeaLevel() {
        return 0;
    }

    @Override
    public int getMinY() {
        return -64;
    }

    @Override
    public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biome, StructureManager structureManager, ChunkAccess chunk, GenerationStep.Carving step) {
        // Пещеры отключены для чистоты лобби, добавим позже если нужно
    }

    @Override
    public void buildSurface(WorldGenRegion level, StructureManager structureManager, RandomState random, ChunkAccess chunk) {
        // Поверхность управляется через fillFromNoise для абсолютного контроля
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion level) {
    }

    @Override
    public int getGenDepth() {
        return 384;
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random, StructureManager structureManager, ChunkAccess chunk) {
        return CompletableFuture.supplyAsync(() -> {
            int chunkMinX = chunk.getPos().getMinBlockX();
            int chunkMinZ = chunk.getPos().getMinBlockZ();

            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    int worldX = chunkMinX + x;
                    int worldZ = chunkMinZ + z;
                    
                    // 1. Вычисляем радиальное расстояние от центра (0,0)
                    double distance = Math.sqrt(worldX * worldX + worldZ * worldZ);

                    // 2. Радиальная маска: за пределами 400 блоков — только воздух
                    if (distance > MAX_RADIUS) {
                        for (int y = getMinY(); y < getMinY() + getGenDepth(); y++) {
                            chunk.setBlockState(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), false);
                        }
                        continue;
                    }

                    // 3. Плавное затухание высоты на краях (от 350 до 400)
                    double falloff = 1.0;
                    if (distance > FALLOFF_START) {
                        falloff = (MAX_RADIUS - distance) / (MAX_RADIUS - FALLOFF_START);
                    }

                    // 4. Добавляем легкий органический шум для краев, чтобы не было идеального цилиндра
                    double edgeNoise = Math.sin(worldX * 0.05) * Math.cos(worldZ * 0.05) * 5.0;
                    int currentHeight = (int) (BASE_HEIGHT - (1.0 - falloff) * 30 + edgeNoise);
                    int bottomY = Math.max(getMinY(), currentHeight - ISLAND_THICKNESS);

                    // 5. Заполняем колонку блоками
                    for (int y = currentHeight; y >= bottomY; y--) {
                        BlockState state = Blocks.STONE.defaultBlockState();
                        // Верхний слой оставим камнем, позже добавим Surface Rules для кварца/травы
                        chunk.setBlockState(new BlockPos(x, y, z), state, false);
                    }

                    // 6. Все, что ниже острова — воздух (эффект парящего острова)
                    for (int y = bottomY - 1; y >= getMinY(); y--) {
                        chunk.setBlockState(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), false);
                    }
                }
            }
            return chunk;
        }, Runnable::run);
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        double distance = Math.sqrt(x * x + z * z);
        if (distance > MAX_RADIUS) return getMinY();
        
        double falloff = distance > FALLOFF_START ? (MAX_RADIUS - distance) / (MAX_RADIUS - FALLOFF_START) : 1.0;
        double edgeNoise = Math.sin(x * 0.05) * Math.cos(z * 0.05) * 5.0;
        return (int) (BASE_HEIGHT - (1.0 - falloff) * 30 + edgeNoise);
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        // Упрощенная заглушка для совместимости
        return new NoiseColumn(getMinY(), new BlockState[0]);
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {
        info.add("Panopticon Skies: Custom Island Generator");
    }
}
"""

with open("src/main/java/com/requiem/panopticon/world/gen/IslandChunkGenerator.java", "w") as f:
    f.write(generator_code)

# 3. Пишем регистрацию
registry_code = """package com.requiem.panopticon.init;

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
    f.write(registry_code)

print("✅ Java ChunkGenerator создан с радиальной маской и плавным затуханием.")
print("✅ Регистрация в реестре NeoForge настроена.")
