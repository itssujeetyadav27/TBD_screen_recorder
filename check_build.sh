#!/usr/bin/env bash
set -e

echo "=== TBD Screen Recorder Local Build & Compilation Check ==="

# Check if Gradle 8.5 exists locally, download if missing
if [ ! -d "gradle-8.5" ]; then
    echo "Downloading Gradle 8.5..."
    wget -q https://services.gradle.org/distributions/gradle-8.5-bin.zip
    unzip -q gradle-8.5-bin.zip
    rm -f gradle-8.5-bin.zip
fi

echo "Running Kotlin compilation check..."
./gradle-8.5/bin/gradle compileDebugKotlin

echo "=== Compilation check passed successfully! ==="
