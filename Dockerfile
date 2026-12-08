# syntax=docker/dockerfile:1

# ---------- build ----------
FROM maven:3.9.16-eclipse-temurin-25 AS build

WORKDIR /workspace

# dependency:go-offline может зависать на разрешении плагинов,
# поэтому зависимости скачиваются сразу в package.
COPY pom.xml ./
COPY src ./src

RUN mvn -B -ntp -DskipTests package

# ---------- runtime ----------
FROM eclipse-temurin:25-jre-alpine AS runtime

LABEL org.opencontainers.image.title="AvengersCardGame" \
      org.opencontainers.image.description="Telegram bot for AvengersCardGame" \
      org.opencontainers.image.source="https://github.com/georgii-prosk/AvengersCardGame"

WORKDIR /app

RUN addgroup -S app \
    && adduser -S -G app app

COPY --from=build --chown=app:app \
    /workspace/target/avengers-card-game-1.0.0-SNAPSHOT.jar \
    /app/app.jar

USER app

ENV JAVA_OPTS=""

# exec нужен, чтобы java получал SIGTERM и корректно завершался.
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
