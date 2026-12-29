FROM eclipse-temurin:21-jdk AS construccion
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN sh ./mvnw -B -ntp -q dependency:go-offline
COPY src src
# Las pruebas levantan su propio PostgreSQL en Docker, así que se corren fuera de esta imagen.
RUN sh ./mvnw -B -ntp -q -DskipTests package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=construccion /app/target/garantias-*.jar app.jar
USER nobody
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
