#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

umask 077
if [ ! -f .env ]; then
  cp .env.example .env
  echo "Создан .env из .env.example"
fi
chmod 600 .env 2>/dev/null || true

# Читаем только известные ключи: старые .env могли содержать MONGO_URL
# с символами &, которые нельзя безопасно выполнять через source.
while IFS='=' read -r key value || [ -n "${key:-}" ]; do
  key="${key%$'\r'}"
  value="${value%$'\r'}"
  value="${value%\"}"
  value="${value#\"}"
  value="${value%\'}"
  value="${value#\'}"
  case "$key" in
    APP_PORT|MONGO_PORT|MONGO_ROOT_USER|MONGO_ROOT_PASSWORD|MONGO_APP_USER|MONGO_APP_PASSWORD|MONGO_DB|MONGO_AUTH_DB|CORS_ALLOWED_ORIGINS|LONG_POLL_TIMEOUT|LONG_POLL_INTERVAL|ACCESS_TOKEN_TTL|REFRESH_TOKEN_TTL|SPRINGDOC_ENABLED)
      if [ -z "${!key:-}" ]; then
        export "$key=$value"
      fi
      ;;
  esac
done < .env

export MONGO_USER="${MONGO_APP_USER:-chat_app}"
export MONGO_PASSWORD="${MONGO_APP_PASSWORD:-chat_app_password}"
export MONGO_DB="${MONGO_DB:-SpringBootChat}"
export MONGO_PORT="${MONGO_PORT:-27017}"
export MONGO_HOST="localhost"
export MONGO_AUTH_DB="${MONGO_DB}"
export PORT="${APP_PORT:-8080}"
export VITE_PROXY_TARGET="http://localhost:${PORT}"

if [ -z "${JAVA_HOME:-}" ]; then
  if [ -d /opt/homebrew/opt/openjdk@21 ]; then
    export JAVA_HOME=/opt/homebrew/opt/openjdk@21
  elif command -v /usr/libexec/java_home >/dev/null 2>&1; then
    export JAVA_HOME="$(/usr/libexec/java_home -v 21 2>/dev/null || true)"
  fi
fi

# В dev-режиме статику отдаёт Vite, а не старый production-билд из target.
rm -rf demkaserver/target/classes/static

echo "Запускаем MongoDB..."
docker compose up -d --wait mongo

if [ ! -d web/node_modules ]; then
  echo "Устанавливаем фронтенд-зависимости..."
  (cd web && npm ci)
fi

cleanup() {
  echo
  echo "Останавливаем dev-серверы..."
  if [ -n "${BACKEND_PID:-}" ]; then
    pkill -P "$BACKEND_PID" 2>/dev/null || true
    kill "$BACKEND_PID" 2>/dev/null || true
  fi
  if [ -n "${FRONTEND_PID:-}" ]; then
    pkill -P "$FRONTEND_PID" 2>/dev/null || true
    kill "$FRONTEND_PID" 2>/dev/null || true
  fi
}
trap cleanup EXIT INT TERM

echo "Backend:  http://localhost:${PORT}"
echo "Swagger:  http://localhost:${PORT}/swagger-ui.html"
echo "Frontend: http://localhost:5173"
echo

(cd demkaserver && ./mvnw spring-boot:run) &
BACKEND_PID=$!

(cd web && npm run dev) &
FRONTEND_PID=$!

wait
