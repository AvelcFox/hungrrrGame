#!/usr/bin/env bash
set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
export JAVA_HOME="/home/avelc/.jdks/amazon-corretto-21.0.13.0.11-linux-x64"
export PATH="$JAVA_HOME/bin:$PATH"

echo "=== Starting MCFeast Test Server (Minecraft 1.21.1 / Fabric) ==="
echo "Java Version:"
java -version

cd "$SCRIPT_DIR"
./gradlew runServer --no-daemon
