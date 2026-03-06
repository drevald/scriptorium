FROM gradle:8-jdk17 AS build
WORKDIR /app
COPY build.gradle settings.gradle ./
RUN gradle dependencies --no-daemon
COPY src ./src
RUN gradle bootJar --no-daemon

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/build/libs/scriptorium.jar app.jar
VOLUME /audio
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]
