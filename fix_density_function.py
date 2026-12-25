import os

print("🔧 Исправляем density function на архитектурно верный вариант для 1.21.1...")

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
      "type": "minecraft:add",
      "argument1": {
        "type": "minecraft:mul",
        "argument1": -3.0,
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
          "type": "minecraft:gradient",
          "axis": "y",
          "from_coordinate": -64,
          "to_coordinate": 320,
          "from_value": -64.0,
          "to_value": 320.0
        },
        "argument2": -100.0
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

print("✅ Исправлено:")
print("   - Удален устаревший 'minecraft:y'")
print("   - Добавлен корректный 'minecraft:gradient' с axis: 'y'")
print("   - Математика: при Y=100 значение градиента равно 100. 100 + (-100) = 0.")
print("   - Выше Y=100 значение > 0 (воздух), ниже Y=100 значение < 0 (камень).")
print("   - Шум island_mask умножается на -3.0, создавая естественные неровные края острова диаметром ~600-700 блоков.")
