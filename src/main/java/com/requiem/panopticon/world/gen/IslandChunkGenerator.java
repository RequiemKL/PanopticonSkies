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
    private static final int CLIFF_THICKNESS = 30;
    private static final int EDGE_THICKNESS = 2;
    private static final double EDGE_SHELF = 5.0; // жёсткая полка: 2 блока на 12 колонках
    private static final double EDGE_RAMP = 30.0;  // плавное утолщение ПОСЛЕ полки
    private static final double PEAK_MAX_LEN = 90.0;
    private static final double PEAK_THRESHOLD = 0.58;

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

                    double distance = Math.sqrt(worldX * worldX + worldZ * worldZ);

                    double angle = Math.atan2(worldZ, worldX);
                    double effectiveRadius = MAX_RADIUS
                        + 25.0 * Math.sin(angle * 3.0) * 0.5
                        + 15.0 * Math.sin(angle * 5.0 + 1.7) * 0.3;

                    if (distance > effectiveRadius) {
                        for (int y = getMinY(); y < getMinY() + getGenDepth(); y++) {
                            writeBlock(chunk, x, y, z, Blocks.AIR.defaultBlockState());
                        }
                        continue;
                    }

                    double centerRadius = 250.0;
                    double cliffStart = 350.0;
                    double cliffOnset = 290.0;

                    // 1. Центральный холм
                    double hillHeight = BASE_HEIGHT + 18.0 * Math.cos((distance / centerRadius) * Math.PI / 2);

                    // 2. Плато
                    double plateauNoise = perlin(worldX * 0.008, worldZ * 0.008, 21) * 7.0
                                        + perlin(worldX * 0.02, worldZ * 0.02, 37) * 3.0;
                    double plateauHeight = BASE_HEIGHT - 5.0 + plateauNoise;

                    // 3. Скалы
                    double cliffNoise = perlin(worldX * 0.006, worldZ * 0.006, 7)
                                      + perlin(worldX * 0.012, worldZ * 0.012, 13) * 0.5;
                    double cf = Math.max(0.0, Math.min(1.0, (cliffNoise + 1.5) / 3.0));
                    cf = cf * cf * (3.0 - 2.0 * cf);

                    double t = Math.max(0.0, (distance - cliffOnset) / (effectiveRadius - cliffOnset));
                    double cfRamp = Math.max(0.0, Math.min(1.0, (distance - cliffOnset) / 60.0));
                    cfRamp = cfRamp * cfRamp * (3.0 - 2.0 * cfRamp);
                    cf *= cfRamp;

                    double mountainProfile = Math.sin(t * Math.PI);
                    double ridge = ridgedNoise(worldX, worldZ, 5, 0.055, 2.1, 0.55);
                    ridge = Math.pow(clamp01(ridge), 1.35);
                    double ridgeDetail = ridgedNoise(worldX, worldZ, 2, 0.16, 2.0, 0.5);
                    ridge = clamp01(ridge * 0.85 + ridgeDetail * 0.25);
                    double mountainHeight = (BASE_HEIGHT - 10.0)
                        + cf * ridge * 100.0 * mountainProfile;

                    double openHeight = (BASE_HEIGHT - 10.0)
                        + Math.sin(worldX * 0.02) * Math.cos(worldZ * 0.02) * 3.0;
                    double cliffHeight = mountainHeight * cf + openHeight * (1.0 - cf);

                    // Смешение высот
                    int currentHeight;
                    if (distance < centerRadius - 20.0) {
                        currentHeight = (int) hillHeight;
                    } else if (distance < centerRadius + 20.0) {
                        double blend = (distance - (centerRadius - 20.0)) / 40.0;
                        blend = blend * blend * (3.0 - 2.0 * blend);
                        currentHeight = (int) (hillHeight * (1.0 - blend) + plateauHeight * blend);
                    } else if (distance < cliffStart - 20.0) {
                        currentHeight = (int) plateauHeight;
                    } else if (distance < cliffStart + 20.0) {
                        double blend = (distance - (cliffStart - 20.0)) / 40.0;
                        blend = blend * blend * (3.0 - 2.0 * blend);
                        currentHeight = (int) (plateauHeight * (1.0 - blend) + cliffHeight * blend);
                    } else {
                        currentHeight = (int) cliffHeight;
                    }

                    // Прижимаем верх кромки к общему уровню (Y≈90), иначе тонкие колонки
                    // на разных высотах дают рваную стену в силуэте

                    // ================== ЕДИНЫЙ НИЗ ОСТРОВА ==================
