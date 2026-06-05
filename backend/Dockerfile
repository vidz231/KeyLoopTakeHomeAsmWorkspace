FROM eclipse-temurin:21-jdk-alpine AS build

WORKDIR /workspace

COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle

RUN chmod +x ./gradlew

COPY src ./src

RUN ./gradlew --no-daemon bootJar && \
    cp "$(find build/libs -maxdepth 1 -type f -name '*.jar' ! -name '*-plain.jar' | head -n 1)" /tmp/app.jar

FROM eclipse-temurin:21-jre-alpine

ARG DATADOG_JAVA_AGENT_URL=https://dtdg.co/latest-java-tracer

RUN addgroup -S keyloop && adduser -S keyloop -G keyloop

WORKDIR /app

COPY --from=build /tmp/app.jar ./app.jar

RUN wget -q -O /app/dd-java-agent.jar "$DATADOG_JAVA_AGENT_URL"

USER keyloop

ENV DD_SERVICE=keyloop-lead-management-api
ENV DD_VERSION=0.0.1-snapshot
ENV DD_LOGS_INJECTION=true
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError -javaagent:/app/dd-java-agent.jar"

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=5 \
  CMD wget -qO- http://127.0.0.1:8080/actuator/health | grep -q '"status":"UP"' || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
