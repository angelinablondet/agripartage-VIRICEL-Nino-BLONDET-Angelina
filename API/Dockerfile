# ---------- Étape 1 : compilation avec Maven (JDK 27, bytecode Java 21 via java.version du pom) ----------
FROM maven:3.10.0-eclipse-temurin-27 AS build
WORKDIR /workspace

# Les dépendances sont mises en cache tant que le pom.xml ne change pas
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
# Les tests sont lancés par la CI (mvn -B verify) ; l'image ne fait que packager
RUN mvn -B -q package -DskipTests

# ---------- Étape 2 : image d'exécution légère (JRE 25) ----------
FROM eclipse-temurin:25-jre-alpine
WORKDIR /app

# L'application ne tourne pas en root
RUN addgroup -S agripartage && adduser -S agripartage -G agripartage
COPY --from=build /workspace/target/agripartage-api.jar app.jar
USER agripartage

EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=5s --start-period=40s --retries=5 \
  CMD wget -qO- http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
