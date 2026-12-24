# Build with the full JDK, then ship only the runtime and the finished jar.
FROM eclipse-temurin:25.0.5.1_2-jdk-noble@sha256:4b8048a40721206a8880e8cd3a6a699fb3d94be4afb5c8ff587bbd8b303149a1 AS build
# Without unzip, the Maven wrapper downloads another file than the one whose fingerprint we pinned.
# Its version is not pinned, because it is not part of the final image.
# hadolint ignore=DL3008
RUN apt-get update \
    && apt-get install -y --no-install-recommends unzip \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /workspace
COPY . .
# CI has already formatted, tested and scanned this code, so only package it here. The cache keeps
# downloaded libraries between builds.
RUN --mount=type=cache,target=/root/.m2 \
    ./mvnw -B -ntp package -DskipTests -Dspotless.check.skip

FROM eclipse-temurin:25.0.5.1_2-jre-noble@sha256:e1f573688f5faf6da5726c0edc3a52bfd8b160f512532ba3aa5a37a79d5c9ffb
LABEL org.opencontainers.image.source="https://github.com/Nana-K-Yentumey/injection-screen" \
      org.opencontainers.image.licenses="Apache-2.0"
# The home folder is needed, because the tokenizer library unpacks its native code there.
RUN useradd --uid 10001 --create-home app
WORKDIR /app
COPY --from=build /workspace/service/target/injection-screen-service-*.jar app.jar
USER 10001
EXPOSE 8080
# The model lives outside the Java heap, so Java may only use a quarter of the memory for itself.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=25", "-jar", "app.jar"]
