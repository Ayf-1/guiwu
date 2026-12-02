# syntax=docker/dockerfile:1

FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY maven-settings.xml .
COPY pom.xml .
RUN mvn -q -s maven-settings.xml -DskipTests dependency:go-offline
COPY src ./src
RUN mvn -q -s maven-settings.xml -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
ENV TZ=Asia/Shanghai
COPY --from=build /workspace/target/guiwu-backend-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 1237
ENTRYPOINT ["java", "-jar", "app.jar"]
