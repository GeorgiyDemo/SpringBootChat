#!/bin/sh
set -eu

# Создаёт отдельного пользователя приложения с ролью readWrite только на одну БД.
# Root-пользователь остаётся только для инициализации и healthcheck.
mongosh --quiet \
  --username "$MONGO_INITDB_ROOT_USERNAME" \
  --password "$MONGO_INITDB_ROOT_PASSWORD" \
  --authenticationDatabase admin \
  --eval "
    const appDb = db.getSiblingDB('$MONGO_DB');
    appDb.createUser({
      user: '$MONGO_APP_USER',
      pwd: '$MONGO_APP_PASSWORD',
      roles: [{ role: 'readWrite', db: '$MONGO_DB' }]
    });
  "
