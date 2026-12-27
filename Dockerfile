FROM eclipse-temurin:21-jdk AS builder
WORKDIR /workspace/toxutils
COPY --from=toxutils . .
WORKDIR /workspace/tox-auth
COPY gradlew build.gradle.kts settings.gradle.kts ./
COPY gradle ./gradle
COPY src ./src
RUN --mount=type=cache,target=/root/.gradle bash gradlew bootJar --no-daemon

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=builder /workspace/tox-auth/build/libs/*.jar app.jar
COPY docker-entrypoint.sh ./
EXPOSE 8080
ENTRYPOINT ["sh", "/app/docker-entrypoint.sh"]
