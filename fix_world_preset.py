import os
import shutil

print("🔧 Исправляем способ загрузки мира (убираем опасный оверрайд)...")

# 1. Удаляем опасный файл, который ломает реестры
bad_file = "src/main/resources/data/minecraft/dimension/overworld.json"
if os.path.exists(bad_file):
    os.remove(bad_file)
    print(f"✅ Удален проблемный файл: {bad_file}")

# 2. Создаем правильную папку для World Preset
preset_dir = "src/main/resources/data/panopticon_skies/worldgen/world_preset"
os.makedirs(preset_dir, exist_ok=True)

# 3. Создаем корректный JSON пресета мира
# Он определяет, как генерировать Overworld, Nether и End
preset_content = """{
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
    f.write(preset_content)

print("✅ Создан безопасный World Preset: panopticon_skies:panopticon")
print("   Теперь игра не будет крашиться при загрузке меню миров.")
