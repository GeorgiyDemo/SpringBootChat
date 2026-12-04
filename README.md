# SpringBootChat 2.0

Современное возрождение курсового проекта: чат с long polling, переписанный на актуальный стек.

- **Backend:** Spring Boot 4.2, Java 21, Spring Data MongoDB, Jakarta Validation, Actuator, OpenAPI.
- **Frontend:** React 19, TypeScript, Vite 8, Tailwind CSS 4.
- **Инфраструктура:** Docker Compose, MongoDB 8, healthchecks, GitHub Actions, Dependabot.
- **Безопасность:** BCrypt для паролей и мастер-ключей, Bearer-токены, отдельный MongoDB-пользователь приложения, валидация запросов.

Старый JavaFX-клиент остался в `newclient/` как исторический артефакт и больше не поддерживается.

---

## Скриншоты

| Вход | Чат |
|---|---|
| ![Вход](docs/screenshots/auth.png) | ![Чат](docs/screenshots/chat-light.png) |

| Тёмная тема | Мобильный вид |
|---|---|
| ![Тёмная тема](docs/screenshots/chat-dark.png) | ![Мобильный вид](docs/screenshots/chat-mobile.png) |

---

## Быстрый старт

Нужен только Docker.

```bash
[ -f .env ] || cp .env.example .env
docker compose up -d --build
```

Откройте:

