FROM maven:3.9.6-eclipse-temurin-21 AS builder
WORKDIR /app/discoveryserver

COPY pom.xml ./
COPY src/ src/

RUN mvn -q clean package -DskipTests


FROM eclipse-temurin:21-jre-jammy
WORKDIR /app/discoveryserver

COPY --from=builder /app/discoveryserver/target/*.jar app.jar

ENTRYPOINT ["java", "-jar", "app.jar"]
