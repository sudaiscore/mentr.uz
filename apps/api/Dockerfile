FROM eclipse-temurin:21-jdk-jammy AS build

WORKDIR /workspace

COPY apps/api/gradlew ./apps/api/gradlew
COPY apps/api/gradlew.bat ./apps/api/gradlew.bat
COPY apps/api/gradle ./apps/api/gradle
COPY apps/api/settings.gradle.kts ./apps/api/settings.gradle.kts
COPY apps/api/build.gradle.kts ./apps/api/build.gradle.kts
COPY apps/api/src ./apps/api/src

RUN sed -i 's/\r$//' ./apps/api/gradlew \
    && chmod +x ./apps/api/gradlew \
    && cd ./apps/api \
    && ./gradlew --no-daemon bootJar

FROM eclipse-temurin:21-jre-jammy AS runtime

WORKDIR /app

ENV SPRING_PROFILES_ACTIVE=prod
ENV PORT=8080

COPY --from=build /workspace/apps/api/build/libs/mentr-api.jar /app/mentr-api.jar

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java ${JAVA_OPTS:-} -jar /app/mentr-api.jar"]
