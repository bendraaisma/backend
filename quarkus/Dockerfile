FROM maven:3.9-eclipse-temurin-21 AS maven

FROM eclipse-temurin:27-jdk AS build

WORKDIR /workspace
COPY --from=maven /usr/share/maven /usr/share/maven
ENV MAVEN_HOME=/usr/share/maven
ENV PATH="${MAVEN_HOME}/bin:${PATH}"

COPY quarkus/pom.xml ./
COPY quarkus/src ./src
RUN mvn --version && mvn --batch-mode -DskipTests package

FROM eclipse-temurin:27-jre

WORKDIR /app
COPY --from=build --chown=10001:10001 /workspace/target/quarkus-app/ ./

EXPOSE 8080
USER 10001:10001
ENTRYPOINT ["java", "-Dquarkus.http.host=0.0.0.0", "-jar", "quarkus-run.jar"]
