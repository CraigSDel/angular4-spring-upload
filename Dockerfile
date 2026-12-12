FROM node:26-bookworm-slim AS frontend-build
WORKDIR /workspace/webapp
COPY webapp/package.json webapp/package-lock.json ./
RUN npm ci
COPY webapp/ ./
RUN npm run build

FROM eclipse-temurin:27-jdk AS app-build
WORKDIR /workspace
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY src/ src/
COPY --from=frontend-build /workspace/src/main/resources/static/ src/main/resources/static/
RUN ./mvnw -B clean package

FROM eclipse-temurin:27-jre AS runtime
WORKDIR /app
RUN mkdir -p /app/upload-dir && chown -R 10001:10001 /app
COPY --from=app-build --chown=10001:10001 /workspace/target/angular4-0.0.1-SNAPSHOT.war /app/app.war
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.war"]
