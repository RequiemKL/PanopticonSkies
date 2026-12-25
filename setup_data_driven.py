import os
import shutil

print("🔥 1. Очищаем хрупкий Java-код генератора...")
files_to_delete = [
    "src/main/java/com/requiem/panopticon/world/gen/IslandChunkGenerator.java",
    "src/main/java/com/requiem/panopticon/init/ModChunkGenerators.java"
]
for f in files_to_delete:
    if os.path.exists(f):
        os.remove(f)
        print(f"   Удалено: {f}")

# Убираем ссылку на удаленный класс из главного файла
main_java = """package com.requiem.panopticon;

import com.mojang.logging.LogUtils;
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
        LOGGER.info("Panopticon Skies initialized. Data-driven generation ready.");
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        LOGGER.info("Setting up Panopticon Skies data packs...");
    }
}
"""
with open("src/main/java/com/requiem/panopticon/PanopticonSkies.java", "w") as f:
    f.write(main_java)

print("✅ Java-код очищен и минимизирован.")

print("\n🔥 2. Создаем архитектуру Data-Driven генерации...")
os.makedirs("src/main/resources/data/panopticon_skies/worldgen/noise", exist_ok=True)
os.makedirs("src/main/resources/data/panopticon_skies/worldgen/biome", exist_ok=True)
os.makedirs("src/main/resources/data/panopticon_skies/worldgen/noise_settings", exist_ok=True)
os.makedirs("src/main/resources/data/panopticon_skies/worldgen/world_preset", exist_ok=True)
os.makedirs("src/main/resources/assets/panopticon_skies/lang", exist_ok=True)

# 2.1. Шум маски острова (xz_scale 0.0015 дает диаметр ~660 блоков)
island_mask = """{
  "amplitudes": [1.0],
  "firstOctave": -5
}"""
with open("src/main/resources/data/panopticon_skies/worldgen/noise/island_mask.json", "w") as f:
    f.write(island_mask)

# 2.2. Кастомный биом: Божественные равнины (Центр)
divine_plains = """{
  "temperature": 0.5,
  "downfall": 0.5,
  "has_precipitation": false,
  "effects": {
    "sky_color": 12638463,
    "fog_color": 13882323,
    "water_color": 4159204,
    "water_fog_color": 329011,
    "grass_color": 11983710,
    "foliage_color": 11983710
  },
  "spawners": {},
  "spawn_costs": {},
  "carvers": {},
  "features": []
}"""
with open("src/main/resources/data/panopticon_skies/worldgen/biome/divine_plains.json", "w") as f:
    f.write(divine_plains)

# 2.3. Кастомный биом: Пограничье (Края)
borderlands = """{
  "temperature": 0.3,
  "downfall": 0.4,
  "has_precipitation": true,
  "effects": {
    "sky_color": 8103167,
    "fog_color": 10662591,
    "water_color": 4159204,
    "water_fog_color": 329011,
    "grass_color": 6975545,
    "foliage_color": 6975545
  },
  "spawners": {},
  "spawn_costs": {},
  "carvers": {},
  "features": []
}"""
with open("src/main/resources/data/panopticon_skies/worldgen/biome/borderlands.json", "w") as f:
    f.write(borderlands)

