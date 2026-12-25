package com.requiem.panopticon.world.gen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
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
        System.out.println("ISLAND_GEN: fillFromNoise called for " + chunk.getPos());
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
                            writeBlock(chunk, x, y, z, Blocks.AIR.defaultBlockState());
                        }
                        continue;
                    }

                    // 3. Плавное затухание высоты на краях (от 350 до 400)
                    double falloff = 1.0;
                    if (distance > FALLOFF_START) {
                        falloff = (MAX_RADIUS - distance) / (MAX_RADIUS - FALLOFF_START);
                    }

                    // 4. Добавляем легкий органический шум для краев, чтобы не было идеального цилиндра
                    // === НЕРОВНЫЙ КРУГ: эффективный радиус зависит от угла ===
                    double angle = Math.atan2(worldZ, worldX);
                    double effectiveRadius = MAX_RADIUS
                        + 25.0 * Math.sin(angle * 3.0) * 0.5
                        + 15.0 * Math.sin(angle * 5.0 + 1.7) * 0.3;

                    // Если за эффективным радиусом — воздух
                    if (distance > effectiveRadius) {
                        for (int y = getMinY(); y < getMinY() + getGenDepth(); y++) {
                            writeBlock(chunk, x, y, z, Blocks.AIR.defaultBlockState());
                        }
                        continue;
                    }

                    // === ФОРМА: НЕПРЕРЫВНАЯ ФУНКЦИЯ РАССТОЯНИЯ ===
                    double centerRadius = 250.0;
                    double cliffStart = 350.0;

                    int currentHeight;
                    int thickness;

                    // 1. Центральный холм: 0-250, вершина Y=118, подножие Y=100
                    double hillHeight = BASE_HEIGHT + 18.0 * Math.cos((distance / centerRadius) * Math.PI / 2);

                    // 2. Плато: 250-350, рандомно холмистый Perlin-рельеф
                    double plateauNoise = perlin(worldX * 0.008, worldZ * 0.008, 21) * 7.0
                                        + perlin(worldX * 0.02, worldZ * 0.02, 37) * 3.0;
                    double plateauHeight = BASE_HEIGHT - 5.0 + plateauNoise;

                    // 3. Скалы: случайные пятна по шуму, горы с реалистичной формой
                    // Шум определяет, где скалы (случайные пятна, нерегулярные)
                    double cliffNoise = perlin(worldX * 0.006, worldZ * 0.006, 7)
                                      + perlin(worldX * 0.012, worldZ * 0.012, 13) * 0.5;
                    double cf = Math.max(0.0, Math.min(1.0, (cliffNoise + 1.5) / 3.0));
                    // Сглаживаем cf
                    cf = cf * cf * (3.0 - 2.0 * cf);

                    // Горы заходят на подлесок на 60%: начинаются с 290, плавно нарастают к 350
                    double cliffOnset = 350.0 - 60.0; // 290
                    double t = Math.max(0.0, (distance - cliffOnset) / (effectiveRadius - cliffOnset));
                    // Плавное нарастание cf от 0 до 1 на участке 290-350
                    double cfRamp = Math.max(0.0, Math.min(1.0, (distance - cliffOnset) / 60.0));
                    cfRamp = cfRamp * cfRamp * (3.0 - 2.0 * cfRamp);
                    cf *= cfRamp;

                    // Гора: высота напрямую управляется ridged-мультифракталом
                    double mountainProfile = Math.sin(t * Math.PI); // 0 в начале, 1 в середине, 0 в конце
                    double ridge = ridgedNoise(worldX, worldZ, 7, 0.028, 2.0, 0.62)
                        + perlin(worldX * 0.15, worldZ * 0.15, 777) * 0.3; // высокочастотная деталь
                    double mountainHeight = (BASE_HEIGHT - 10.0)
                        + cf * ridge * 100.0 * mountainProfile;

                    // Открытые площадки: Y≈90 ± 3
                    double openHeight = (BASE_HEIGHT - 10.0)
                        + Math.sin(worldX * 0.02) * Math.cos(worldZ * 0.02) * 3.0;

                    // Смешение горы и площадки по cf
                    double cliffHeight = mountainHeight * cf + openHeight * (1.0 - cf);

                    // === СМЕШЕНИЕ ВЫСОТ НА ГРАНИЦАХ ===
                    if (distance < centerRadius - 20.0) {
                        // Чистый центр
                        currentHeight = (int) hillHeight;
                        thickness = ISLAND_THICKNESS;
                    } else if (distance < centerRadius + 20.0) {
                        // Переход центр → плато (20 блоков)
                        double blend = (distance - (centerRadius - 20.0)) / 40.0;
                        blend = blend * blend * (3.0 - 2.0 * blend); // smoothstep
                        currentHeight = (int) (hillHeight * (1.0 - blend) + plateauHeight * blend);
                        thickness = ISLAND_THICKNESS;
                    } else if (distance < cliffStart - 20.0) {
                        // Чистое плато
                        currentHeight = (int) plateauHeight;
                        thickness = ISLAND_THICKNESS;
                    } else if (distance < cliffStart + 20.0) {
                        // Переход плато → скалы (20 блоков)
                        double blend = (distance - (cliffStart - 20.0)) / 40.0;
                        blend = blend * blend * (3.0 - 2.0 * blend);
                        currentHeight = (int) (plateauHeight * (1.0 - blend) + cliffHeight * blend);
                        thickness = ISLAND_THICKNESS;
                    } else {
                        // Чистые скалы
                        currentHeight = (int) cliffHeight;
                        // Толщина падает к краю: 2-3 блока
                        // Толщина: тонкий край (2 блока) у самой границы, скалы — монолит 30
                        double edgeDist = effectiveRadius - distance;
                        if (edgeDist < 10.0) {
                            thickness = 2;
                        } else if (cf > 0.4 && distance > cliffOnset && currentHeight > 80 && currentHeight < 140) {
                            // Скалы: край — 2 блока, внутри — монолит 30
                            double edgeDist2 = effectiveRadius - distance;
                            if (edgeDist2 < 10.0) {
                                thickness = 2;
                            } else {
                                thickness = 30;
                            }
                        } else {
                            thickness = (int) Math.max(2, ISLAND_THICKNESS * (1.0 - t));
                        }
                    }

                    // Нижняя грань острова: неровная, с выступами вниз (скальные сталактиты)
                    // Шум определяет, где нижняя грань опускается ниже
                    double undersideNoise = perlin(worldX * 0.03, worldZ * 0.03, 555)
                                          + perlin(worldX * 0.08, worldZ * 0.08, 666) * 0.5;
                    // Нормализуем в 0..1
                    double undersideFactor = (undersideNoise + 1.5) / 3.0;
                    undersideFactor = Math.max(0.0, Math.min(1.0, undersideFactor));
                    // Выступ вниз: до 25 блоков
                    int undersideDrop = (int) (undersideFactor * 25.0);
                    // Нижняя грань острова: перевёрнутая гора (пик в центре, уменьшается к краю)
                    // Плавная перевёрнутая гора: непрерывная функция расстояния
                    double undersideDepth = 0.0;
                    if (distance < cliffStart) {
                        // Плавный спад от 100 в центре до 0 на cliffStart
                        // У края (distance близко к cliffStart) — резкое уменьшение
                        double f = 1.0 - (distance / cliffStart);
                        f = f * f * (3.0 - 2.0 * f); // smoothstep
                        // Дополнительное затухание у края: если distance > cliffStart - 80, уменьшаем
                        double edgeFade = 1.0;
                        if (distance > cliffStart - 80.0) {
                            edgeFade = (cliffStart - distance) / 80.0;
                            edgeFade = Math.max(0.0, Math.min(1.0, edgeFade));
                        }
                        undersideDepth = 100.0 * f * edgeFade;
                    }
                    double undersideNoise2 = perlin(worldX * 0.05, worldZ * 0.05, 555) * 5.0
                        + perlin(worldX * 0.15, worldZ * 0.15, 556) * 3.0
                        + perlin(worldX * 0.3, worldZ * 0.3, 557) * 2.0;
                    // === ЛОГИКА: СКАЛА МОНОЛИТ + ПИКИ, БЕЗ ТОРЧАНИЯ ===
                    int bottomY;
                    if (cf > 0.4 && distance > cliffOnset && currentHeight > 80 && currentHeight < 140) {
                        // СКАЛЫ: монолит, который заканчивается на уровне начала пиков
                        // Чем ближе к центру (distance < cliffStart), тем ниже bottomY
                        // Используем undersideDepth как глубину монолита
                        // Скалы: тонкий слой 3 блока (как край), пики — отдельно
                        bottomY = currentHeight - 3;
                    } else {
                        // ЦЕНТР/ПЛАТО: обычная логика
                        bottomY = (int) (currentHeight - thickness - undersideDepth + undersideNoise2);
                        bottomY = Math.min(bottomY, currentHeight - 2);
                    }
                    bottomY = Math.max(bottomY, getMinY());

                    // 5. Заполняем колонку блоками
                    for (int y = currentHeight; y >= bottomY; y--) {
                        BlockState state;

                        // === ВЫБОР БЛОКА ПО ЗОНЕ ===
                        boolean isCenter = distance < 250.0;
                        boolean isMountain = cf > 0.4 && distance > cliffOnset;

                        if (y == currentHeight) {
                            // Верхний блок
                            if (isCenter) {
                                state = Blocks.GRASS_BLOCK.defaultBlockState();
                            } else if (isMountain) {
                                // Верхний слой горы: 30/30/30/10 + вкрапления + руды
                                double r = noise01(worldX * 0.15, worldZ * 0.15, 55);
                                double fleck = noise01(worldX * 0.3, worldZ * 0.3, 123);
                                double oreNoise = noise01(worldX * 0.35, worldZ * 0.35, 777);

                                if (oreNoise > 0.94) {
                                    // 6% — руда
                                    double pick = noise01(worldX * 0.4, worldZ * 0.4, 888);
                                    if (pick > 0.85) state = getCreateBlock("zinc_ore");
                                    else if (pick > 0.70) state = getCreateBlock("copper_ore");
                                    else if (pick > 0.50) state = Blocks.IRON_ORE.defaultBlockState();
                                    else if (pick > 0.30) state = Blocks.COAL_ORE.defaultBlockState();
                                    else state = Blocks.COPPER_ORE.defaultBlockState();
                                } else if (fleck > 0.92) {
                                    // 8% — вкрапления
                                    if (fleck > 0.97) state = Blocks.CALCITE.defaultBlockState();
                                    else if (fleck > 0.95) state = Blocks.DIORITE.defaultBlockState();
                                    else if (fleck > 0.93) state = getCreateBlock("asurine");
                                    else state = getCreateBlock("ochrum");
                                } else {
                                    // Основа: 30/30/30/10
                                    if (r < 0.30) state = Blocks.STONE.defaultBlockState();
                                    else if (r < 0.60) state = Blocks.TUFF.defaultBlockState();
                                    else if (r < 0.90) state = Blocks.ANDESITE.defaultBlockState();
                                    else state = getCreateBlock("limestone");
                                }
                            } else {
                                // 台地/подлесок: ~80% трава, остальное — каменистая земля
                                double r = noise01(worldX * 0.07, worldZ * 0.07, 77);
                                if (r > 0.20) state = Blocks.GRASS_BLOCK.defaultBlockState();
                                else if (r > 0.12) state = Blocks.COARSE_DIRT.defaultBlockState();
                                else if (r > 0.06) state = Blocks.GRAVEL.defaultBlockState();
                                else if (r > 0.03) state = Blocks.PODZOL.defaultBlockState();
                                else state = getCreateBlock("scoria");
                            }
                        } else {
                            // Подповерхностный/глубокий слой
                            if (isMountain) {
                                // Внутри горы: 30/30/30/10 + руды + вкрапления
                                double r = noise01(worldX * 0.15, worldZ * 0.15, 55);
                                double fleck = noise01(worldX * 0.3, worldZ * 0.3, 123);
                                double oreNoise = noise01(worldX * 0.35, worldZ * 0.35, 777);

                                if (oreNoise > 0.92) {
                                    // 8% — руда внутри горы
                                    double pick = noise01(worldX * 0.4, worldZ * 0.4, 888);
                                    if (pick > 0.85) state = getCreateBlock("zinc_ore");
                                    else if (pick > 0.70) state = getCreateBlock("copper_ore");
                                    else if (pick > 0.50) state = Blocks.IRON_ORE.defaultBlockState();
                                    else if (pick > 0.30) state = Blocks.COAL_ORE.defaultBlockState();
                                    else state = Blocks.COPPER_ORE.defaultBlockState();
                                } else if (fleck > 0.94) {
                                    // 6% — вкрапления
                                    if (fleck > 0.97) state = Blocks.CALCITE.defaultBlockState();
                                    else state = Blocks.DIORITE.defaultBlockState();
                                } else {
                                    if (r < 0.30) state = Blocks.STONE.defaultBlockState();
                                    else if (r < 0.60) state = Blocks.TUFF.defaultBlockState();
                                    else if (r < 0.90) state = Blocks.ANDESITE.defaultBlockState();
                                    else state = getCreateBlock("limestone");
                                }
                            } else {
                                // Центр/плато: глубокий слой — тёмные блоки
                                double depthFromBottom = bottomY - y;
                                if (depthFromBottom < 10) {
                                    // Самый низ: базальт/чернит
                                    double darkPick = noise01(worldX * 0.2, worldZ * 0.2, 999);
                                    if (darkPick > 0.5) state = Blocks.BASALT.defaultBlockState();
                                    else state = Blocks.BLACKSTONE.defaultBlockState();
                                } else if (depthFromBottom < 25) {
                                    // Средняя глубина: deepslate
                                    state = Blocks.DEEPSLATE.defaultBlockState();
                                } else {
                                    state = Blocks.STONE.defaultBlockState();
                                }
                            }
                        }
                        writeBlock(chunk, x, y, z, state);
                    }

