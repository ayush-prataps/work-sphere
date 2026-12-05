FROM maven:3.9.9-eclipse-temurin-21 AS builder
WORKDIR /build

COPY pom.xml .
COPY common-proto/pom.xml common-proto/pom.xml
COPY workflow-service/pom.xml workflow-service/pom.xml
COPY notification-service/pom.xml notification-service/pom.xml

COPY common-proto/src common-proto/src
COPY workflow-service/src workflow-service/src

RUN mvn -B -pl workflow-service -am package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=builder /build/workflow-service/target/workflow-service-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
