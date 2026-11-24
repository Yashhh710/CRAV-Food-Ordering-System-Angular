# ==============================================================================
# Multi-stage Dockerfile for CRAV Food Ordering System
# Combines Angular 22 Frontend + Spring Boot 3.4 (Java 17) + SQLite Database
# Suitable for Render Web Service deployment
# ==============================================================================

# STAGE 1: Build the Angular frontend
FROM node:22-alpine AS frontend-builder
WORKDIR /app/frontend

COPY frontend/package*.json ./
RUN npm ci

COPY frontend/ ./
RUN npm run build

# STAGE 2: Build the Spring Boot backend
FROM eclipse-temurin:17-jdk-alpine AS backend-builder
WORKDIR /app/backend

COPY backend/gradle/ backend/gradle/
COPY backend/gradlew backend/build.gradle backend/settings.gradle ./
RUN chmod +x gradlew && ./gradlew --version

COPY backend/src/ backend/src/
RUN ./gradlew bootJar -x test --no-daemon

# STAGE 3: Final Production Runtime Container
FROM eclipse-temurin:17-jre-alpine AS runner
WORKDIR /app

# Create directory for persistent SQLite database and frontend assets
RUN mkdir -p /var/data /app/public /app/data && chmod 777 /var/data /app/data

# Copy built Angular frontend output into /app/public
COPY --from=frontend-builder /app/frontend/dist/frontend/browser/ /app/public/

# Copy executable Spring Boot JAR
COPY --from=backend-builder /app/backend/build/libs/royalfare-backend-1.0.0.jar app.jar

# Default environment variables for production
ENV PORT=5001 \
    DB_FILE=/var/data/royalfare.db \
    FRONTEND_DIR=/app/public \
    SPRING_PROFILES_ACTIVE=prod

EXPOSE 5001

# Run Spring Boot backend
ENTRYPOINT ["java", "-jar", "app.jar"]
