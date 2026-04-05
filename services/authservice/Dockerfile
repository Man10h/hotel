FROM maven:3.9.6-eclipse-temurin-21 AS builder
WORKDIR /app/authservice

COPY pom.xml ./
COPY src/ src/

RUN mvn -q clean package -DskipTests


FROM eclipse-temurin:21-jre-jammy
WORKDIR /app/authservice

COPY --from=builder /app/authservice/target/*.jar app.jar

ENTRYPOINT ["java", "-jar", "app.jar"]
