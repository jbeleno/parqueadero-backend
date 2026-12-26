# ── Stage 1: Build ──────────────────────────────────────────
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app

# Cache Maven wrapper + dependencies
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

# Copy source and build
COPY src src
RUN ./mvnw clean package -DskipTests -B

# ── Stage 2: Runtime ───────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Create non-root user y carpeta de imagenes con ownership correcto
RUN addgroup -S spring && adduser -S spring -G spring \
 && mkdir -p /app/images \
 && chown -R spring:spring /app /app/images

USER spring:spring

COPY --from=build --chown=spring:spring /app/target/parqueaderos-api-0.0.1-SNAPSHOT.jar app.jar

ARG VERSION=desarrollo
ENV APP_VERSION=$VERSION

EXPOSE 8080

HEALTHCHECK --start-period=180s --interval=15s --timeout=5s CMD wget -qO /dev/null http://localhost:${PORT:-8080}/api/health || exit 1

ENTRYPOINT ["java", "-jar", "app.jar"]
