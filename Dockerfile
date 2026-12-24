FROM maven:3.10.2-eclipse-temurin-21-noble AS maven-base
WORKDIR /workspace
COPY pom.xml ./

FROM maven-base AS backend-build
COPY backend/ backend/
RUN --mount=type=cache,id=fadedrop-maven,target=/root/.m2,sharing=locked \
    mvn -B -f backend/pom.xml package

FROM eclipse-temurin:21-jre-noble AS backend
WORKDIR /app
COPY --from=backend-build /workspace/backend/target/backend-*.jar app.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]

FROM maven-base AS frontend-build
COPY frontend/ frontend/
RUN --mount=type=cache,id=fadedrop-maven,target=/root/.m2,sharing=locked \
    mvn -B -f frontend/pom.xml package

FROM nginx:stable-alpine AS frontend
COPY docker/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=frontend-build /workspace/frontend/target/dist/ /usr/share/nginx/html/
