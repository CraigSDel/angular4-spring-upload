#!/usr/bin/env bash
set -euo pipefail

APP_ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
WEBAPP_DIR="$APP_ROOT/webapp"

is_java_27() {
  local candidate="$1" version
  [[ -x "$candidate/bin/java" ]] || return 1
  version="$("$candidate/bin/java" -version 2>&1)" || return 1
  [[ "$version" == *'version "27'* ]]
}

# Prefer an explicitly configured Java 27, then look for one registered with
# macOS. A stale JAVA_HOME should not prevent discovery of the required JDK.
if [[ -n "${JAVA_HOME:-}" ]] && is_java_27 "$JAVA_HOME"; then
  JAVA_BIN="$JAVA_HOME/bin/java"
elif [[ "$(uname -s)" == "Darwin" ]] && [[ -x /usr/libexec/java_home ]]; then
  DISCOVERED_JAVA_HOME="$(/usr/libexec/java_home -v 27 2>/dev/null || true)"
  if [[ -n "$DISCOVERED_JAVA_HOME" ]] && is_java_27 "$DISCOVERED_JAVA_HOME"; then
    JAVA_HOME="$DISCOVERED_JAVA_HOME"
    export JAVA_HOME
    JAVA_BIN="$JAVA_HOME/bin/java"
  else
    JAVA_BIN=""
  fi
elif [[ -n "${JAVA_HOME:-}" ]]; then
  JAVA_BIN=""
else
  JAVA_BIN="java"
  if ! JAVA_VERSION="$("$JAVA_BIN" -version 2>&1)" || [[ "$JAVA_VERSION" != *'version "27'* ]]; then
    JAVA_BIN=""
  fi
fi

if [[ -z "$JAVA_BIN" ]]; then
  if command -v docker >/dev/null 2>&1 && docker info >/dev/null 2>&1; then
    echo "Java 27 is not installed locally; starting the containerized app..."
    docker build -t angular4-spring-upload:local "$APP_ROOT"
    mkdir -p "$APP_ROOT/upload-dir"
    exec docker run --rm -p "${PORT:-8080}:8080" \
      -v "$APP_ROOT/upload-dir:/app/upload-dir" \
      angular4-spring-upload:local "$@"
  fi
  echo "Java 27 is required, but no Java 27 installation was found." >&2
  if command -v docker >/dev/null 2>&1; then
    echo "Install a Java 27 JDK, or start Docker Desktop/Colima to run the containerized app." >&2
  elif [[ "$(uname -s)" == "Darwin" ]]; then
    echo "Install a Java 27 JDK, or install/start Docker to run the containerized app." >&2
  else
    echo "Set JAVA_HOME to a Java 27 installation, or install Docker to run the containerized app." >&2
  fi
  exit 1
fi

if [[ "$JAVA_BIN" != "java" ]]; then
  JAVA_VERSION="$("$JAVA_BIN" -version 2>&1)"
fi

if ! command -v node >/dev/null 2>&1 || ! command -v npm >/dev/null 2>&1; then
  echo "Node.js 24.15+ or 26, and npm, are required." >&2
  exit 1
fi
node -e 'const [major, minor] = process.versions.node.split(".").map(Number); if (!((major === 24 && minor >= 15) || major === 26)) { console.error(`Node.js 24.15+ or 26 is required. Found ${process.versions.node}.`); process.exit(1); }'

echo "Installing frontend dependencies..."
npm --prefix "$WEBAPP_DIR" ci

echo "Building the frontend and backend..."
npm --prefix "$WEBAPP_DIR" run build
cd "$APP_ROOT"
./mvnw clean package

echo "Starting the app at http://localhost:8080"
exec "$JAVA_BIN" -jar "$APP_ROOT/target/angular4-0.0.1-SNAPSHOT.war" "$@"
