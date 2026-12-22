FROM node:22.23.3-bookworm-slim AS frontend
WORKDIR /build/frontend
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/index.html frontend/tsconfig.json frontend/vite.config.mjs ./
COPY frontend/src/ src/
RUN npm run build

FROM eclipse-temurin:25.0.5.1_2-jdk-noble AS build
WORKDIR /build
COPY .mvn/ .mvn/
COPY --chmod=755 mvnw ./
COPY pom.xml ./
COPY backend/src/main/ backend/src/main/
COPY --from=frontend /build/frontend/dist/ frontend/dist/
RUN ./mvnw -B -ntp -Dfrontend.skip=true -Dmaven.test.skip=true package

FROM eclipse-temurin:25.0.5.1_2-jre-noble
WORKDIR /app
RUN groupadd --gid 10001 stageensa \
    && useradd --uid 10001 --gid 10001 --no-create-home stageensa \
    && install -d -m 0700 -o stageensa -g stageensa /var/lib/stageensa/documents
COPY --from=build /build/target/stageensa.jar /app/stageensa.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/stageensa.jar"]