// === ПИКИ ДЛЯ СКАЛ: крепятся к bottomY, агрессия растёт к центру ===
                    if (cf > 0.4 && distance > cliffOnset && currentHeight > 80 && currentHeight < 140) {
                        // Агрессия: чем ближе к центру, тем длиннее пики
                        double centerFactor = 1.0 - (distance / cliffStart);
                        centerFactor = Math.max(0.0, Math.min(1.0, centerFactor));
                        // Острые пики: высокочастотный шум + агрессия к центру
                        double sharpNoise = perlin(worldX * 0.5, worldZ * 0.5, 999) * 8.0
                                          + perlin(worldX * 0.3, worldZ * 0.3, 888) * 4.0;
                        int peakDepth = (int) ((undersideDepth * 0.5 + undersideNoise2 + sharpNoise) * centerFactor);
                        peakDepth = Math.max(0, peakDepth);
                        int maxPeak = bottomY - getMinY() - 1;
                        peakDepth = Math.min(peakDepth, maxPeak);
                        for (int i = 1; i <= peakDepth; i++) {
                            int peakY = bottomY - i;
                            if (peakY < getMinY()) break;
                            BlockState peakState;
                            if (i == peakDepth) {
                                peakState = Blocks.BLACKSTONE.defaultBlockState();
                            } else {
                                peakState = Blocks.BASALT.defaultBlockState();
                            }
                            writeBlock(chunk, x, peakY, z, peakState);
                        }
                    }

                    // 6. Все, что ниже острова — воздух (эффект парящего острова)
                    for (int y = bottomY - 1; y >= getMinY(); y--) {
                        writeBlock(chunk, x, y, z, Blocks.AIR.defaultBlockState());
                    }

                    
                }
            }
            return chunk;
        }, Runnable::run);
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        System.out.println("BASE_HEIGHT_CALLED: x=" + x + " z=" + z + " type=" + type);
        double distance = Math.sqrt((double) x * x + (double) z * z);

        // Неровный круг: эффективный радиус зависит от угла
        double angle = Math.atan2(z, x);
        double effectiveRadius = MAX_RADIUS
            + 25.0 * Math.sin(angle * 3.0) * 0.5
            + 15.0 * Math.sin(angle * 5.0 + 1.7) * 0.3;

        if (distance > effectiveRadius) return getMinY();

        double centerRadius = 250.0;
        double cliffStart = 350.0;

        if (distance < centerRadius) {
            double t = distance / centerRadius;
            double hill = Math.cos(t * Math.PI / 2);
            return (int) (BASE_HEIGHT + 18 * hill);
        } else if (distance < cliffStart) {
            double n = Math.sin(x * 0.012 + 0.5) * Math.cos(z * 0.014 + 1.1);
            return (int) (BASE_HEIGHT - 5 + n * 4.0);
        } else {
            double sector = Math.sin(angle * 6.0);
            double cliffFactor = Math.max(0.0, sector - 0.3) / 0.7;
            double t = (distance - cliffStart) / (MAX_RADIUS - cliffStart);
            double baseH = BASE_HEIGHT - 5;
            double drop = cliffFactor * t * 50;
            double n = Math.sin(x * 0.02 + 0.3) * Math.cos(z * 0.018 + 0.9) * 4.0;
            return (int) (baseH - drop + n);
        }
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

    private static void writeBlock(ChunkAccess chunk, int x, int y, int z, BlockState state) {
        int sectionIndex = chunk.getSectionIndex(y);
        if (sectionIndex < 0 || sectionIndex >= chunk.getSectionsCount()) return;
        LevelChunkSection section = chunk.getSection(sectionIndex);
        int localX = x & 15;
        int localZ = z & 15;
        int localY = y & 15;
        section.setBlockState(localX, localY, localZ, state, false);
    }


    // Настоящий Perlin-шум (упрощённый, но нерегулярный)
    private static double perlin(double x, double z, int seed) {
        int xi = (int) Math.floor(x);
        int zi = (int) Math.floor(z);
        double xf = x - xi;
        double zf = z - zi;
        double u = xf * xf * xf * (xf * (xf * 6 - 15) + 10);
        double v = zf * zf * zf * (zf * (zf * 6 - 15) + 10);

        double aa = hash(xi, zi, seed);
        double ab = hash(xi, zi + 1, seed);
        double ba = hash(xi + 1, zi, seed);
        double bb = hash(xi + 1, zi + 1, seed);

        double x1 = aa + u * (ba - aa);
        double x2 = ab + u * (bb - ab);
        return x1 + v * (x2 - x1);
    }

    private static double hash(int x, int z, int seed) {
        int h = x * 374761393 + z * 668265263 + seed * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        h = h ^ (h >>> 16);
        return (h & 0x7fffffff) / (double) 0x7fffffff * 2.0 - 1.0;
    }

    private static double ridgedNoise(double x, double z, int octaves, double frequency, double lacunarity, double gain) {
        double sum = 0.0;
        double amp = 1.0;
        double freq = frequency;
        double weight = 1.0;
        for (int i = 0; i < octaves; i++) {
            double n = perlin(x * freq, z * freq, i * 31);
            n = Math.abs(n);
            n = 1.0 - n;
            n = n * n;
            n *= weight;
            weight = Math.min(1.0, n * gain);
            sum += n * amp;
            amp *= gain;
            freq *= lacunarity;
        }
        return sum;
    }


    private static BlockState getCreateBlock(String name) {
        var block = BuiltInRegistries.BLOCK.get(
            ResourceLocation.fromNamespaceAndPath("create", name)
        );
        return block != null ? block.defaultBlockState() : Blocks.STONE.defaultBlockState();
    }


    // Нормализованный шум 0..1: perlin возвращает -1..1, приводим к 0..1
    private static double noise01(double x, double z, int seed) {
        return (perlin(x, z, seed) + 1.0) * 0.5;
    }

}
