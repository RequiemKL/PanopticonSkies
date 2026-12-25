import os

main_code = """package com.requiem.panopticon;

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
        
        // Регистрируем наш кастомный генератор
        ModChunkGenerators.register(modEventBus);
        
        LOGGER.info("Panopticon Skies initialized. Divine architecture engaged.");
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        LOGGER.info("Setting up Panopticon Skies data packs...");
    }
}
"""

with open("src/main/java/com/requiem/panopticon/PanopticonSkies.java", "w") as f:
    f.write(main_code)

print("✅ Главный класс обновлен для регистрации генератора.")
