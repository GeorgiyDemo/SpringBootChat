# syntax=docker/dockerfile:1.7

# 1. Собираем веб-клиент
FROM node:24-alpine AS web
WORKDIR /app/web
COPY web/package.json web/package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci --no-audit --no-fund
COPY web/ ./
RUN npm run build

# 2. Собираем Spring Boot и кладём статику внутрь jar
FROM maven:3.9.16-eclipse-temurin-21 AS backend
WORKDIR /app
COPY demkaserver/pom.xml ./
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:go-offline
COPY demkaserver/src ./src
RUN rm -rf ./src/main/resources/static
COPY --from=web /app/web/dist ./src/main/resources/static
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -Dmaven.test.skip=true package

# 3. Минимальный runtime
FROM eclipse-temurin:25-jre-alpine
LABEL org.opencontainers.image.title="SpringBootChat" \
      org.opencontainers.image.description="Long polling chat on Spring Boot and React" \
      org.opencontainers.image.source="https://github.com/GeorgiyDemo/SpringBootChat"
RUN addgroup -S -g 10001 app && adduser -S -u 10001 -G app app
WORKDIR /app
COPY --from=backend /app/target/demkaserver-*.jar app.jar
USER 10001:10001
EXPOSE 8080
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75"
HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
  CMD wget -qO- http://localhost:8080/actuator/health | grep -q '"status":"UP"' || exit 1
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
