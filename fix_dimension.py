import os
import shutil

print("🔧 Переходим на безопасный метод: Кастомное измерение...")

# 1. Полностью удаляем переопределения ванили и проблемные пресеты
dirs_to_remove = [
    "src/main/resources/data/minecraft",
    "src/main/resources/data/panopticon_skies/worldgen"
]
for d in dirs_to_remove:
    if os.path.exists(d):
        shutil.rmtree(d)
        print(f"✅ Удалено: {d}")

# 2. Создаем папки для нашего измерения
os.makedirs("src/main/resources/data/panopticon_skies/dimension_type", exist_ok=True)
os.makedirs("src/main/resources/data/panopticon_skies/dimension", exist_ok=True)

# 3. Создаем тип измерения (параметры мира: высота, свет и т.д.)
dimension_type_content = """{
  "ultrawarm": false,
  "natural": true,
  "piglin_safe": false,
  "respawn_anchor_works": false,
  "bed_works": true,
  "has_raids": false,
  "has_skylight": true,
  "has_ceiling": false,
  "coordinate_scale": 1.0,
  "ambient_light": 0.0,
  "logical_height": 384,
  "infiniburn": "#minecraft:infiniburn_overworld",
  "min_y": -64,
  "height": 384,
  "monster_spawn_light_level": {
    "type": "minecraft:uniform",
    "value": {
      "min_inclusive": 0,
      "max_inclusive": 7
    }
  },
  "monster_spawn_block_light_limit": 0
}"""

with open("src/main/resources/data/panopticon_skies/dimension_type/the_island.json", "w") as f:
    f.write(dimension_type_content)

# 4. Создаем само измерение, которое использует НАШ генератор
dimension_content = """{
  "type": "panopticon_skies:the_island",
  "generator": {
    "type": "panopticon_skies:island",
    "biome_source": {
      "type": "minecraft:fixed",
      "biome": "minecraft:plains"
    }
  }
}"""

with open("src/main/resources/data/panopticon_skies/dimension/the_island.json", "w") as f:
    f.write(dimension_content)

print("✅ Создано безопасное измерение: panopticon_skies:the_island")
print("   Теперь игра не будет крашиться при создании обычного мира.")
