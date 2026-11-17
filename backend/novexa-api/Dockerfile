ARG APP_VERSION=0.1.0-rc.1
ARG VCS_REF
ARG FLYWAY_MIGRATIONS="V1-V63-except-V54,V71"

FROM maven:3.10.0-eclipse-temurin-21-noble AS build
ARG APP_VERSION
WORKDIR /build
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw
COPY src src
# Use the repository's Maven Wrapper version; tests are a separate release gate.
RUN ./mvnw -B -DskipTests package

FROM eclipse-temurin:21-jre-jammy
ARG APP_VERSION
ARG VCS_REF
ARG FLYWAY_MIGRATIONS
RUN groupadd --gid 10001 novexa && useradd --uid 10001 --gid novexa --no-create-home novexa
WORKDIR /app
LABEL org.opencontainers.image.title="Novexa ERP API" \
      org.opencontainers.image.version="${APP_VERSION}" \
      org.opencontainers.image.revision="${VCS_REF}" \
      com.novexa.flyway.migrations="${FLYWAY_MIGRATIONS}"
COPY --from=build --chown=novexa:novexa /build/target/novexa-api-${APP_VERSION}.jar app.jar
USER 10001:10001
ENV SPRING_PROFILES_ACTIVE=prod
ENV TZ=America/Sao_Paulo
ENV JAVA_TOOL_OPTIONS="-Xms256m -Xmx1g -XX:+UseG1GC -XX:+ExitOnOutOfMemoryError -Duser.timezone=America/Sao_Paulo"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
