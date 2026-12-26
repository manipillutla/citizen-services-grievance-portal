# Build the React frontend. The final application serves these static files
# from the same origin as the API, preserving the existing HttpOnly cookie flow.
FROM node:22-bookworm-slim AS frontend-build
WORKDIR /workspace/frontend
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

# Build the Spring Boot application and package the frontend into its static resources.
FROM maven:3.9.9-eclipse-temurin-21 AS backend-build
WORKDIR /workspace
COPY backend/pom.xml backend/pom.xml
COPY backend/src backend/src
COPY --from=frontend-build /workspace/frontend/dist/ backend/src/main/resources/static/
WORKDIR /workspace/backend
COPY deployment/maven-settings.xml /tmp/maven-settings.xml
RUN mvn -B -s /tmp/maven-settings.xml -DskipTests package

# Small runtime image. Render supplies PORT; Spring Boot reads it from the environment.
FROM eclipse-temurin:21-jre-jammy AS runtime
WORKDIR /app
RUN useradd --system --uid 10001 --create-home appuser
COPY --from=backend-build /workspace/backend/target/grievance-portal-backend-0.1.0-SNAPSHOT.jar /app/app.jar
USER 10001
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70.0 -XX:+UseSerialGC"
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
