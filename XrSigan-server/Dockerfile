# 构建上下文为 XrSigan-server 目录。XrSigan-core 依赖从 Maven Central 拉取。
# jar 与架构无关，多架构构建时只在本机架构上编译一次。
FROM --platform=$BUILDPLATFORM maven:3.9.9-eclipse-temurin-17 AS build
# 可选：替换 Maven Central，例如 https://maven.aliyun.com/repository/central
ARG MAVEN_MIRROR=
WORKDIR /src
RUN if [ -n "$MAVEN_MIRROR" ]; then \
      mkdir -p /root/.m2 && \
      printf '<settings><mirrors><mirror><id>mirror</id><mirrorOf>central</mirrorOf><url>%s</url></mirror></mirrors></settings>' \
        "$MAVEN_MIRROR" > /root/.m2/settings.xml; \
    fi
COPY pom.xml .
COPY src src
RUN --mount=type=cache,target=/root/.m2/repository \
    mvn -B -DskipTests package && cp target/*.jar /src/app.jar

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /src/app.jar /app/app.jar
COPY docs/db/postgresql/init_*.sql /app/db/postgresql/
COPY --chmod=755 docker-entrypoint.sh /app/docker-entrypoint.sh
RUN mkdir -p /data
ENV XRSIGAN_DATA_DIR=/data \
    APP_DB_AUTO_INIT_DIR=/app/db/postgresql
VOLUME /data
EXPOSE 8088
HEALTHCHECK --interval=10s --timeout=5s --start-period=90s --retries=6 \
    CMD curl -fsS -o /dev/null "http://127.0.0.1:${SERVER_PORT:-8088}/api/v1/public/branding" || exit 1
ENTRYPOINT ["/app/docker-entrypoint.sh"]