double edgeDist = effectiveRadius - distance;
                    double rimNoise = perlin(worldX * 0.09, worldZ * 0.09, 910) * 2.5;
                    double rimFlat = 0.3 * (1.0 - smoothstep(EDGE_SHELF, EDGE_SHELF + EDGE_RAMP, edgeDist));
                    currentHeight = (int) Math.round(lerp(currentHeight, BASE_HEIGHT - 10.0 + rimNoise, rimFlat));

                    // Толщина тела (горы)
                    double bodyThickness = lerp(ISLAND_THICKNESS, CLIFF_THICKNESS,
                            smoothstep(cliffOnset, cliffStart, distance));

                    // Кромка: smoothstep РОВНО 0 при edgeDist <= EDGE_SHELF,
                    // поэтому толщина = EDGE_THICKNESS независимо от bodyThickness
                    double edgeBlend = smoothstep(EDGE_SHELF, EDGE_SHELF + EDGE_RAMP, edgeDist);
                    bodyThickness = lerp(EDGE_THICKNESS, bodyThickness, edgeBlend);

                    // Перевёрнутая гора под центром
                    double undersideDepth = 0.0;
                    if (distance < cliffStart) {
                        double f = 1.0 - distance / cliffStart;
                        f = f * f * (3.0 - 2.0 * f);
                        double edgeFade = (distance > cliffStart - 80.0)
                                ? clamp01((cliffStart - distance) / 80.0) : 1.0;
                        undersideDepth = 100.0 * f * edgeFade;
                    }
                    double undersideNoise2 = perlin(worldX * 0.05, worldZ * 0.05, 555) * 5.0
                            + perlin(worldX * 0.15, worldZ * 0.15, 556) * 3.0
                            + perlin(worldX * 0.3,  worldZ * 0.3,  557) * 2.0;
                    undersideNoise2 *= edgeBlend;

                    int bottomY = (int) Math.round(currentHeight - bodyThickness - undersideDepth + undersideNoise2);
                    bottomY = Math.min(bottomY, currentHeight - 2);
                    bottomY = Math.max(bottomY, getMinY());

                    // ================== ПИКИ ==================
                    double cliffWeight = smoothstep(cliffOnset - 10.0, cliffOnset + 20.0, distance);

                    int peakDepth = 0;
                    if (cliffWeight > 0.01) {
                        double n = noise01(worldX * 0.18, worldZ * 0.18, 901) * 0.65
                                 + noise01(worldX * 0.45, worldZ * 0.45, 902) * 0.35;
                        double spike = clamp01((n - 0.58) / (1.0 - 0.58));
                        spike = spike * spike;
                        double envelope = 1.0 - smoothstep(effectiveRadius - 25.0, effectiveRadius - 2.0, distance);
                        peakDepth = (int) (spike * 90.0 * envelope * Math.pow(cliffWeight, 0.7));
                        // Клыки на полке: ломают «доску», не зависят от envelope
                    if (edgeDist < EDGE_SHELF + 8.0) {
                        double fn = noise01(worldX * 0.35, worldZ * 0.35, 905);
                        int fang = (int) (clamp01((fn - 0.60) / 0.40) * 8.0);
                        fang = (int) (fang * smoothstep(0.0, 3.0, edgeDist));
                        peakDepth = Math.max(peakDepth, fang);
                    }
                    peakDepth = Math.max(0, Math.min(peakDepth, bottomY - getMinY() - 1));
                    }

                    // 1. Воздух ниже острова — ПЕРВЫМ
                    for (int y = bottomY - 1; y >= getMinY(); y--) {
                        writeBlock(chunk, x, y, z, Blocks.AIR.defaultBlockState());
                    }

                    // 2. Тело — МОНОЛИТ
                    boolean isCenter = distance < 250.0;
                    boolean isMountain = cf > 0.4 && distance > cliffOnset;
                    for (int y = currentHeight; y >= bottomY; y--) {
                        BlockState state;
                        if (y == currentHeight) {
                            if (isCenter) {
                                state = Blocks.GRASS_BLOCK.defaultBlockState();
                            } else if (isMountain) {
                                double r = noise01(worldX * 0.15, worldZ * 0.15, 55);
                                double fleck = noise01(worldX * 0.3, worldZ * 0.3, 123);
                                double oreNoise = noise01(worldX * 0.35, worldZ * 0.35, 777);
                                if (oreNoise > 0.94) {
                                    double pick = noise01(worldX * 0.4, worldZ * 0.4, 888);
                                    if (pick > 0.85) state = getCreateBlock("zinc_ore");
                                    else if (pick > 0.70) state = getCreateBlock("copper_ore");
                                    else if (pick > 0.50) state = Blocks.IRON_ORE.defaultBlockState();
                                    else if (pick > 0.30) state = Blocks.COAL_ORE.defaultBlockState();
                                    else state = Blocks.COPPER_ORE.defaultBlockState();
                                } else if (fleck > 0.92) {
                                    if (fleck > 0.97) state = Blocks.CALCITE.defaultBlockState();
                                    else if (fleck > 0.95) state = Blocks.DIORITE.defaultBlockState();
                                    else if (fleck > 0.93) state = getCreateBlock("asurine");
                                    else state = getCreateBlock("ochrum");
                                } else {
                                    if (r < 0.30) state = Blocks.STONE.defaultBlockState();
                                    else if (r < 0.60) state = Blocks.TUFF.defaultBlockState();
                                    else if (r < 0.90) state = Blocks.ANDESITE.defaultBlockState();
                                    else state = getCreateBlock("limestone");
                                }
                            } else {
                                double r = noise01(worldX * 0.07, worldZ * 0.07, 77);
                                if (r > 0.20) state = Blocks.GRASS_BLOCK.defaultBlockState();
                                else if (r > 0.12) state = Blocks.COARSE_DIRT.defaultBlockState();
                                else if (r > 0.06) state = Blocks.GRAVEL.defaultBlockState();
                                else if (r > 0.03) state = Blocks.PODZOL.defaultBlockState();
                                else state = getCreateBlock("scoria");
                            }
                        } else if (isMountain) {
                            double r = noise01(worldX * 0.15, worldZ * 0.15, 55);
                            double fleck = noise01(worldX * 0.3, worldZ * 0.3, 123);
                            double oreNoise = noise01(worldX * 0.35, worldZ * 0.35, 777);
                            if (oreNoise > 0.92) {
                                double pick = noise01(worldX * 0.4, worldZ * 0.4, 888);
                                if (pick > 0.85) state = getCreateBlock("zinc_ore");
                                else if (pick > 0.70) state = getCreateBlock("copper_ore");
                                else if (pick > 0.50) state = Blocks.IRON_ORE.defaultBlockState();
                                else if (pick > 0.30) state = Blocks.COAL_ORE.defaultBlockState();
                                else state = Blocks.COPPER_ORE.defaultBlockState();
                            } else if (fleck > 0.94) {
                                if (fleck > 0.97) state = Blocks.CALCITE.defaultBlockState();
                                else state = Blocks.DIORITE.defaultBlockState();
                            } else {
                                if (r < 0.30) state = Blocks.STONE.defaultBlockState();
                                else if (r < 0.60) state = Blocks.TUFF.defaultBlockState();
                                else if (r < 0.90) state = Blocks.ANDESITE.defaultBlockState();
                                else state = getCreateBlock("limestone");
                            }
                        } else {
                            int heightAboveBottom = y - bottomY;
                            if (heightAboveBottom < 10) {
                                state = noise01(worldX * 0.2, worldZ * 0.2, 999) > 0.5
                                        ? Blocks.BASALT.defaultBlockState()
                                        : Blocks.BLACKSTONE.defaultBlockState();
                            } else if (heightAboveBottom < 25) {
                                state = Blocks.DEEPSLATE.defaultBlockState();
                            } else {
                                state = Blocks.STONE.defaultBlockState();
                            }
                        }
                        writeBlock(chunk, x, y, z, state);
                    }

                    // 3. Пики — ПОСЛЕДНИМИ
                    // === ПИКИ: СЛОИ БЛОКОВ ===
                    for (int i = 1; i <= peakDepth; i++) {
                        int peakY = bottomY - i;
                        if (peakY < getMinY()) break;
                        int depthFromPeakBase = i; // 1 = у основания пика, peakDepth = кончик
                        int depthFromTip = peakDepth - i; // 0 = кончик, peakDepth-1 = основание

                        BlockState peakState;
                        // Самый низ (кончик): базальт/чернит + редкие руды
                        if (depthFromTip < 3) {
                            double rarePick = noise01(worldX * 0.4, worldZ * 0.4, 7777);
                            if (rarePick > 0.90) {
                                // 10% — редкая руда в самом низу
                                double pick = noise01(worldX * 0.5, worldZ * 0.5, 8888);
                                if (pick > 0.75) peakState = Blocks.DIAMOND_ORE.defaultBlockState();
                                else if (pick > 0.55) peakState = Blocks.EMERALD_ORE.defaultBlockState();
                                else if (pick > 0.35) peakState = Blocks.GOLD_ORE.defaultBlockState();
                                else peakState = Blocks.REDSTONE_ORE.defaultBlockState();
                            } else {
                                // Базальт/чернит
                                double darkPick = noise01(worldX * 0.25, worldZ * 0.25, 999);
                                if (darkPick > 0.5) peakState = Blocks.BASALT.defaultBlockState();
                                else peakState = Blocks.BLACKSTONE.defaultBlockState();
                            }
                        } else if (depthFromTip < 10) {
                            // Средняя часть: deepslate + тёмные блоки + руды
                            double r = noise01(worldX * 0.15, worldZ * 0.15, 55);
                            double oreNoise = noise01(worldX * 0.35, worldZ * 0.35, 777);
                            if (oreNoise > 0.92) {
                                double pick = noise01(worldX * 0.4, worldZ * 0.4, 888);
                                if (pick > 0.85) peakState = getCreateBlock("zinc_ore");
                                else if (pick > 0.70) peakState = getCreateBlock("copper_ore");
                                else if (pick > 0.50) peakState = Blocks.IRON_ORE.defaultBlockState();
                                else if (pick > 0.30) peakState = Blocks.COAL_ORE.defaultBlockState();
                                else peakState = Blocks.COPPER_ORE.defaultBlockState();
                            } else {
                                if (r < 0.40) peakState = Blocks.DEEPSLATE.defaultBlockState();
                                else if (r < 0.70) peakState = Blocks.BASALT.defaultBlockState();
                                else if (r < 0.90) peakState = Blocks.BLACKSTONE.defaultBlockState();
                                else peakState = Blocks.TUFF.defaultBlockState();
                            }
                        } else {
                            // Верхняя часть пика (у основания): то же, что в горах — 30/30/30/10 + руды
                            double r = noise01(worldX * 0.15, worldZ * 0.15, 55);
                            double fleck = noise01(worldX * 0.3, worldZ * 0.3, 123);
                            double oreNoise = noise01(worldX * 0.35, worldZ * 0.35, 777);
                            if (oreNoise > 0.92) {
                                double pick = noise01(worldX * 0.4, worldZ * 0.4, 888);
                                if (pick > 0.85) peakState = getCreateBlock("zinc_ore");
                                else if (pick > 0.70) peakState = getCreateBlock("copper_ore");
                                else if (pick > 0.50) peakState = Blocks.IRON_ORE.defaultBlockState();
                                else if (pick > 0.30) peakState = Blocks.COAL_ORE.defaultBlockState();
                                else peakState = Blocks.COPPER_ORE.defaultBlockState();
                            } else if (fleck > 0.94) {
                                if (fleck > 0.97) peakState = Blocks.CALCITE.defaultBlockState();
                                else peakState = Blocks.DIORITE.defaultBlockState();
                            } else {
                                if (r < 0.30) peakState = Blocks.STONE.defaultBlockState();
                                else if (r < 0.60) peakState = Blocks.TUFF.defaultBlockState();
                                else if (r < 0.90) peakState = Blocks.ANDESITE.defaultBlockState();
                                else peakState = getCreateBlock("limestone");
                            }
                        }
                        writeBlock(chunk, x, peakY, z, peakState);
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


    private static double clamp01(double v) { return v < 0 ? 0 : (v > 1 ? 1 : v); }
    private static double smoothstep(double a, double b, double x) {
        double t = clamp01((x - a) / (b - a));
        return t * t * (3.0 - 2.0 * t);
    }
    private static double lerp(double a, double b, double t) { return a + (b - a) * t; }

}
