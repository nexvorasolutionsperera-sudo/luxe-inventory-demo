# Stage 1: build the JAR (tests run earlier, in CI)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q clean package -DskipTests

# Stage 2: small runtime image
FROM eclipse-temurin:17-jre-alpine
RUN apk upgrade --no-cache && addgroup -S app && adduser -S -G app -u 10001 app
WORKDIR /app
COPY --from=build /app/target/category-service.jar app.jar
USER 10001
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=5 \
  CMD wget -qO- http://127.0.0.1:8080/actuator/health || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
