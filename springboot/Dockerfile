FROM eclipse-temurin:27-jdk AS build

WORKDIR /workspace

COPY springboot/gradlew springboot/settings.gradle springboot/build.gradle ./
COPY springboot/gradle ./gradle
RUN chmod +x gradlew
COPY springboot/src/main ./src/main

RUN ./gradlew --no-daemon bootJar \
    && jar_path="$(find build/libs -maxdepth 1 -type f -name '*.jar' ! -name '*-plain.jar' -print -quit)" \
    && test -n "$jar_path" \
    && cp "$jar_path" /workspace/app.jar

FROM eclipse-temurin:27-jre

WORKDIR /app
COPY --from=build --chown=10001:10001 /workspace/app.jar ./app.jar
USER 10001:10001

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
