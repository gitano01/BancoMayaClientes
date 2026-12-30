FROM maven:3.9-eclipse-temurin-17 AS compilar
WORKDIR /app
COPY pom.xml .
COPY src src
# Las pruebas ya las pasó Jenkins, con su propia base
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp -DskipTests package

FROM eclipse-temurin:17-jre
RUN useradd --system app
COPY --from=compilar /app/target/*.jar /app.jar
USER app
EXPOSE 8081
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=60", "-jar", "/app.jar"]
