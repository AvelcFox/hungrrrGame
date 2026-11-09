#!/usr/bin/env bash
set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
export JAVA_HOME="/home/avelc/.jdks/amazon-corretto-21.0.13.0.11-linux-x64"
export PATH="$JAVA_HOME/bin:$PATH"

cd "$SCRIPT_DIR"

if [ ! -f "fabric-server-launch.jar" ]; then
    echo "fabric-server-launch.jar not found in $(pwd)."
    echo "To download and install the Fabric server launcher:"
    echo "  curl -OJ https://meta.fabricmc.net/v2/versions/loader/1.21.1/0.16.9/1.0.1/server/jar"
    echo "  mv *server*.jar fabric-server-launch.jar"
    echo "Or run the developer test server via ./run_server.sh in the project root."
    exit 1
fi

java -Xms4G -Xmx8G -jar fabric-server-launch.jar nogui
