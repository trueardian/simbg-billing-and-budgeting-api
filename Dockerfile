FROM docker.io/library/eclipse-temurin:25-jdk AS build

WORKDIR /app

COPY gradle ./gradle
COPY gradlew build.gradle settings.gradle ./

RUN sed -i 's/\r$//' gradlew && chmod +x gradlew

COPY src ./src

RUN ./gradlew --no-daemon bootJar -x test && cp build/libs/*.jar app.jar

FROM docker.io/library/eclipse-temurin:25-jre

WORKDIR /app

ENV TZ=Asia/Jakarta

COPY --from=build --chown=10001:10001 /app/app.jar ./app.jar

USER 10001:10001

EXPOSE 8085

ENTRYPOINT ["java", "-jar", "app.jar"]
