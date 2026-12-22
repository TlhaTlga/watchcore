FROM eclipse-temurin:21-jdk-jammy AS build

WORKDIR /workspace

COPY gradlew gradlew.bat settings.gradle build.gradle ./
COPY gradle ./gradle
RUN chmod +x gradlew

COPY src ./src
COPY agent ./agent
RUN ./gradlew clean bootJar --no-daemon

FROM mcr.microsoft.com/playwright/java:v1.60.0-noble

WORKDIR /app

COPY --from=build /workspace/build/libs/*.jar app.jar

RUN mkdir -p /var/lib/watchcore/screenshots \
    && chown -R pwuser:pwuser /app /var/lib/watchcore

USER pwuser

ENV SPRING_PROFILES_ACTIVE=prod \
    WATCHCORE_SCREENSHOT_PATH=/var/lib/watchcore/screenshots

EXPOSE 8080

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