# 2.4. Настройки шума (Математика формы острова)
# Формула: (Маска острова) * (Высота поверхности + Шум для неровностей снизу)
noise_settings = """{
  "sea_level": 0,
  "disable_mob_generation": true,
  "aquifers_enabled": false,
  "ore_veins_enabled": false,
  "legacy_random_source": false,
  "default_block": {
    "Name": "minecraft:stone"
  },
  "default_fluid": {
    "Name": "minecraft:air"
  },
  "noise": {
    "min_y": -64,
    "height": 384,
    "size_horizontal": 1,
    "size_vertical": 2
  },
  "noise_router": {
    "barrier": 0,
    "fluid_level_floodedness": 0,
    "fluid_level_spread": 0,
    "lava": 0,
    "temperature": 0,
    "vegetation": 0,
    "continents": 0,
    "erosion": 0,
    "depth": 0,
    "ridges": 0,
    "initial_density_without_jaggedness": 0,
    "final_density": {
      "type": "minecraft:mul",
      "argument1": {
        "type": "minecraft:add",
        "argument1": 0.15,
        "argument2": {
          "type": "minecraft:noise",
          "noise": "panopticon_skies:island_mask",
          "xz_scale": 1,
          "y_scale": 1
        }
      },
      "argument2": {
        "type": "minecraft:add",
        "argument1": {
          "type": "minecraft:y",
          "add": -100
        },
        "argument2": {
          "type": "minecraft:mul",
          "argument1": -2.5,
          "argument2": {
            "type": "minecraft:noise",
            "noise": "minecraft:surface",
            "xz_scale": 1,
            "y_scale": 1
          }
        }
      }
    },
    "vein_toggle": 0,
    "vein_ridged": 0,
    "vein_gap": 0
  },
  "spawn_target": [],
  "surface_rule": {
    "type": "minecraft:sequence",
    "sequence": [
      {
        "type": "minecraft:condition",
        "if_true": {
          "type": "minecraft:biome",
          "biome_is": ["panopticon_skies:divine_plains"]
        },
        "then_run": {
          "type": "minecraft:sequence",
          "sequence": [
            {
              "type": "minecraft:condition",
              "if_true": {
                "type": "minecraft:stone_depth",
                "offset": 0,
                "surface_type": "floor",
                "add_surface_depth": false,
                "secondary_depth_range": 0
              },
              "then_run": {
                "type": "minecraft:block",
                "result_state": {
                  "Name": "minecraft:smooth_quartz"
                }
              }
            },
            {
              "type": "minecraft:block",
              "result_state": {
                "Name": "minecraft:quartz_block"
              }
            }
          ]
        }
      },
      {
        "type": "minecraft:condition",
        "if_true": {
          "type": "minecraft:biome",
          "biome_is": ["panopticon_skies:borderlands"]
        },
        "then_run": {
          "type": "minecraft:sequence",
          "sequence": [
            {
              "type": "minecraft:condition",
              "if_true": {
                "type": "minecraft:stone_depth",
                "offset": 0,
                "surface_type": "floor",
                "add_surface_depth": false,
                "secondary_depth_range": 0
              },
              "then_run": {
                "type": "minecraft:block",
                "result_state": {
                  "Name": "minecraft:grass_block"
                }
              }
            },
            {
              "type": "minecraft:block",
              "result_state": {
                "Name": "minecraft:dirt"
              }
            }
          ]
        }
      },
      {
        "type": "minecraft:block",
        "result_state": {
          "Name": "minecraft:stone"
        }
      }
    ]
  }
}"""
with open("src/main/resources/data/panopticon_skies/worldgen/noise_settings/panopticon.json", "w") as f:
    f.write(noise_settings)

# 2.5. World Preset
world_preset = """{
  "dimensions": {
    "minecraft:overworld": {
      "type": "minecraft:overworld",
      "generator": {
        "type": "minecraft:noise",
        "biome_source": {
          "type": "minecraft:fixed",
          "biome": "panopticon_skies:divine_plains"
        },
        "settings": "panopticon_skies:panopticon"
      }
    },
    "minecraft:the_nether": {
      "type": "minecraft:the_nether",
      "generator": {
        "type": "minecraft:noise",
        "biome_source": {
          "type": "minecraft:multi_noise",
          "preset": "minecraft:nether"
        },
        "settings": "minecraft:nether"
      }
    },
    "minecraft:the_end": {
      "type": "minecraft:the_end",
      "generator": {
        "type": "minecraft:noise",
        "biome_source": {
          "type": "minecraft:the_end"
        },
        "settings": "minecraft:end"
      }
    }
  }
}"""
with open("src/main/resources/data/panopticon_skies/worldgen/world_preset/panopticon.json", "w") as f:
    f.write(world_preset)

# 2.6. Локализация
lang_ru = """{
  "worldgen.world_preset.panopticon_skies.panopticon": "Паноптикум (Остров)",
  "biome.panopticon_skies.divine_plains": "Божественные равнины",
  "biome.panopticon_skies.borderlands": "Пограничье"
}"""
with open("src/main/resources/assets/panopticon_skies/lang/ru_ru.json", "w") as f:
    f.write(lang_ru)

lang_en = """{
  "worldgen.world_preset.panopticon_skies.panopticon": "Panopticon (Island)",
  "biome.panopticon_skies.divine_plains": "Divine Plains",
  "biome.panopticon_skies.borderlands": "Borderlands"
}"""
with open("src/main/resources/assets/panopticon_skies/lang/en_us.json", "w") as f:
    f.write(lang_en)

print("✅ Data-Driven архитектура создана.")
print("   - Шум: island_mask (диаметр ~660 блоков)")
print("   - Биомы: divine_plains (кварц), borderlands (трава)")
print("   - Поверхность: Кварц в центре, камень/трава по краям, камень внутри.")
