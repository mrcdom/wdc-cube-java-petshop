#!/bin/bash
# Takes the database back to the demonstration's data: ./work/bin/restore-data.sh [--yes]
# Everything in it goes: every user's changes, the sessions (everyone signs in again). Stop the server first, and start
# it again after. --yes skips the question (a scheduled restore of a public demonstration).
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

if [ "$1" != "--yes" ]; then
    read -r -p "Every change to the database of $WORK_DIR/config goes, and everyone signs in again. Restore? [y/N] " answer
    case "$answer" in
        y|Y|yes) ;;
        *) echo "Nothing was changed."; exit 0 ;;
    esac
fi

exec "$JAVA_HOME/bin/java" -jar "$JAR_FILE" --workdir="$WORK_DIR" --restore-data
