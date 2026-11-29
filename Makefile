JAVA_HOME ?= $(shell if [ -d /opt/homebrew/opt/openjdk@21 ]; then echo /opt/homebrew/opt/openjdk@21; elif command -v /usr/libexec/java_home >/dev/null 2>&1; then /usr/libexec/java_home -v 21 2>/dev/null; fi)
export JAVA_HOME

.PHONY: dev up down logs build test lint update

dev:
	./scripts/dev.sh

up:
	docker compose up -d --build

down:
	docker compose down

logs:
	docker compose logs -f app

build:
	./scripts/build.sh

test:
	(cd demkaserver && ./mvnw -B clean test)
	(cd web && npm run lint)

lint:
	(cd web && npm run lint)

clean:
	(cd demkaserver && ./mvnw -B clean)
	rm -rf demkaserver/src/main/resources/static web/dist

update:
	(cd demkaserver && ./mvnw versions:display-dependency-updates versions:display-plugin-updates)
	(cd web && npm outdated || true)
