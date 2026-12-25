import os
import shutil

print("🔥 ПОЛНЫЙ СБРОС ПАПКИ DATA...")
data_dir = "src/main/resources/data"
if os.path.exists(data_dir):
    shutil.rmtree(data_dir)
    print("✅ Папка data/ полностью удалена.")

print("🛠 Создание корректного World Preset (Пресет мира)...")
preset_dir = "src/main/resources/data/panopticon_skies/worldgen/world_preset"
os.makedirs(preset_dir, exist_ok=True)

# Это точная, валидная структура пресета мира для 1.21.1
# Она добавит кнопку "Panopticon" в меню выбора типа мира
preset_json = """{
  "dimensions": {
    "minecraft:overworld": {
      "type": "minecraft:overworld",
      "generator": {
        "type": "panopticon_skies:island",
        "biome_source": {
          "type": "minecraft:fixed",
          "biome": "minecraft:plains"
        }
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

with open(os.path.join(preset_dir, "panopticon.json"), "w") as f:
    f.write(preset_json)

print("✅ Готово. Пресет создан: panopticon_skies:panopticon")
