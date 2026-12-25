import os

print("🔧 Применяем финальные исправления на основе документации 1.21.1...")

# 1. Создаем критически важный тег, чтобы пресет появился в меню
os.makedirs("src/main/resources/data/minecraft/tags/worldgen/world_preset", exist_ok=True)
normal_tag = """{
  "values": [
    "panopticon_skies:panopticon"
  ]
}"""
with open("src/main/resources/data/minecraft/tags/worldgen/world_preset/normal.json", "w") as f:
    f.write(normal_tag)
print("✅ Создан тег normal.json. Пресет теперь будет виден в меню создания мира.")

# 2. Переписываем noise_settings со строгой типизацией (float вместо int там, где требуется)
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
    "barrier": 0.0,
    "fluid_level_floodedness": 0.0,
    "fluid_level_spread": 0.0,
    "lava": 0.0,
    "temperature": 0.0,
    "vegetation": 0.0,
    "continents": 0.0,
    "erosion": 0.0,
    "depth": 0.0,
    "ridges": 0.0,
    "initial_density_without_jaggedness": 0.0,
    "final_density": {
      "type": "minecraft:add",
      "argument1": {
        "type": "minecraft:y_clamped_gradient",
        "from_y": -64,
        "to_y": 320,
        "from_value": -64.0,
        "to_value": 320.0
      },
      "argument2": {
        "type": "minecraft:add",
        "argument1": -100.0,
        "argument2": {
          "type": "minecraft:mul",
          "argument1": -4.0,
          "argument2": {
            "type": "minecraft:noise",
            "noise": "panopticon_skies:island_mask",
            "xz_scale": 1.0,
            "y_scale": 1.0
          }
        }
      }
    },
    "vein_toggle": 0.0,
    "vein_ridged": 0.0,
    "vein_gap": 0.0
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

print("✅ Исправлен noise_settings:")
print("   - Все scale и значения заменены на float (1.0 вместо 1, 0.0 вместо 0)")
print("   - Использован валидный minecraft:y_clamped_gradient")
print("   - Математика: Y=100 дает плотность 0 (поверхность), края плавно опускаются.")

print("\n🚀 Всё готово к запуску!")
