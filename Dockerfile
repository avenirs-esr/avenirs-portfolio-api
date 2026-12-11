# syntax=docker/dockerfile:1

# ---- Build : compile le jar avec le wrapper Maven du repo.
# Le bytecode Java ne dépend pas de l'architecture : cette étape tourne une seule fois,
# sur l'architecture de la machine de build, même pour une image multi-plateforme.
FROM --platform=$BUILDPLATFORM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /src

COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src src

# avenirs-portfolio-common comes from GitHub Packages, which requires a token even to read:
# Maven settings (server "github") passed as a BuildKit secret, never stored in the image.
#   docker build --secret id=maven_settings,src=$HOME/.m2/settings.xml .
RUN --mount=type=cache,target=/root/.m2/repository \
    --mount=type=secret,id=maven_settings,target=/root/.m2/settings.xml \
    ./mvnw -B -ntp -DskipTests package \
 && cp "$(find target -maxdepth 1 -name 'avenirs-portfolio-api-*.jar' ! -name '*-plain.jar' | head -n 1)" app.jar \
 && java -Djarmode=tools -jar app.jar extract --layers --launcher --destination extracted

# ---- Exécution : JRE seul, couches Spring Boot pour profiter du cache Docker
FROM eclipse-temurin:25-jre-alpine
WORKDIR /workspace/app

COPY --from=build /src/extracted/dependencies/ ./
COPY --from=build /src/extracted/spring-boot-loader/ ./
COPY --from=build /src/extracted/snapshot-dependencies/ ./
COPY --from=build /src/extracted/application/ ./

RUN mkdir -p target/storage logs
# Contenus d'exemple des fichiers créés par les seeders (00000000-...<extension>).
# Docker les recopie dans le volume de stockage quand celui-ci est vide.
COPY seed-files/ target/storage/

# La mémoire de la JVM suit la limite du conteneur au lieu d'un -Xmx fixe
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"

EXPOSE 10000
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
