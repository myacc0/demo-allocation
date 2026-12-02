FROM eclipse-temurin:25-jdk AS build

WORKDIR /app
COPY . .
RUN ./gradlew --no-daemon -Pvaadin.productionMode=true bootJar

FROM eclipse-temurin:25-jre

WORKDIR /app
COPY --from=build /app/build/libs/allocation-*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
