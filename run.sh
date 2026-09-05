#!/bin/bash
# Compiles and launches the game.
set -e

cd "$(dirname "$0")"

mkdir -p out
javac -d out $(find src -name "*.java")

# Project root must be on the classpath: resources are loaded as /src/res/...
java -cp "out:." src.main.Main
