# syntax=docker/dockerfile:1

# ───────── budowanie (JDK i Gradle tylko w tym etapie) ─────────
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app

COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
COPY api api
COPY src src
RUN --mount=type=cache,target=/root/.gradle \
    ./gradlew bootWar --no-daemon --console=plain \
    && cp build/libs/*.war app.war

# ───────── obraz uruchomieniowy ─────────
FROM eclipse-temurin:25-jre-alpine
WORKDIR /app

RUN addgroup -S hiccup && adduser -S hiccup -G hiccup
COPY --from=build /app/app.war app.war
USER hiccup

EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.war"]
