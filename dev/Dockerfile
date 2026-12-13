# Imagem de desenvolvimento da algafood-api, com debug remoto (JDWP) habilitado.
# Build a partir da raiz do projeto (contexto ".."), usado por dev/docker-compose.yaml.

# --- Build -------------------------------------------------------------------
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace

# Copia primeiro só o que define as dependências, para aproveitar o cache de
# camadas: enquanto o build não mudar, o download das dependências não se repete.
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle ./gradle
RUN chmod +x gradlew && ./gradlew dependencies --no-daemon -q > /dev/null

COPY src ./src
RUN ./gradlew bootJar --no-daemon -q \
    && find build/libs -name '*.jar' ! -name '*-plain.jar' -exec cp {} app.jar \;

# --- Runtime -----------------------------------------------------------------
FROM eclipse-temurin:21-jre
WORKDIR /app

RUN groupadd --system app && useradd --system --gid app app
COPY --from=build /workspace/app.jar app.jar
USER app

# 8080 = aplicação · 5005 = debug remoto (JDWP)
EXPOSE 8080 5005

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
