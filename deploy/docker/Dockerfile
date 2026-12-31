# The pet shop's server, as built on the host: the fat JAR and the web client (the framework is not published yet,
# so the image does not build them). From the repository's root:
#
#   cd sources && mvn -q install -DskipTests && cd petshop.web && pnpm build && cd ../..
#   docker compose --profile server up -d --build
FROM eclipse-temurin:25-jre

RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/* \
    && useradd --system --home-dir /petshop petshop \
    && mkdir -p /petshop/config /petshop/data /petshop/log /petshop/tmp /petshop/deployment \
    && chown -R petshop /petshop
WORKDIR /petshop

COPY --chown=petshop deploy/docker/config/ config/
COPY --chown=petshop work/config/logback.xml config/logback.xml
COPY --chown=petshop work/deployment/ deployment/
COPY --chown=petshop sources/petshop.backend/target/petshop.backend-1.0.0-server.jar petshop.jar

USER petshop
EXPOSE 8080
HEALTHCHECK --interval=5s --timeout=3s --start-period=60s --retries=10 \
    CMD curl -fs http://127.0.0.1:8080/health/ready || exit 1
ENTRYPOINT ["java", "-jar", "/petshop/petshop.jar", "--workdir=/petshop"]
