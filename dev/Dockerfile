# syntax=docker/dockerfile:1
# Imagem de desenvolvimento da algafood-api, com debug remoto (JDWP) habilitado.
# Build a partir da raiz do projeto (contexto ".."), usado por dev/docker-compose.yaml.

# --- Build -------------------------------------------------------------------
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace

# Cache das dependências em dois níveis:
# 1. Cache de camadas: copia primeiro só o que define as dependências; enquanto
#    o build não mudar, este passo inteiro é pulado.
# 2. Cache mount do BuildKit (--mount=type=cache): o /root/.gradle (dependências
#    e distribuição do wrapper) fica guardado pelo Docker entre os builds, fora
#    da imagem. Quando o build.gradle.kts muda e a camada é refeita, o Gradle
#    encontra o que já baixou e só busca o que é novo. `docker builder prune`
#    apaga esse cache.
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle ./gradle
RUN --mount=type=cache,target=/root/.gradle \
    chmod +x gradlew && ./gradlew dependencies --no-daemon -q > /dev/null

COPY src ./src
RUN --mount=type=cache,target=/root/.gradle \
    ./gradlew bootJar --no-daemon -q \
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
