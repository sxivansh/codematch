# The single-app live demo (used by free hosting)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY . .
RUN mvn -q -DskipTests package -pl demo-app -am

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/demo-app/target/demo-app-1.0.0-exec.jar app.jar
USER 1000
CMD ["java", "-XX:MaxRAMPercentage=65", "-XX:+UseSerialGC", "-jar", "app.jar"]
