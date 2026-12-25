import os
import urllib.request

print("🔧 Настройка окружения Panopticon Skies...")

# 1. Создаем папки
os.makedirs("gradle/wrapper", exist_ok=True)

# 2. Скачиваем официальные файлы Gradle Wrapper (чтобы не копировать их вручную)
jar_url = "https://raw.githubusercontent.com/gradle/gradle/v8.8.0/gradle/wrapper/gradle-wrapper.jar"
sh_url = "https://raw.githubusercontent.com/gradle/gradle/v8.8.0/gradlew"

print("⬇️ Скачиваем gradle-wrapper.jar...")
urllib.request.urlretrieve(jar_url, "gradle/wrapper/gradle-wrapper.jar")

print("⬇️ Скачиваем скрипт gradlew...")
urllib.request.urlretrieve(sh_url, "gradlew")

# 3. Делаем gradlew исполняемым
os.chmod("gradlew", 0o755)

# 4. Исправляем главный Java-файл (на случай, если он повредился при вставке)
java_code = """package com.requiem.panopticon;

import com.mojang.logging.LogUtils;
import com.requiem.panopticon.init.ModChunkGenerators;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.slf4j.Logger;

@Mod(PanopticonSkies.MODID)
public class PanopticonSkies {
    public static final String MODID = "panopticon_skies";
    private static final Logger LOGGER = LogUtils.getLogger();

    public PanopticonSkies(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);
        ModChunkGenerators.register(modEventBus);
        LOGGER.info("Panopticon Skies initialized - The Ministry awaits...");
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        LOGGER.info("Setting up Panopticon Skies world generation...");
    }
}
"""
with open("src/main/java/com/requiem/panopticon/PanopticonSkies.java", "w") as f:
    f.write(java_code)

print("✅ Готово! Окружение настроено.")