- приложение — [http://localhost:8080](http://localhost:8080)
- Swagger UI — [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- healthcheck — [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health)

Остановить:

```bash
docker compose down
```

Удалить вместе с базой:

```bash
docker compose down -v
```

> Значения в `.env.example` предназначены для локального запуска. Для production
> смените `MONGO_ROOT_PASSWORD` и `MONGO_APP_PASSWORD`, поставьте приложение за
> reverse proxy с HTTPS и при необходимости отключите Swagger:
> `SPRINGDOC_ENABLED=false`. Если меняете пароли MongoDB после первого запуска,
> удалите старый volume через `docker compose down -v`.

---

## Локальная разработка

Нужны Docker, Java 21 и Node.js 24+.

```bash
[ -f .env ] || cp .env.example .env
make dev
```

Скрипт поднимет MongoDB в Docker, backend на `:8080` (или `APP_PORT`) и Vite на `:5173`.
Фронтенд проксирует `/api` на backend, CORS уже настроен.

Полезные команды:

```bash
make up      # production-сборка в Docker
make down    # остановить контейнеры
make logs    # логи приложения
make test    # backend-тесты + frontend-lint
make build   # собрать единый jar с фронтендом
make clean   # очистить target/static/dist
make update  # показать доступные обновления зависимостей
```

MongoDB после выхода из `make dev` остаётся запущенной — так следующий старт быстрее.
Остановить её: `docker compose stop mongo`.

---

## Переменные окружения

Все значения из `.env` необязательны — в `docker-compose.yml` есть значения для локального запуска.

| Переменная | По умолчанию | Назначение |
|---|---|---|
| `APP_PORT` | `8080` | Порт приложения (Docker и `make dev`) |
| `MONGO_PORT` | `27017` | Порт MongoDB на localhost |
| `MONGO_ROOT_USER` | `chat_root` | Root-пользователь MongoDB (только init/healthcheck) |
| `MONGO_ROOT_PASSWORD` | `chat_root_password` | Root-пароль MongoDB |
| `MONGO_APP_USER` | `chat_app` | Пользователь приложения с ролью `readWrite` |
| `MONGO_APP_PASSWORD` | `chat_app_password` | Пароль пользователя приложения |
| `MONGO_DB` | `SpringBootChat` | Имя базы |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,...` | Разрешённые origin для dev-фронтенда |
| `LONG_POLL_TIMEOUT` | `25s` | Сколько держать long poll запрос |
| `LONG_POLL_INTERVAL` | `700ms` | Интервал проверки новых сообщений |
| `ACCESS_TOKEN_TTL` | `12h` | Время жизни access-токена |
| `REFRESH_TOKEN_TTL` | `30d` | Время жизни refresh-токена |
| `SPRINGDOC_ENABLED` | `true` | Включить Swagger UI и OpenAPI |

При запуске jar напрямую также работают стандартные переменные Spring Boot:
`SPRING_MONGODB_URI` (полный URI), `PORT`, `JAVA_OPTS`.

---

## API

Все защищённые запросы используют заголовок:

```http
Authorization: Bearer <token>
```

При регистрации и входе выдаётся короткоживущий access-токен и refresh-токен.
Когда access-токен истекает, клиент меняет refresh-токен на новую пару через
`POST /api/auth/refresh`; refresh-токен одноразовый и при обмене ротируется.
Выход (`POST /api/auth/logout`) инвалидирует оба токена на всех устройствах.

| Метод | Путь | Описание |
|---|---|---|
| `POST` | `/api/auth/register` | Регистрация |
| `POST` | `/api/auth/login` | Вход по e-mail и паролю |
| `POST` | `/api/auth/refresh` | Обмен refresh-токена на новую пару токенов |
| `GET` | `/api/auth/me` | Текущий пользователь |
| `POST` | `/api/auth/logout` | Выход и инвалидация токенов |
| `PUT` | `/api/auth/password` | Смена пароля по мастер-ключу |
| `GET` | `/api/users?search=` | Поиск пользователей |
| `GET` | `/api/rooms` | Комнаты пользователя |
| `POST` | `/api/rooms` | Создать комнату |
| `GET` | `/api/rooms/{id}` | Информация о комнате |
| `DELETE` | `/api/rooms/{id}` | Удалить комнату (создатель) |
| `GET` | `/api/rooms/{id}/members` | Участники |
| `POST` | `/api/rooms/{id}/members` | Добавить участника (создатель) |
| `DELETE` | `/api/rooms/{id}/members/{userId}` | Удалить участника (создатель) |
| `GET` | `/api/rooms/{id}/messages?before=&limit=` | История сообщений |
| `POST` | `/api/rooms/{id}/messages` | Отправить сообщение |
| `DELETE` | `/api/messages/{id}` | Удалить сообщение |
| `GET` | `/api/longpoll?ts=` | Обновления: сообщения, удаления, события комнат |

### Long polling

1. Первый запрос `GET /api/longpoll` без `ts` возвращает серверное время — стартовый курсор.
2. Клиент передаёт `ts` и ждёт до 25 секунд.
3. Если появились новые сообщения, удаления или события комнат, сервер отвечает сразу:
   ```json
   {
     "messages": [...],
     "deletedMessageIds": ["..."],
     "roomEvents": [
       {"roomId": "...", "roomName": "...", "type": "MEMBER_ADDED"}
     ],
     "ts": 1790000000000
   }
   ```
4. Если нет — возвращает пустые списки и тот же `ts`, после чего клиент повторяет запрос.

События комнат (`MEMBER_ADDED`, `MEMBER_REMOVED`, `ROOM_DELETED`) хранятся 7 дней
и адресованы конкретному пользователю: так клиент узнаёт об изменениях, даже если
комната уже недоступна. Время хранится в UNIX-миллисекундах; метки сообщений и
событий выдаёт общий монотонный счётчик в MongoDB, поэтому курсор не теряет
записи, созданные в одну миллисекунду или на разных инстансах.

---

## Архитектура

```
.
├── demkaserver/          # Spring Boot API
│   └── src/main/java/com/demka/demkaserver
│       ├── config/       # CORS, OpenAPI, миграция данных
│       ├── controllers/  # REST-контроллеры
│       ├── dto/          # Request/response records
│       ├── entities/     # Документы MongoDB
│       ├── errors/       # Единый формат ошибок
│       ├── repos/        # Spring Data repositories
│       ├── security/     # Bearer-токены, BCrypt
│       └── services/     # Бизнес-логика и long polling
├── web/                  # React-клиент
│   └── src
│       ├── components/   # UI и диалоги
│       ├── hooks/        # auth, chat, long poll, theme
│       └── lib/          # форматирование и утилиты
├── docker/mongo-init/    # init-скрипт отдельного пользователя Mongo
├── scripts/dev.sh        # запуск backend + frontend
├── Dockerfile            # multi-stage: web → backend → runtime
└── docker-compose.yml
```

### Почему long polling

Проект изначально был про long polling, и это осталось его фишкой:
не нужны WebSocket-библиотеки, sticky sessions и отдельный брокер.
На Java 21 включены виртуальные потоки, поэтому блокирующие запросы
дешёвы и не съедают платформенные потоки Tomcat.

### Совместимость со старыми данными

- Старые пароли в SHA-256 принимаются и автоматически заменяются на BCrypt при входе.
- Старые мастер-ключи в открытом виде принимаются и заменяются на BCrypt.
- Время в секундах мигрируется в миллисекунды.
- Последнее сообщение для списка чатов заполняется автоматически.
- Старая папка `database/` не подключена к Docker Compose. Если нужны старые чаты,
  импортируйте её в контейнер Mongo отдельно — миграции применятся при старте.

---

## Обновление зависимостей

- Версии Spring Boot, Jackson, MongoDB driver и Lombok управляются BOM'ом Spring Boot.
- Версии React, Vite, TypeScript и Tailwind зафиксированы в `web/package-lock.json`.
- Dependabot (`.github/dependabot.yml`) weekly проверяет Maven, npm, Dockerfile,
  Docker Compose и GitHub Actions.
- Локально:

```bash
make update
```

Для обновления Spring Boot достаточно изменить версию parent в
`demkaserver/pom.xml` — остальные версии подтянутся автоматически.

---

## Тесты

```bash
make test
```

- Backend: JUnit 6 + Mockito, unit-тесты сервисов и PasswordService.
- Frontend: ESLint + TypeScript strict; production-сборка выполняется в `make build` и CI.
- CI запускает тесты на push в `master`/`dev` и на pull request.

---

## Лицензия

Проект распространяется по лицензии из [LICENSE](LICENSE).
