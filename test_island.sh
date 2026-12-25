#!/bin/bash

echo "Building mod..."
./gradlew build

echo "Starting client..."
./gradlew runClient &

# Ждем запуска Minecraft (примерно 30 секунд)
sleep 30

echo "Use these commands in Minecraft:"
echo "/tp 0 128 0"
echo "/gamemode spectator"
echo "/tp 400 128 0"
echo "/tp 0 60 0"
