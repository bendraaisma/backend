FROM eclipse-temurin:27-jdk AS build

WORKDIR /workspace/micronaut

COPY micronaut/gradlew micronaut/settings.gradle.kts micronaut/build.gradle.kts micronaut/gradle.properties micronaut/openapi.properties micronaut/openapi.yaml ./
COPY micronaut/gradle ./gradle
RUN chmod +x gradlew
COPY micronaut/src/main ./src/main

RUN ./gradlew --no-daemon shadowJar \
    && jar_path="$(find build/libs -maxdepth 1 -type f -name '*-all.jar' -print -quit)" \
    && test -n "$jar_path" \
    && cp "$jar_path" /workspace/app.jar

FROM eclipse-temurin:27-jre

WORKDIR /app
COPY --from=build --chown=10001:10001 /workspace/app.jar ./app.jar
USER 10001:10001

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
