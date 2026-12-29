#!/bin/bash
# Starts the pet shop's server over the repository's work/ folder: ./work/bin/start-server.sh [port]
# Needs the database (docker compose up -d db) and a Java 25 JDK (JAVA25_HOME, or JAVA_HOME).
set -e

SCRIPT_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"
WORK_DIR="$( cd "$SCRIPT_DIR/.." && pwd )"
PROJECT_ROOT="$( cd "$WORK_DIR/.." && pwd )"
cd "$WORK_DIR"

export JAVA_HOME="${JAVA25_HOME:-$JAVA_HOME}"
if [ -z "$JAVA_HOME" ] || [ ! -x "$JAVA_HOME/bin/java" ]; then
    echo "Set JAVA25_HOME (or JAVA_HOME) to a Java 25 JDK." >&2
    exit 1
fi

JAR_FILE="$PROJECT_ROOT/sources/petshop.backend/target/petshop.backend-1.0.0-server.jar"
if [ ! -f "$JAR_FILE" ]; then
    echo "Building $JAR_FILE..."
    (cd "$PROJECT_ROOT/sources" && mvn -q package -DskipTests)
fi

exec "$JAVA_HOME/bin/java" -jar "$JAR_FILE" --workdir="$WORK_DIR" "$@"
