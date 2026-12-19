# Dockerfile unique et parametre : un meme fichier construit les 10 modules (ARG MODULE).
# Construction en 2 etapes : (1) Maven compile et empaquete le .jar, (2) une image Java minimale l'execute.
# Contexte de construction : la racine du depot (voir docker-compose.yml).

# ---------- Etape 1 : construction ----------
FROM maven:3.9-eclipse-temurin-21 AS build
ARG MODULE
WORKDIR /build
# 1) On copie d'abord le seul pom.xml : les dependances sont telechargees dans une couche mise en cache,
#    donc un changement de code ne relance pas le telechargement.
COPY ${MODULE}/pom.xml .
RUN mvn -B -q dependency:go-offline || true
# 2) Puis le code source, et on empaquette sans lancer les tests.
COPY ${MODULE}/src ./src
RUN mvn -B -q package -DskipTests && cp target/*.jar /build/app.jar

# ---------- Etape 2 : execution ----------
FROM eclipse-temurin:21-jre-alpine
ARG PORT
WORKDIR /app
# Utilisateur sans droits : le service ne tourne jamais en root.
RUN addgroup -S app && adduser -S app -G app && mkdir -p /app/uploads && chown -R app:app /app
COPY --from=build --chown=app:app /build/app.jar /app/app.jar
USER app
# Memoire limitee : 10 JVM tournent ensemble sur la meme machine.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC"
EXPOSE ${PORT}
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
