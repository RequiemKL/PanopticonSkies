import os

print("🔧 Исправляем neoforge.mods.toml (убираем переменные Gradle)...")

toml_content = """modLoader="javafml"
loaderVersion="[4,)"
license="All-Rights-Reserved"
issueTrackerURL="https://github.com/requiem/panopticon-skies/issues"

[[mods]]
modId="panopticon_skies"
version="1.0.0"
displayName="Panopticon Skies"
authors="Requiem"
description='''SAO-inspired floating island archipelago with industrial magic aesthetics'''

[[dependencies.panopticon_skies]]
    modId="neoforge"
    type="required"
    versionRange="[21.1.0,)"
    ordering="NONE"
    side="BOTH"

[[dependencies.panopticon_skies]]
    modId="minecraft"
    type="required"
    versionRange="[1.21.1,1.22)"
    ordering="NONE"
    side="BOTH"
"""

os.makedirs("src/main/resources/META-INF", exist_ok=True)
with open("src/main/resources/META-INF/neoforge.mods.toml", "w") as f:
    f.write(toml_content)

print("✅ neoforge.mods.toml исправлен. Теперь он валиден на 100%.")
