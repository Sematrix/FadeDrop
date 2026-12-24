FROM maven:3.10.2-eclipse-temurin-25-noble AS build
WORKDIR /workspace
COPY pom.xml ./
COPY backend/pom.xml backend/
COPY backend/src/ backend/src/
RUN --mount=type=cache,id=fadedrop-maven,target=/root/.m2,sharing=locked \
    mvn -B -ntp -f backend/pom.xml package

FROM eclipse-temurin:25-jre-noble AS backend
# The Compose health check sends an HTTP OPTIONS request with curl.
RUN --mount=type=cache,target=/var/lib/apt/lists,sharing=locked \
    apt-get update && apt-get install -y --no-install-recommends curl
WORKDIR /app
COPY --from=build /workspace/backend/target/backend-*.jar app.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
