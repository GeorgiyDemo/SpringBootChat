#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

if [ -z "${JAVA_HOME:-}" ]; then
  if [ -d /opt/homebrew/opt/openjdk@21 ]; then
    export JAVA_HOME=/opt/homebrew/opt/openjdk@21
  elif command -v /usr/libexec/java_home >/dev/null 2>&1; then
    export JAVA_HOME="$(/usr/libexec/java_home -v 21 2>/dev/null || true)"
  fi
fi

if [ ! -d web/node_modules ]; then
  (cd web && npm ci)
fi
(cd web && npm run build)

STATIC_DIR="demkaserver/src/main/resources/static"
cleanup() {
  rm -rf "$STATIC_DIR"
}
trap cleanup EXIT

rm -rf "$STATIC_DIR"
mkdir -p "$STATIC_DIR"
cp -R web/dist/. "$STATIC_DIR"/

(cd demkaserver && ./mvnw -B clean package -DskipTests)

JAR="$(ls -1 demkaserver/target/*.jar | head -1)"
echo
echo "Готово: $JAR"
echo "Запуск: java -jar $JAR"
