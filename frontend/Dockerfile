FROM maven:3.10.2-eclipse-temurin-25-noble AS build
WORKDIR /workspace
COPY pom.xml ./
COPY frontend/ frontend/
RUN --mount=type=cache,id=fadedrop-maven,target=/root/.m2,sharing=locked \
    mvn -B -ntp -f frontend/pom.xml package

FROM nginx:stable-alpine AS frontend
COPY docker/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /workspace/frontend/target/dist/ /usr/share/nginx/html/
